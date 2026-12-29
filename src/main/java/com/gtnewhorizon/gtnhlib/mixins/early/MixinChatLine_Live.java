package com.gtnewhorizon.gtnhlib.mixins.early;

import net.minecraft.client.gui.ChatLine;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import com.gtnewhorizon.gtnhlib.client.chat.LiveChatLine;
import com.gtnewhorizon.gtnhlib.client.chat.LiveChatMessage;

@Mixin(ChatLine.class)
public class MixinChatLine_Live implements LiveChatLine {

    @Unique
    private LiveChatMessage gtnhlib$liveMessage;

    @Override
    public LiveChatMessage gtnhlib$getLiveMessage() {
        return gtnhlib$liveMessage;
    }

    @Override
    public void gtnhlib$setLiveMessage(LiveChatMessage message) {
        gtnhlib$liveMessage = message;
    }
}
