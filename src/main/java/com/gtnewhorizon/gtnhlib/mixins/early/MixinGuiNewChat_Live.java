package com.gtnewhorizon.gtnhlib.mixins.early;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ChatLine;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.util.IChatComponent;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.gtnewhorizon.gtnhlib.chat.ILiveChatComponent;
import com.gtnewhorizon.gtnhlib.client.chat.LiveChatLine;
import com.gtnewhorizon.gtnhlib.client.chat.LiveChatMessage;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/**
 * Keeps messages with an {@link ILiveChatComponent} in them up to date.
 * <p>
 * {@code func_146237_a} wraps a message into plain text lines and adds them. When a message is due it's run again, with
 * the new lines caught and swapped in for the old ones. Other mods' changes to the wrapping still apply that way, and
 * since the lines are new objects, nothing cached on the old ones (Angelica keeps their text) is left behind.
 */
@Mixin(GuiNewChat.class)
public abstract class MixinGuiNewChat_Live {

    /** Wrapped lines, newest first. A message's own lines are in reverse too. */
    @Shadow
    @Final
    private List<ChatLine> field_146253_i;

    /** How many lines chat is scrolled up by. */
    @Shadow
    private int field_146250_j;

    @Unique
    private LiveChatMessage gtnhlib$wrapping;
    /** Where new lines go while a message is wrapped again, null the rest of the time. */
    @Unique
    private List<ChatLine> gtnhlib$rewrapped;
    @Unique
    private int gtnhlib$lastUpdate = -1;

    @Shadow
    private void func_146237_a(IChatComponent component, int id, int updateCounter, boolean refresh) {}

    @Shadow
    public abstract boolean getChatOpen();

    /** How many lines fit on screen. */
    @Shadow
    public abstract int func_146232_i();

    @Shadow
    public abstract void scroll(int lines);

    @Inject(method = "drawChat", at = @At("HEAD"))
    private void gtnhlib$updateLiveMessages(int updateCounter, CallbackInfo ci) {
        // Drawn every frame, but once a tick is plenty.
        if (updateCounter == gtnhlib$lastUpdate) return;
        gtnhlib$lastUpdate = updateCounter;

        final long now = Minecraft.getSystemTime();
        final boolean open = getChatOpen();
        final int first = field_146250_j;
        for (int i = first; i < field_146253_i.size() && i < first + func_146232_i(); i++) {
            // Faded out, and so is everything older.
            if (!open && updateCounter - field_146253_i.get(i).getUpdatedCounter() >= 200) break;
            i = gtnhlib$rewrapIfDue(i, now);
        }
    }

    @Inject(method = "func_146237_a", at = @At("HEAD"))
    private void gtnhlib$startMessage(IChatComponent component, int id, int updateCounter, boolean refresh,
            CallbackInfo ci) {
        if (gtnhlib$rewrapped != null) return;
        final long now = Minecraft.getSystemTime();
        // Hodgepodge's compact chat swaps a repeated message for the new one by removing as many lines as the new one
        // has, so the old one has to be wrapped from the same text.
        if (!refresh && !field_146253_i.isEmpty()) gtnhlib$rewrapIfDue(0, now);
        gtnhlib$wrapping = LiveChatMessage.of(component, now);
    }

    @WrapOperation(
            method = "func_146237_a",
            at = @At(value = "INVOKE", target = "Ljava/util/List;add(ILjava/lang/Object;)V", ordinal = 0))
    private void gtnhlib$addLine(List<ChatLine> lines, int index, Object line, Operation<Void> original) {
        ((LiveChatLine) line).gtnhlib$setLiveMessage(gtnhlib$wrapping);
        original.call(gtnhlib$rewrapped != null ? gtnhlib$rewrapped : lines, index, line);
    }

    /** Would delete the message being wrapped again. */
    @WrapWithCondition(
            method = "func_146237_a",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiNewChat;deleteChatLine(I)V"))
    private boolean gtnhlib$keepMessage(GuiNewChat chat, int id) {
        return gtnhlib$rewrapped == null;
    }

    /**
     * Only used to scroll up for each new line. {@link #gtnhlib$rewrapIfDue} does it when a message is wrapped again.
     */
    @ModifyExpressionValue(
            method = "func_146237_a",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiNewChat;getChatOpen()Z"))
    private boolean gtnhlib$keepScroll(boolean open) {
        return open && gtnhlib$rewrapped == null;
    }

    /** Wraps the message that line {@code index} is from again, if it's due. Returns the index of its oldest line. */
    @Unique
    private int gtnhlib$rewrapIfDue(int index, long now) {
        final ChatLine line = field_146253_i.get(index);
        final LiveChatMessage message = ((LiveChatLine) line).gtnhlib$getLiveMessage();
        if (message == null || !message.isDue(now)) return index;

        final List<ChatLine> rewrapped = new ArrayList<>();
        message.schedule(now);
        gtnhlib$wrapping = message;
        gtnhlib$rewrapped = rewrapped;
        try {
            func_146237_a(message.getComponent(), line.getChatLineID(), line.getUpdatedCounter(), true);
        } finally {
            gtnhlib$rewrapped = null;
        }
        // Wrapping also trims the oldest lines when chat is over its limit, which can be this one.
        if (index >= field_146253_i.size()) return index;

        int from = index;
        while (from > 0 && gtnhlib$isFrom(message, from - 1)) from--;
        int to = index + 1;
        while (to < field_146253_i.size() && gtnhlib$isFrom(message, to)) to++;
        final List<ChatLine> old = field_146253_i.subList(from, to);
        final int added = rewrapped.size() - old.size();
        old.clear();
        field_146253_i.addAll(from, rewrapped);
        // All of it is below what's on screen, so what's on screen moves with it.
        if (to <= field_146250_j) field_146250_j += added;
        // Doesn't move it, only stops it being past the end.
        if (added < 0) scroll(0);
        return from + rewrapped.size() - 1;
    }

    @Unique
    private boolean gtnhlib$isFrom(LiveChatMessage message, int index) {
        return ((LiveChatLine) field_146253_i.get(index)).gtnhlib$getLiveMessage() == message;
    }
}
