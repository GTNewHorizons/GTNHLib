package com.gtnewhorizon.gtnhlib.client.resourcePackUpdateChecker;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Matches "pack_game_version" entries against the player's GTNH version.
 * <ul>
 * <li>Releases: the entry "2.9.X" matches every 2.9 version, "2.9.2" only that release. If the player's patch is
 * unknown (an old coremod that only reports "2.9.x"), only ".X" entries match.</li>
 * <li>Dailies: "2.10.x (Daily 888)" becomes the player version "2.10.X D888". It matches the line ("2.10.X") or the
 * daily: "D888", "D800+" (800 and newer) or "D800-890". It never matches a specific release like "2.10.2".</li>
 * </ul>
 */
final class GameVersion {

    private static final Pattern DAILY_IN_MODPACK_VERSION = Pattern
            .compile("daily\\s*(\\d+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern IN_MODPACK_VERSION = Pattern.compile("(\\d+)\\.(\\d+)(?:\\.(\\d+))?");
    private static final Pattern RELEASE = Pattern.compile("(\\d+)\\.(\\d+)\\.(\\d+|[xX])");
    private static final Pattern DAILY = Pattern.compile("[dD](\\d+)");
    private static final Pattern DAILY_ENTRY = Pattern.compile("[dD](\\d+)(\\+|-(\\d+))?");

    private GameVersion() {}

    static String fromModpackVersion(String modpackVersion) {
        if (modpackVersion == null) {
            return null;
        }
        Matcher dailyMatcher = DAILY_IN_MODPACK_VERSION.matcher(modpackVersion);
        Matcher matcher = IN_MODPACK_VERSION.matcher(modpackVersion);
        boolean hasLine = matcher.find();
        if (dailyMatcher.find()) {
            String daily = "D" + dailyMatcher.group(1);
            return hasLine ? matcher.group(1) + "." + matcher.group(2) + ".X " + daily : daily;
        }
        if (!hasLine) {
            return null;
        }
        String patch = matcher.group(3) == null ? "X" : matcher.group(3);
        return matcher.group(1) + "." + matcher.group(2) + "." + patch;
    }

    static List<String> parseList(String field) {
        List<String> entries = new ArrayList<>();
        if (field == null) {
            return entries;
        }
        for (String part : field.split(";")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                entries.add(trimmed);
            }
        }
        return entries;
    }

    static void warnInvalidEntries(String field, String source) {
        for (String entry : parseList(field)) {
            if (!isValidEntry(entry)) {
                ResourcePackUpdateCheckerLog.warn("Unrecognized pack_game_version entry '{}' in {}", entry, source);
            }
        }
    }

    private static boolean isValidEntry(String entry) {
        if (RELEASE.matcher(entry).matches()) {
            return true;
        }
        Matcher dailyMatcher = DAILY_ENTRY.matcher(entry);
        if (!dailyMatcher.matches()) {
            return false;
        }
        // A range like "D900-800" can never match anything.
        return dailyMatcher.group(3) == null
                || Integer.parseInt(dailyMatcher.group(3)) >= Integer.parseInt(dailyMatcher.group(1));
    }

    static boolean listMatches(String field, String target) {
        for (String entry : parseList(field)) {
            if (matches(entry, target)) {
                return true;
            }
        }
        return false;
    }

    static String displayList(String field) {
        List<String> shown = new ArrayList<>();
        for (String entry : parseList(field)) {
            shown.add(DAILY_ENTRY.matcher(entry).matches() ? "Daily " + entry.substring(1) : entry);
        }
        return String.join(", ", shown);
    }

    static String displayName(String version) {
        String line = null;
        String daily = null;
        for (String part : version.split(" ")) {
            Matcher dailyMatcher = DAILY.matcher(part);
            if (dailyMatcher.matches()) {
                daily = "Daily " + dailyMatcher.group(1);
            } else {
                line = part;
            }
        }
        if (daily == null) {
            return version;
        }
        return line == null ? daily : line + " (" + daily + ")";
    }

    private static boolean matches(String entry, String target) {
        if (target == null) {
            return false;
        }
        for (String part : target.split(" ")) {
            if (matchesPart(entry, part)) {
                return true;
            }
        }
        return false;
    }

    private static boolean matchesPart(String entry, String target) {
        Matcher targetDaily = DAILY.matcher(target);
        if (targetDaily.matches()) {
            return matchesDaily(entry, Integer.parseInt(targetDaily.group(1)));
        }
        Matcher entryMatcher = RELEASE.matcher(entry);
        Matcher targetMatcher = RELEASE.matcher(target);
        if (!entryMatcher.matches() || !targetMatcher.matches()) {
            return false;
        }
        if (!entryMatcher.group(1).equals(targetMatcher.group(1))
                || !entryMatcher.group(2).equals(targetMatcher.group(2))) {
            return false;
        }
        return isAnyPatch(entryMatcher.group(3)) || entryMatcher.group(3).equals(targetMatcher.group(3));
    }

    private static boolean matchesDaily(String entry, int daily) {
        Matcher entryMatcher = DAILY_ENTRY.matcher(entry);
        if (!entryMatcher.matches()) {
            return false;
        }
        int from = Integer.parseInt(entryMatcher.group(1));
        if ("+".equals(entryMatcher.group(2))) {
            return daily >= from;
        }
        int to = entryMatcher.group(3) == null ? from : Integer.parseInt(entryMatcher.group(3));
        return daily >= from && daily <= to;
    }

    private static boolean isAnyPatch(String patch) {
        return patch.equalsIgnoreCase("X");
    }
}
