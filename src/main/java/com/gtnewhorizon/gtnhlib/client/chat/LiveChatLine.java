package com.gtnewhorizon.gtnhlib.client.chat;

import org.jetbrains.annotations.Nullable;

/** Added to every {@link net.minecraft.client.gui.ChatLine}, to get from a drawn line back to its message. */
public interface LiveChatLine {

    /** The message this line was wrapped from, null if nothing in it is live. */
    @Nullable
    LiveChatMessage gtnhlib$getLiveMessage();

    void gtnhlib$setLiveMessage(@Nullable LiveChatMessage message);
}
