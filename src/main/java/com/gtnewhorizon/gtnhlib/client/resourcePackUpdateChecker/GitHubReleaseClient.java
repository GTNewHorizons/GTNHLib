package com.gtnewhorizon.gtnhlib.client.resourcePackUpdateChecker;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

final class GitHubReleaseClient {

    private static final String USER_AGENT = "GTNHLib-RPUpdateChecker";
    private static final int TIMEOUT_MS = 10_000;
    private static final int RELEASES_PER_PAGE = 100;
    private static final String ASSET_NAME = "gtnh_resource_pack_update_checker.json";
    /** @deprecated Old name, still read so existing releases keep working. Use {@link #ASSET_NAME} */
    @Deprecated
    private static final String LEGACY_ASSET_NAME = "gtnh-pack-update.json";

    private GitHubReleaseClient() {}

    static Optional<ReleaseMatch> findNewestCompatibleRelease(String owner, String repo, String targetVersion)
            throws IOException {
        List<ReleaseInfo> releases = fetchReleases(owner, repo);
        for (ReleaseInfo release : releases) {
            ReleaseAsset asset = release.findAsset(ASSET_NAME);
            if (asset == null) {
                asset = release.findAsset(LEGACY_ASSET_NAME);
            }
            if (asset == null) {
                continue;
            }
            ReleaseAssetMeta meta = fetchAssetMeta(asset.downloadUrl);
            if (meta == null) {
                continue;
            }
            if (GameVersion.listMatches(meta.packGameVersion, targetVersion)) {
                ResourcePackUpdateCheckerLog.debug(
                        "Found compatible release {} for {}/{} ({})",
                        release.htmlUrl,
                        owner,
                        repo,
                        targetVersion);
                return Optional.of(new ReleaseMatch(meta.packVersion, release.htmlUrl));
            }
        }
        return Optional.empty();
    }

    static LatestReleasePair findLatestReleasePair(String owner, String repo) throws IOException {
        List<ReleaseInfo> releases = fetchReleases(owner, repo);
        ReleaseInfo latestStable = null;
        ReleaseInfo latestPrerelease = null;

        for (ReleaseInfo release : releases) {
            if (release.draft) {
                continue;
            }
            if (release.prerelease) {
                if (latestPrerelease == null) {
                    latestPrerelease = release;
                }
            } else if (latestStable == null) {
                latestStable = release;
            }
            if (latestStable != null && latestPrerelease != null) {
                break;
            }
        }

        return new LatestReleasePair(
                latestStable == null ? null : latestStable.htmlUrl,
                latestPrerelease == null ? null : latestPrerelease.htmlUrl);
    }

    private static List<ReleaseInfo> fetchReleases(String owner, String repo) throws IOException {
        String url = "https://api.github.com/repos/" + owner + "/" + repo + "/releases?per_page=" + RELEASES_PER_PAGE;
        JsonElement element = readJson(url);
        if (!element.isJsonArray()) {
            throw new IOException("Unexpected releases response");
        }
        JsonArray array = element.getAsJsonArray();
        List<ReleaseInfo> releases = new ArrayList<>();
        for (JsonElement releaseElement : array) {
            if (!releaseElement.isJsonObject()) {
                continue;
            }
            JsonObject releaseObj = releaseElement.getAsJsonObject();
            String htmlUrl = readOptionalString(releaseObj, "html_url");
            if (htmlUrl == null) {
                continue;
            }
            String publishedAt = readOptionalString(releaseObj, "published_at");
            String createdAt = readOptionalString(releaseObj, "created_at");
            boolean prerelease = readOptionalBoolean(releaseObj, "prerelease", false);
            boolean draft = readOptionalBoolean(releaseObj, "draft", false);
            List<ReleaseAsset> assets = new ArrayList<>();
            if (releaseObj.has("assets") && releaseObj.get("assets").isJsonArray()) {
                for (JsonElement assetElement : releaseObj.getAsJsonArray("assets")) {
                    if (!assetElement.isJsonObject()) {
                        continue;
                    }
                    JsonObject assetObj = assetElement.getAsJsonObject();
                    String name = readOptionalString(assetObj, "name");
                    String downloadUrl = readOptionalString(assetObj, "browser_download_url");
                    if (name != null && downloadUrl != null) {
                        assets.add(new ReleaseAsset(name, downloadUrl));
                    }
                }
            }
            releases.add(new ReleaseInfo(htmlUrl, assets, publishedAt, createdAt, prerelease, draft));
        }

        Collections.sort(releases, new Comparator<ReleaseInfo>() {

            @Override
            public int compare(ReleaseInfo a, ReleaseInfo b) {
                int byPublished = compareDesc(a.publishedAt, b.publishedAt);
                if (byPublished != 0) {
                    return byPublished;
                }
                return compareDesc(a.createdAt, b.createdAt);
            }
        });

        return releases;
    }

