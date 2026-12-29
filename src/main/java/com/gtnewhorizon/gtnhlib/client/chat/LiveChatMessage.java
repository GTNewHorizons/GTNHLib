package com.gtnewhorizon.gtnhlib.client.chat;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;

import org.jetbrains.annotations.Nullable;

import com.gtnewhorizon.gtnhlib.chat.ILiveChatComponent;

/** A chat message with at least one {@link ILiveChatComponent} in it, and when its text next changes. */
public final class LiveChatMessage {

    private final IChatComponent component;
    private final List<ILiveChatComponent> liveParts;
    private long nextChange;

    private LiveChatMessage(IChatComponent component, List<ILiveChatComponent> liveParts) {
        this.component = component;
        this.liveParts = liveParts;
    }

    /**
     * Null if nothing in the message is live. {@code now} is any millisecond clock, as long as it's always the same.
     */
    public static @Nullable LiveChatMessage of(IChatComponent component, long now) {
        final List<ILiveChatComponent> liveParts = findLive(component, null);
        if (liveParts == null) return null;
        final LiveChatMessage message = new LiveChatMessage(component, liveParts);
        message.schedule(now);
        return message;
    }

    /** Walks the parts directly, since a component's own iterator copies every one of them. */
    private static List<ILiveChatComponent> findLive(IChatComponent component, List<ILiveChatComponent> found) {
        if (component instanceof ILiveChatComponent live) {
            if (found == null) found = new ArrayList<>();
            found.add(live);
        }
        if (component instanceof ChatComponentTranslation translation) {
            for (Object arg : translation.getFormatArgs()) {
                if (arg instanceof IChatComponent part) found = findLive(part, found);
            }
        }
        for (Object sibling : component.getSiblings()) {
            found = findLive((IChatComponent) sibling, found);
        }
        return found;
    }

    public IChatComponent getComponent() {
        return component;
    }

    public boolean isDue(long now) {
        return now >= nextChange;
    }

    /**
     * Works out the next change. Call it before reading the text. The other way round, a change in between would be
     * missed until the one after.
     */
    public void schedule(long now) {
        long wait = Long.MAX_VALUE;
        for (ILiveChatComponent part : liveParts) {
            wait = Math.min(wait, part.millisUntilChange());
        }
        nextChange = wait >= Long.MAX_VALUE - now ? Long.MAX_VALUE : now + wait;
    }
}
