package com.gtnewhorizon.gtnhlib.client.resourcePackUpdateChecker;

import com.gtnewhorizon.gtnhlib.GTNHLib;

final class ResourcePackUpdateCheckerLog {

    private ResourcePackUpdateCheckerLog() {}

    static void debug(String message, Object... args) {
        GTNHLib.LOG.debug("[RPUpdateChecker] " + message, args);
    }

    static void warn(String message, Object... args) {
        GTNHLib.LOG.warn("[RPUpdateChecker] " + message, args);
    }
}
