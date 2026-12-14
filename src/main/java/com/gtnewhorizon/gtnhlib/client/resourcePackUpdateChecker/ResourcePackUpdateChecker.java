package com.gtnewhorizon.gtnhlib.client.resourcePackUpdateChecker;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.ResourcePackRepository;

import com.gtnewhorizon.gtnhlib.GTNHLibConfig;
import com.gtnewhorizon.gtnhlib.core.GTNHLibCore;

public final class ResourcePackUpdateChecker {

    private static final long FAILURE_COOLDOWN_MILLIS = 30L * 60L * 1000L;
    private static final long MANUAL_COOLDOWN_MILLIS = 30L * 1000L;
    private static final Pattern VERSION_PATTERN = Pattern.compile("(\\d+\\.\\d+)");
    private static boolean hasRunThisSession = false;
    private static long lastFailureMillis = 0L;
    private static long lastManualMillis = 0L;
    private static long lastCheckMillis = 0L;
    private static final Set<String> mismatchNotified = new HashSet<>();
    private static final AtomicBoolean checkInProgress = new AtomicBoolean(false);

    private ResourcePackUpdateChecker() {}

    public static void runAutoCheckIfNeeded() {
        if (hasRunThisSession) {
            return;
        }
        hasRunThisSession = true;
        if (!GTNHLibConfig.enableResourcePackUpdateCheck) {
            ResourcePackUpdateCheckerLog.debug("Auto-check skipped (disabled in config)");
            return;
        }
        if (!GTNHLibCore.isObf() && !GTNHLibConfig.enableResourcePackUpdateCheckInDev) {
            ResourcePackUpdateCheckerLog.debug("Auto-check skipped (development environment)");
            return;
        }
        runCheckAsync(false, false);
    }

    public static CheckResult runManualCheck(boolean force) {
        if (!force && isManualOnCooldown()) {
            ChatNotifier.sendManualCooldown();
            return new CheckResult();
        }
        lastManualMillis = System.currentTimeMillis();
        runCheckAsync(force, true);
        return new CheckResult();
    }

    private static void runCheckAsync(boolean force, boolean isManual) {
        if (!checkInProgress.compareAndSet(false, true)) {
            ResourcePackUpdateCheckerLog.debug("Update check already in progress");
            if (isManual) {
                ChatNotifier.sendAlreadyRunning();
            }
            return;
        }
        if (isOnCooldown() && !force) {
            if (isManual) {
                ChatNotifier.sendCooldownMessage();
            }
            ResourcePackUpdateCheckerLog.debug("Check skipped due to cooldown");
            checkInProgress.set(false);
            return;
        }
        String playerLine = getPlayerLineNormalized();
        List<IResourcePack> packs = getEnabledPacks();
        if (isManual) {
            ChatNotifier.sendChecking();
        }
        Thread worker = new Thread(() -> runCheckWorker(packs, playerLine, isManual), "GTNHLib-RPUpdateChecker");
        worker.setDaemon(true);
        worker.start();
    }

    private static void runCheckWorker(List<IResourcePack> packs, String playerLine, boolean isManual) {
        try {
            ResourcePackUpdateCheckerLog.debug("Starting update check (player line: {})", playerLine);
            CheckResult result = new CheckResult();
            List<UpdateCheckMeta> metas = scanEnabledPacks(packs, result);
            Map<RepoKey, Optional<ReleaseMatch>> releaseCache = new HashMap<>();
            for (UpdateCheckMeta meta : metas) {
                checkOnePack(meta, playerLine, releaseCache, result);
            }
            if (isManual && result.updatesFound == 0) {
                ChatNotifier.sendNoUpdatesFound();
            }
        } finally {
            lastCheckMillis = System.currentTimeMillis();
            checkInProgress.set(false);
        }
    }

    private static List<IResourcePack> getEnabledPacks() {
        ResourcePackRepository repo = Minecraft.getMinecraft().getResourcePackRepository();
        List<ResourcePackRepository.Entry> entries = repo.getRepositoryEntries();
        List<IResourcePack> packs = new ArrayList<>(entries.size());
        for (ResourcePackRepository.Entry entry : entries) {
            IResourcePack pack = entry.getResourcePack();
            if (pack == null) {
                continue;
            }
            packs.add(pack);
        }
        return packs;
    }

