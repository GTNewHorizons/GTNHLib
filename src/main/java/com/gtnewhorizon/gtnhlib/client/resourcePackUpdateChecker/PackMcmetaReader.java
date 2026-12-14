package com.gtnewhorizon.gtnhlib.client.resourcePackUpdateChecker;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import net.minecraft.client.resources.IResourcePack;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

final class PackMcmetaReader {

    private static final String UPDATE_CHECK_KEY = "gtnh_resource_pack_update_checker";
    /** @deprecated Old name, still read so existing packs keep working. Use {@link #UPDATE_CHECK_KEY} */
    @Deprecated
    private static final String LEGACY_UPDATE_CHECK_KEY = "gtnh_resource_pack_updater";
    private static final String SOURCE_TYPE_GITHUB = "github_releases";
    private static final String[] INPUT_STREAM_METHODS = { "getInputStreamByName", "func_110591_a" };

    private PackMcmetaReader() {}

    static Optional<UpdateCheckMeta> readUpdateCheckMeta(IResourcePack pack) {
        try (InputStream stream = openPackMcmeta(pack)) {
            if (stream == null) {
                return Optional.empty();
            }
            JsonElement rootElement = new JsonParser().parse(new InputStreamReader(stream, StandardCharsets.UTF_8));
            if (!rootElement.isJsonObject()) {
                ResourcePackUpdateCheckerLog.warn("pack.mcmeta root is not an object for pack {}", pack.getPackName());
                return Optional.empty();
            }
            JsonObject root = rootElement.getAsJsonObject();
            String key = root.has(UPDATE_CHECK_KEY) ? UPDATE_CHECK_KEY : LEGACY_UPDATE_CHECK_KEY;
            if (!root.has(key) || !root.get(key).isJsonObject()) {
                return Optional.empty();
            }
            JsonObject updateCheck = root.getAsJsonObject(key);
            int schema = readRequiredInt(updateCheck, "schema", pack.getPackName());
            if (schema != 1) {
                ResourcePackUpdateCheckerLog
                        .warn("Unsupported update check schema {} in pack {}", schema, pack.getPackName());
                return Optional.empty();
            }
            String packName = readRequiredString(updateCheck, "pack_name", pack.getPackName());
            String packVersion = readRequiredString(updateCheck, "pack_version", pack.getPackName());
            String packGameVersion = readRequiredString(updateCheck, "pack_game_version", pack.getPackName());
            if (!updateCheck.has("source") || !updateCheck.get("source").isJsonObject()) {
                ResourcePackUpdateCheckerLog.warn("Missing source object in pack {}", pack.getPackName());
                return Optional.empty();
            }
            JsonObject source = updateCheck.getAsJsonObject("source");
            String sourceType = readRequiredString(source, "type", pack.getPackName());
            if (!SOURCE_TYPE_GITHUB.equals(sourceType)) {
                ResourcePackUpdateCheckerLog
                        .warn("Unsupported source type {} in pack {}", sourceType, pack.getPackName());
                return Optional.empty();
            }
            String owner = readRequiredString(source, "owner", pack.getPackName());
            String repo = readRequiredString(source, "repo", pack.getPackName());
            return Optional.of(new UpdateCheckMeta(packName, packVersion, packGameVersion, sourceType, owner, repo));
        } catch (IOException e) {
            ResourcePackUpdateCheckerLog
                    .warn("Failed reading pack.mcmeta for pack {}: {}", pack.getPackName(), e.toString());
            return Optional.empty();
        } catch (RuntimeException e) {
            ResourcePackUpdateCheckerLog.warn("Invalid pack.mcmeta for pack {}: {}", pack.getPackName(), e.toString());
            return Optional.empty();
        }
    }

    private static InputStream openPackMcmeta(IResourcePack pack) throws IOException {
        Method method = findGetInputStreamByName(pack.getClass());
        if (method == null) {
            ResourcePackUpdateCheckerLog
                    .warn("Unable to read pack.mcmeta for pack {} (no access method)", pack.getPackName());
            return null;
        }
        try {
            return (InputStream) method.invoke(pack, "pack.mcmeta");
        } catch (Exception e) {
            ResourcePackUpdateCheckerLog
                    .warn("Failed opening pack.mcmeta for pack {}: {}", pack.getPackName(), e.toString());
            return null;
        }
    }

    private static Method findGetInputStreamByName(Class<?> type) {
        Class<?> current = type;
        while (current != null) {
            for (String name : INPUT_STREAM_METHODS) {
                try {
                    Method method = current.getDeclaredMethod(name, String.class);
                    method.setAccessible(true);
                    return method;
                } catch (NoSuchMethodException ignored) {
                    // Try other names or fallback scan.
                }
            }
            for (Method method : current.getDeclaredMethods()) {
                Class<?>[] params = method.getParameterTypes();
                if (params.length == 1 && params[0] == String.class
                        && InputStream.class.isAssignableFrom(method.getReturnType())) {
                    method.setAccessible(true);
                    return method;
                }
            }
            current = current.getSuperclass();
        }
        return null;
    }

    private static String readRequiredString(JsonObject obj, String field, String packName) {
        if (!obj.has(field)) {
            throw new IllegalArgumentException("Missing " + field + " in pack " + packName);
        }
        return obj.get(field).getAsString();
    }

    private static int readRequiredInt(JsonObject obj, String field, String packName) {
        if (!obj.has(field)) {
            throw new IllegalArgumentException("Missing " + field + " in pack " + packName);
        }
        return obj.get(field).getAsInt();
    }
}