    // Returns null for a broken file so the search moves on to older releases.
    private static ReleaseAssetMeta fetchAssetMeta(String downloadUrl) throws IOException {
        try {
            JsonElement element = readJson(downloadUrl);
            if (!element.isJsonObject()) {
                ResourcePackUpdateCheckerLog.warn("Asset metadata is not a JSON object at {}", downloadUrl);
                return null;
            }
            JsonObject obj = element.getAsJsonObject();
            int schema = readOptionalInt(obj, "schema", -1);
            if (schema != 1) {
                ResourcePackUpdateCheckerLog.warn("Unsupported asset schema {} at {}", schema, downloadUrl);
                return null;
            }
            String packGameVersion = readOptionalString(obj, "pack_game_version");
            String packVersion = readOptionalString(obj, "pack_version");
            if (packGameVersion == null || packVersion == null) {
                ResourcePackUpdateCheckerLog.warn("Missing fields in asset metadata at {}", downloadUrl);
                return null;
            }
            GameVersion.warnInvalidEntries(packGameVersion, downloadUrl);
            return new ReleaseAssetMeta(packGameVersion, packVersion);
        } catch (RuntimeException e) {
            ResourcePackUpdateCheckerLog.warn("Invalid asset metadata at {}: {}", downloadUrl, e.toString());
            return null;
        }
    }

    private static JsonElement readJson(String url) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setRequestMethod("GET");
        connection.setRequestProperty("User-Agent", USER_AGENT);
        connection.setRequestProperty("Accept", "application/vnd.github+json");
        connection.setConnectTimeout(TIMEOUT_MS);
        connection.setReadTimeout(TIMEOUT_MS);
        int code = connection.getResponseCode();
        if (code < 200 || code >= 300) {
            throw new IOException("HTTP " + code + " for " + url);
        }
        try (InputStream stream = connection.getInputStream()) {
            return new JsonParser().parse(new InputStreamReader(stream, StandardCharsets.UTF_8));
        } finally {
            connection.disconnect();
        }
    }

    private static String readOptionalString(JsonObject obj, String field) {
        if (!obj.has(field) || obj.get(field).isJsonNull()) {
            return null;
        }
        return obj.get(field).getAsString();
    }

    private static int readOptionalInt(JsonObject obj, String field, int def) {
        if (!obj.has(field) || obj.get(field).isJsonNull()) {
            return def;
        }
        return obj.get(field).getAsInt();
    }

    private static boolean readOptionalBoolean(JsonObject obj, String field, boolean def) {
        if (!obj.has(field) || obj.get(field).isJsonNull()) {
            return def;
        }
        return obj.get(field).getAsBoolean();
    }

    private static int compareDesc(String a, String b) {
        if (a == null && b == null) {
            return 0;
        }
        if (a == null) {
            return 1;
        }
        if (b == null) {
            return -1;
        }
        return b.compareTo(a);
    }

    static final class LatestReleasePair {

        final String latestReleaseUrl;
        final String latestPrereleaseUrl;

        LatestReleasePair(String latestReleaseUrl, String latestPrereleaseUrl) {
            this.latestReleaseUrl = latestReleaseUrl;
            this.latestPrereleaseUrl = latestPrereleaseUrl;
        }
    }

    private static final class ReleaseInfo {

        final String htmlUrl;
        final List<ReleaseAsset> assets;
        final String publishedAt;
        final String createdAt;
        final boolean prerelease;
        final boolean draft;

        ReleaseInfo(String htmlUrl, List<ReleaseAsset> assets, String publishedAt, String createdAt, boolean prerelease,
                boolean draft) {
            this.htmlUrl = htmlUrl;
            this.assets = assets;
            this.publishedAt = publishedAt;
            this.createdAt = createdAt;
            this.prerelease = prerelease;
            this.draft = draft;
        }

        ReleaseAsset findAsset(String name) {
            for (ReleaseAsset asset : assets) {
                if (name.equals(asset.name)) {
                    return asset;
                }
            }
            return null;
        }
    }

    private static final class ReleaseAsset {

        final String name;
        final String downloadUrl;

        ReleaseAsset(String name, String downloadUrl) {
            this.name = name;
            this.downloadUrl = downloadUrl;
        }
    }

    private static final class ReleaseAssetMeta {

        final String packGameVersion;
        final String packVersion;

        ReleaseAssetMeta(String packGameVersion, String packVersion) {
            this.packGameVersion = packGameVersion;
            this.packVersion = packVersion;
        }
    }
}
