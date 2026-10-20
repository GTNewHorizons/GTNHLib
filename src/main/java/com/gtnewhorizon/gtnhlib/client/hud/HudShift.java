package com.gtnewhorizon.gtnhlib.client.hud;

import net.minecraft.client.gui.ScaledResolution;

import org.lwjgl.opengl.GL11;

/**
 * Remembers whether a move was started, for code that starts and ends it in separate places, like two mixin hooks. Use
 * one per element.
 */
public final class HudShift {

    private boolean shifted;
    private boolean invisible;

    /** False means the element is hidden, so its drawing should be skipped. */
    public boolean begin(HudElement element) {
        shifted = HudRegistry.beginRender(element);
        return shifted;
    }

    public boolean begin(HudElement element, ScaledResolution resolution) {
        shifted = HudRegistry.beginRender(element, resolution);
        return shifted;
    }

    /** Safe to call also when the drawing stopped early or the move was never started. */
    public void end() {
        if (shifted) {
            shifted = false;
            HudRegistry.endRender();
        }
        if (invisible) {
            invisible = false;
            setColorWrites(true);
        }
    }

    /** Off makes drawing invisible, while the drawing code still runs. */
    public static void setColorWrites(boolean enabled) {
        GL11.glColorMask(enabled, enabled, enabled, enabled);
        GL11.glDepthMask(enabled);
    }
}
