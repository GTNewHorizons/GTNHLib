package com.gtnewhorizon.gtnhlib.chat;

import net.minecraft.event.ClickEvent;

import com.gtnewhorizon.gtnhlib.chat.customcomponents.AbstractClickableChatComponent;

/**
 * A chat click that runs code on the client. Made by {@link AbstractClickableChatComponent} and run by GTNHLib's chat
 * mixin. Only means something in the client that made it, so don't send it.
 */
public final class ClientClickEvent extends ClickEvent {

    private final Runnable action;

    /**
     * {@code action} runs on the client thread. The empty suggest command is only a placeholder. Running it would clear
     * the chat box, but vanilla never gets that far with our mixin in {@code GuiChat}.
     */
    public ClientClickEvent(Runnable action) {
        super(Action.SUGGEST_COMMAND, "");
        this.action = action;
    }

    public void run() {
        action.run();
    }
}
