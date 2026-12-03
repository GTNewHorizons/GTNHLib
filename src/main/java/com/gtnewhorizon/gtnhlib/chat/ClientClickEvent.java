package com.gtnewhorizon.gtnhlib.chat;

import net.minecraft.event.ClickEvent;

import com.gtnewhorizon.gtnhlib.chat.customcomponents.AbstractClickableChatComponent;

/**
 * A chat click that runs code on the client. Made by {@link AbstractClickableChatComponent} and run by GTNHLib's chat
 * mixin. Never sent.
 */
public final class ClientClickEvent extends ClickEvent {

    private final Runnable action;

    /**
     * {@code action} runs on the client thread. The empty suggest command is only a placeholder. Vanilla only runs it
     * (clearing the chat box) if another mod cancels the click before our mixin.
     */
    public ClientClickEvent(Runnable action) {
        super(Action.SUGGEST_COMMAND, "");
        this.action = action;
    }

    public void run() {
        action.run();
    }
}
