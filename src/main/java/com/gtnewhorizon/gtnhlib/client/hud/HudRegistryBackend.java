package com.gtnewhorizon.gtnhlib.client.hud;

import java.util.function.Consumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;

import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Decides where HUD elements are drawn and whether they are shown, set with {@link HudRegistry#setBackend}. The
 * defaults draw every element where its mod puts it.
 */
public interface HudRegistryBackend {

    HudRegistryBackend NONE = new HudRegistryBackend() {};

    default boolean isLayoutScreenOpen() {
        return false;
    }

    /** False if the player hid the element. */
    default boolean isVisible(HudElement element) {
        return true;
    }

    /** True if only the element's box is shown, without drawing it. */
    default boolean isHidingContent(HudElement element) {
        return false;
    }

    /** Where the player put the element. Return {@code defaultBounds} itself when it was not moved. */
    default HudBounds getBounds(HudElement element, HudBounds defaultBounds, int screenWidth, int screenHeight) {
        return defaultBounds;
    }

    default float getScale(HudElement element) {
        return 1;
    }

    default ScaledResolution getResolution() {
        Minecraft mc = Minecraft.getMinecraft();
        return new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
    }

    /** See {@link HudRegistry#skipFrameEndHandler}. */
    default boolean skipFrameEndHandler(Object handler, Consumer<TickEvent.RenderTickEvent> run,
            TickEvent.RenderTickEvent event) {
        return false;
    }
}