    private static List<UpdateCheckMeta> scanEnabledPacks(List<IResourcePack> packs, CheckResult result) {
        result.packsScanned = packs.size();
        List<UpdateCheckMeta> metas = new ArrayList<>();
        for (IResourcePack pack : packs) {
            Optional<UpdateCheckMeta> meta = PackMcmetaReader.readUpdateCheckMeta(pack);
            if (meta.isPresent()) {
                result.packsWithUpdateCheck++;
                metas.add(meta.get());
                ResourcePackUpdateCheckerLog.debug("Found update check metadata in pack {}", pack.getPackName());
            }
        }
        ResourcePackUpdateCheckerLog.debug(
                "Scanned {} packs ({} with update check metadata)",
                result.packsScanned,
                result.packsWithUpdateCheck);
        return metas;
    }

    private static void checkOnePack(UpdateCheckMeta meta, String playerLine,
            Map<RepoKey, Optional<ReleaseMatch>> cache, CheckResult result) {
        String installedLine = meta.packGameVersion;
        List<String> installedLines = parseLineList(installedLine);
        String targetLine = "unknown".equals(playerLine) ? firstLineOrUnknown(installedLines) : playerLine;
        if (!"unknown".equals(playerLine) && !containsLine(installedLines, playerLine)
                && mismatchNotified.add(meta.packName)) {
            ChatNotifier.sendLineMismatch(meta.packName, installedLine, playerLine);
        }
        Optional<ReleaseMatch> match = getNewestRelease(meta, targetLine, cache, result);
        if (!match.isPresent()) {
            ResourcePackUpdateCheckerLog.debug("No compatible release for {} on {}", meta.packName, targetLine);
            return;
        }
        ReleaseMatch release = match.get();
        try {
            PackVersion installed = PackVersion.parse(meta.packVersion);
            PackVersion remote = PackVersion.parse(release.packVersion);
            if (remote.compareTo(installed) > 0) {
                ChatNotifier.sendUpdateMessage(meta.packName, meta.packVersion, release.packVersion, release.htmlUrl);
                result.updatesFound++;
            } else {
                ResourcePackUpdateCheckerLog.debug(
                        "No update for {} (installed {}, remote {})",
                        meta.packName,
                        meta.packVersion,
                        release.packVersion);
            }
        } catch (IllegalArgumentException e) {
            ResourcePackUpdateCheckerLog.warn("Invalid pack version for {}: {}", meta.packName, e.toString());
        }
    }

    private static Optional<ReleaseMatch> getNewestRelease(UpdateCheckMeta meta, String targetLine,
            Map<RepoKey, Optional<ReleaseMatch>> cache, CheckResult result) {
        RepoKey key = new RepoKey(meta.owner, meta.repo, targetLine);
        if (cache.containsKey(key)) {
            return cache.get(key);
        }
        try {
            Optional<ReleaseMatch> match = GitHubReleaseClient
                    .findNewestCompatibleRelease(meta.owner, meta.repo, targetLine);
            cache.put(key, match);
            return match;
        } catch (Exception e) {
            result.hadFailure = true;
            lastFailureMillis = System.currentTimeMillis();
            ResourcePackUpdateCheckerLog
                    .warn("GitHub request failed for {}/{}: {}", meta.owner, meta.repo, e.toString());
            return Optional.empty();
        }
    }

    private static boolean isOnCooldown() {
        if (lastFailureMillis == 0L) {
            return false;
        }
        return System.currentTimeMillis() - lastFailureMillis < FAILURE_COOLDOWN_MILLIS;
    }

    private static boolean isManualOnCooldown() {
        if (lastManualMillis == 0L) {
            return false;
        }
        return System.currentTimeMillis() - lastManualMillis < MANUAL_COOLDOWN_MILLIS;
    }

