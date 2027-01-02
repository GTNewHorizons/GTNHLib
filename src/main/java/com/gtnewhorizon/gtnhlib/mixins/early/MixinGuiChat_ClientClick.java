package com.gtnewhorizon.gtnhlib.mixins.early;

import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.event.ClickEvent;
import net.minecraft.util.IChatComponent;

import org.lwjgl.input.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.gtnewhorizon.gtnhlib.chat.ClientClickEvent;

/**
 * Runs a {@link ClientClickEvent} when its chat text is left clicked, before vanilla handles the click. A shift click
 * is left to vanilla, which types the text into the chat box like it does for any other clickable text.
 */
@Mixin(GuiChat.class)
public abstract class MixinGuiChat_ClientClick extends GuiScreen {

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void gtnhlib$runClientClick(int mouseX, int mouseY, int mouseButton, CallbackInfo ci) {
        if (mouseButton != 0 || !this.mc.gameSettings.chatLinks || isShiftKeyDown()) return;
        final IChatComponent clicked = this.mc.ingameGUI.getChatGUI().func_146236_a(Mouse.getX(), Mouse.getY());
        if (clicked == null) return;
        final ClickEvent click = clicked.getChatStyle().getChatClickEvent();
        if (click instanceof ClientClickEvent clientClick) {
            clientClick.run();
            ci.cancel();
        }
    }
}
