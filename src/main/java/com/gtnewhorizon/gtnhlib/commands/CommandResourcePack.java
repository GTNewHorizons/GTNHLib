package com.gtnewhorizon.gtnhlib.commands;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import net.minecraft.command.ICommandSender;
import net.minecraft.util.StatCollector;

import com.gtnewhorizon.gtnhlib.GTNHLibConfig;
import com.gtnewhorizon.gtnhlib.client.resourcePackUpdateChecker.ResourcePackUpdateChecker;

public class CommandResourcePack extends GTNHClientCommand {

    @Override
    public String getCommandName() {
        return "resourcepack";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/resourcepack updateCheck [force]";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length == 0 || "help".equalsIgnoreCase(args[0])) {
            printHelp();
            return;
        }
        if ("updateCheck".equalsIgnoreCase(args[0])) {
            boolean force = args.length > 1 && "force".equalsIgnoreCase(args[1]);
            if (!GTNHLibConfig.enableResourcePackUpdateCheck && !force) {
                addChatMessage(StatCollector.translateToLocal("gtnhlib.chat.rpupdatechecker.disabled"));
                return;
            }
            ResourcePackUpdateChecker.runManualCheck(force);
            return;
        }
        if ("list".equalsIgnoreCase(args[0])) {
            printList();
            return;
        }
        if ("status".equalsIgnoreCase(args[0])) {
            printStatus();
            return;
        }
        if ("info".equalsIgnoreCase(args[0])) {
            if (args.length < 2) {
                addChatMessage(
                        StatCollector.translateToLocalFormatted(
                                "gtnhlib.chat.rpupdatechecker.info.usage",
                                "/resourcepack info <packName>"));
                return;
            }
            printInfo(String.join(" ", Arrays.copyOfRange(args, 1, args.length)));
            return;
        }
        printHelp();
    }

    private void printHelp() {
        addChatMessage(StatCollector.translateToLocal("gtnhlib.chat.rpupdatechecker.commands"));
        addChatMessage("/resourcepack updateCheck [force]");
        addChatMessage("/resourcepack list");
        addChatMessage("/resourcepack status");
        addChatMessage("/resourcepack info <packName>");
        addChatMessage("/resourcepack help");
    }

    private void printList() {
        List<ResourcePackUpdateChecker.PackSummary> packs = ResourcePackUpdateChecker.getActivePackSummaries();
        addChatMessage(
                StatCollector.translateToLocalFormatted("gtnhlib.chat.rpupdatechecker.list.header", packs.size()));
        for (ResourcePackUpdateChecker.PackSummary pack : packs) {
            if (pack.hasUpdateCheck) {
                addChatMessage(
                        StatCollector.translateToLocalFormatted(
                                "gtnhlib.chat.rpupdatechecker.list.item.update_check",
                                pack.packDisplayName,
                                pack.updateCheckPackName,
                                pack.packVersion,
                                pack.packGameVersion));
            } else {
                addChatMessage(
                        StatCollector.translateToLocalFormatted(
                                "gtnhlib.chat.rpupdatechecker.list.item.none",
                                pack.packDisplayName));
            }
        }
    }

    private void printStatus() {
        ResourcePackUpdateChecker.StatusSnapshot status = ResourcePackUpdateChecker.getStatusSnapshot();
        addChatMessage(StatCollector.translateToLocal("gtnhlib.chat.rpupdatechecker.status.header"));
        addChatMessage(
                StatCollector.translateToLocalFormatted(
                        "gtnhlib.chat.rpupdatechecker.status.running",
                        status.running ? "yes" : "no"));
        String lastCheck = status.lastCheckMillis == 0L
                ? StatCollector.translateToLocal("gtnhlib.chat.rpupdatechecker.status.never")
                : formatSecondsAgo(status.lastCheckMillis);
        addChatMessage(
                StatCollector.translateToLocalFormatted("gtnhlib.chat.rpupdatechecker.status.last_check", lastCheck));
        if (status.failureCooldownRemainingMillis > 0L) {
            addChatMessage(
                    StatCollector.translateToLocalFormatted(
                            "gtnhlib.chat.rpupdatechecker.status.cooldown_failure",
                            formatSecondsRemaining(status.failureCooldownRemainingMillis)));
        }
        if (status.manualCooldownRemainingMillis > 0L) {
            addChatMessage(
                    StatCollector.translateToLocalFormatted(
                            "gtnhlib.chat.rpupdatechecker.status.cooldown_manual",
                            formatSecondsRemaining(status.manualCooldownRemainingMillis)));
        }
        List<ResourcePackUpdateChecker.PackSummary> mismatched = ResourcePackUpdateChecker.getVersionMismatchedPacks();
        if (!mismatched.isEmpty()) {
            String playerVersion = ResourcePackUpdateChecker.getPlayerVersionDisplayName();
            for (ResourcePackUpdateChecker.PackSummary pack : mismatched) {
                addChatMessage(
                        StatCollector.translateToLocalFormatted(
                                "gtnhlib.chat.rpupdatechecker.line_mismatch",
                                pack.updateCheckPackName,
                                ResourcePackUpdateChecker.getGameVersionsDisplayName(pack.packGameVersion),
                                playerVersion));
            }
        }
    }

    private void printInfo(String query) {
        String needle = query.toLowerCase(Locale.ENGLISH);
        List<ResourcePackUpdateChecker.PackSummary> packs = ResourcePackUpdateChecker.getActivePackSummaries();
        List<ResourcePackUpdateChecker.PackSummary> exactMatches = new ArrayList<>();
        List<ResourcePackUpdateChecker.PackSummary> partialMatches = new ArrayList<>();
        for (ResourcePackUpdateChecker.PackSummary pack : packs) {
            String display = pack.packDisplayName.toLowerCase(Locale.ENGLISH);
            String updateCheckName = pack.updateCheckPackName == null ? ""
                    : pack.updateCheckPackName.toLowerCase(Locale.ENGLISH);
            if (display.equals(needle) || updateCheckName.equals(needle)) {
                exactMatches.add(pack);
            } else if (display.contains(needle) || updateCheckName.contains(needle)) {
                partialMatches.add(pack);
            }
        }
        List<ResourcePackUpdateChecker.PackSummary> matches = exactMatches.isEmpty() ? partialMatches : exactMatches;
        if (matches.isEmpty()) {
            addChatMessage(
                    StatCollector.translateToLocalFormatted("gtnhlib.chat.rpupdatechecker.info.not_found", query));
            return;
        }
        if (matches.size() > 1) {
            addChatMessage(
                    StatCollector.translateToLocalFormatted(
                            "gtnhlib.chat.rpupdatechecker.info.ambiguous",
                            query,
                            matches.size()));
            return;
        }
        ResourcePackUpdateChecker.PackSummary pack = matches.get(0);
        addChatMessage(
                StatCollector
                        .translateToLocalFormatted("gtnhlib.chat.rpupdatechecker.info.header", pack.packDisplayName));
        if (!pack.hasUpdateCheck) {
            addChatMessage(StatCollector.translateToLocal("gtnhlib.chat.rpupdatechecker.info.no_update_check"));
            return;
        }
        addChatMessage(
                StatCollector.translateToLocalFormatted(
                        "gtnhlib.chat.rpupdatechecker.info.pack_name",
                        pack.updateCheckPackName));
        addChatMessage(
                StatCollector.translateToLocalFormatted(
                        "gtnhlib.chat.rpupdatechecker.info.version",
                        pack.packVersion,
                        pack.packGameVersion));
        addChatMessage(
                StatCollector
                        .translateToLocalFormatted("gtnhlib.chat.rpupdatechecker.info.source", pack.owner, pack.repo));
    }

    private static String formatSecondsRemaining(long millis) {
        long seconds = Math.max(0L, millis / 1000L);
        return seconds + "s";
    }

    private static String formatSecondsAgo(long millis) {
        long seconds = Math.max(0L, (System.currentTimeMillis() - millis) / 1000L);
        return seconds + "s";
    }

    @Override
    public List addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, "updateCheck", "list", "status", "info", "help");
        }
        if (args.length == 2 && "updateCheck".equalsIgnoreCase(args[0])) {
            return getListOfStringsMatchingLastWord(args, "force");
        }
        if (args.length == 2 && "info".equalsIgnoreCase(args[0])) {
            return getListOfStringsMatchingLastWord(args, getActivePackNames());
        }
        return null;
    }

    private static String[] getActivePackNames() {
        List<ResourcePackUpdateChecker.PackSummary> packs = ResourcePackUpdateChecker.getActivePackSummaries();
        String[] names = new String[packs.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = packs.get(i).packDisplayName;
        }
        return names;
    }
}
