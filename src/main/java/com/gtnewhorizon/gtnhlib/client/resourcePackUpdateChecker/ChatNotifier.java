package com.gtnewhorizon.gtnhlib.client.resourcePackUpdateChecker;

import net.minecraft.client.Minecraft;
import net.minecraft.event.ClickEvent;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.StatCollector;

final class ChatNotifier {

    private ChatNotifier() {}

    static void sendUpdateMessage(String packName, String installed, String remote, String url) {
        sendReleaseMessage("gtnhlib.chat.rpupdatechecker.update_available", packName, installed, remote, url);
    }

    static void sendCompatibleReleaseMessage(String packName, String installed, String remote, String url) {
        sendReleaseMessage("gtnhlib.chat.rpupdatechecker.compatible_available", packName, installed, remote, url);
    }

    private static void sendReleaseMessage(String headerKey, String packName, String installed, String remote,
            String url) {
        String header = StatCollector.translateToLocalFormatted(headerKey, packName, remote, installed);
        ResourcePackUpdateCheckerEventHandler.enqueue(() -> {
            IChatComponent headerComponent = new ChatComponentText(header);
            Minecraft.getMinecraft().ingameGUI.getChatGUI().printChatMessage(headerComponent);

            IChatComponent root = new ChatComponentText("");
            ChatComponentText clickable = new ChatComponentText(
                    StatCollector.translateToLocal("gtnhlib.chat.rpupdatechecker.click_here"));
            ChatStyle style = new ChatStyle();
            style.setChatClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url));
            clickable.setChatStyle(style);
            root.appendSibling(clickable);
            root.appendSibling(
                    new ChatComponentText(StatCollector.translateToLocal("gtnhlib.chat.rpupdatechecker.open_release")));
            Minecraft.getMinecraft().ingameGUI.getChatGUI().printChatMessage(root);
        });
    }

    static void sendVersionMismatch(String packName, String installedVersions, String playerVersion) {
        String message = StatCollector.translateToLocalFormatted(
                "gtnhlib.chat.rpupdatechecker.line_mismatch",
                packName,
                installedVersions,
                playerVersion);
        ResourcePackUpdateCheckerEventHandler.enqueue(
                () -> Minecraft.getMinecraft().ingameGUI.getChatGUI().printChatMessage(new ChatComponentText(message)));
    }

    static void sendNoUpdatesFound() {
        sendTranslated("gtnhlib.chat.rpupdatechecker.no_updates");
    }

    static void sendCheckFailed() {
        sendTranslated("gtnhlib.chat.rpupdatechecker.check_failed");
    }

    static void sendCooldownMessage() {
        String command = "/resourcepack updateCheck force";
        sendText(StatCollector.translateToLocalFormatted("gtnhlib.chat.rpupdatechecker.cooldown", command));
    }

    static void sendChecking() {
        sendTranslated("gtnhlib.chat.rpupdatechecker.checking");
    }

    static void sendAlreadyRunning() {
        sendTranslated("gtnhlib.chat.rpupdatechecker.already_running");
    }

    static void sendVersionUnknown() {
        sendTranslated("gtnhlib.chat.rpupdatechecker.version_unknown");
    }

    static void sendManualCooldown() {
        sendTranslated("gtnhlib.chat.rpupdatechecker.manual_cooldown");
    }

    private static void sendTranslated(String key) {
        sendText(StatCollector.translateToLocal(key));
    }

    private static void sendText(String message) {
        ResourcePackUpdateCheckerEventHandler.enqueue(
                () -> Minecraft.getMinecraft().ingameGUI.getChatGUI().printChatMessage(new ChatComponentText(message)));
    }
}