    private static List<String> parseLineList(String field) {
        List<String> lines = new ArrayList<>();
        if (field == null) {
            return lines;
        }
        for (String part : field.split(";")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                lines.add(trimmed);
            }
        }
        return lines;
    }

    private static boolean containsLine(List<String> lines, String target) {
        if (lines == null || target == null) {
            return false;
        }
        for (String line : lines) {
            if (line.equals(target)) {
                return true;
            }
        }
        return false;
    }

    private static String firstLineOrUnknown(List<String> lines) {
        if (lines == null || lines.isEmpty()) {
            return "unknown";
        }
        return lines.get(0);
    }

    private static String getPlayerLineNormalized() {
        String version = readModpackVersion();
        if (version == null) {
            return "unknown";
        }
        Matcher matcher = VERSION_PATTERN.matcher(version.trim());
        if (!matcher.find()) {
            ResourcePackUpdateCheckerLog.debug("Unrecognized modpack version: {}", version);
            return "unknown";
        }
        return matcher.group(1) + ".X";
    }

    // The pack builder writes the real version (e.g. "2.9.0" or "2.9.x (Daily 103)") into
    // DreamCoreMod.properties. Coremods older than 2.9.26 lack that field, so fall back to the
    // hardcoded Refstrings value, which is only accurate to the major.minor line.
    private static String readModpackVersion() {
        String version = readStaticString("com.dreammaster.coremod.DreamCoreMod", "displayedModpackVersion");
        if (version == null) {
            version = readStaticString("com.dreammaster.lib.Refstrings", "MODPACKPACK_VERSION");
        }
        return version;
    }

    private static String readStaticString(String className, String fieldName) {
        try {
            Object value = Class.forName(className).getField(fieldName).get(null);
            return value instanceof String ? (String) value : null;
        } catch (Exception e) {
            ResourcePackUpdateCheckerLog.debug("{}.{} not available: {}", className, fieldName, e.toString());
            return null;
        }
    }

    public static final class CheckResult {

        public int packsScanned;
        public int packsWithUpdateCheck;
        public int updatesFound;
        public boolean cooldownBlocked;
        public boolean hadFailure;
    }

    public static List<PackSummary> getActivePackSummaries() {
        List<IResourcePack> packs = getEnabledPacks();
        List<PackSummary> summaries = new ArrayList<>(packs.size());
        for (IResourcePack pack : packs) {
            Optional<UpdateCheckMeta> meta = PackMcmetaReader.readUpdateCheckMeta(pack);
            if (meta.isPresent()) {
                UpdateCheckMeta updateCheck = meta.get();
                summaries.add(
                        new PackSummary(
                                pack.getPackName(),
                                true,
                                updateCheck.packName,
                                updateCheck.packVersion,
                                updateCheck.packGameVersion,
                                updateCheck.owner,
                                updateCheck.repo));
            } else {
                summaries.add(new PackSummary(pack.getPackName(), false, null, null, null, null, null));
            }
        }
        return summaries;
    }

    public static StatusSnapshot getStatusSnapshot() {
        long now = System.currentTimeMillis();
        long failureRemaining = Math.max(0L, (lastFailureMillis + FAILURE_COOLDOWN_MILLIS) - now);
        long manualRemaining = Math.max(0L, (lastManualMillis + MANUAL_COOLDOWN_MILLIS) - now);
        return new StatusSnapshot(checkInProgress.get(), lastCheckMillis, failureRemaining, manualRemaining);
    }

    public static final class PackSummary {

        public final String packDisplayName;
        public final boolean hasUpdateCheck;
        public final String updateCheckPackName;
        public final String packVersion;
        public final String packGameVersion;
        public final String owner;
        public final String repo;

        private PackSummary(String packDisplayName, boolean hasUpdateCheck, String updateCheckPackName,
                String packVersion, String packGameVersion, String owner, String repo) {
            this.packDisplayName = packDisplayName;
            this.hasUpdateCheck = hasUpdateCheck;
            this.updateCheckPackName = updateCheckPackName;
            this.packVersion = packVersion;
            this.packGameVersion = packGameVersion;
            this.owner = owner;
            this.repo = repo;
        }
    }

    public static final class StatusSnapshot {

        public final boolean running;
        public final long lastCheckMillis;
        public final long failureCooldownRemainingMillis;
        public final long manualCooldownRemainingMillis;

        private StatusSnapshot(boolean running, long lastCheckMillis, long failureCooldownRemainingMillis,
                long manualCooldownRemainingMillis) {
            this.running = running;
            this.lastCheckMillis = lastCheckMillis;
            this.failureCooldownRemainingMillis = failureCooldownRemainingMillis;
            this.manualCooldownRemainingMillis = manualCooldownRemainingMillis;
        }
    }

    private static final class RepoKey {

        private final String owner;
        private final String repo;
        private final String targetLine;

        private RepoKey(String owner, String repo, String targetLine) {
            this.owner = owner;
            this.repo = repo;
            this.targetLine = targetLine;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) {
                return true;
            }
            if (!(obj instanceof RepoKey)) {
                return false;
            }
            RepoKey other = (RepoKey) obj;
            return owner.equals(other.owner) && repo.equals(other.repo) && targetLine.equals(other.targetLine);
        }

        @Override
        public int hashCode() {
            int result = owner.hashCode();
            result = 31 * result + repo.hashCode();
            result = 31 * result + targetLine.hashCode();
            return result;
        }
    }
}
