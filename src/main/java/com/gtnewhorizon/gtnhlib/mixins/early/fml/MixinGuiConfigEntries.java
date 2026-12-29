package com.gtnewhorizon.gtnhlib.mixins.early.fml;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiListExtended;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.gtnewhorizon.gtnhlib.config.ConfigSidebar;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import cpw.mods.fml.client.config.GuiConfigEntries;
import cpw.mods.fml.client.config.GuiConfigEntries.IConfigEntry;

@Mixin(GuiConfigEntries.class)
public abstract class MixinGuiConfigEntries extends GuiListExtended implements ConfigSidebar.PanelEntries {

    @Unique
    private static final int gtnhlib$PADDING = 10;
    @Unique
    private static final int gtnhlib$MAX_CONTROL_WIDTH = 200;

    @Shadow(remap = false)
    public int maxLabelTextWidth;
    @Shadow(remap = false)
    public int labelX;
    @Shadow(remap = false)
    public int controlX;
    @Shadow(remap = false)
    public int controlWidth;
    @Shadow(remap = false)
    public int scrollBarX;

    @Unique
    private List<IConfigEntry<?>> gtnhlib$shown;

    private MixinGuiConfigEntries(Minecraft mc) {
        super(mc, 0, 0, 0, 0, 0);
    }

    @Override
    public void gtnhlib$setShown(List<IConfigEntry<?>> shown) {
        this.gtnhlib$shown = shown;
    }

    @Override
    public void gtnhlib$place(int left, int top, int right, int bottom) {
        // Short content stays at the top instead of being centered
        this.field_148163_i = false;
        this.width = right - left;
        this.setSlotXBoundsFromLeft(left);
        this.top = top;
        this.bottom = bottom;

        this.scrollBarX = right - 8;
        this.labelX = left + gtnhlib$PADDING;
        int controlRight = this.scrollBarX - 50;
        this.controlWidth = Math
                .max(Math.min(controlRight - this.labelX - this.maxLabelTextWidth - 8, gtnhlib$MAX_CONTROL_WIDTH), 60);
        this.controlX = controlRight - this.controlWidth;
    }

    // Both names are listed because the return type of getListEntry differs from the one in the mappings
    @ModifyExpressionValue(
            method = { "getSize()I", "func_148127_b()I",
                    "getListEntry(I)Lcpw/mods/fml/client/config/GuiConfigEntries$IConfigEntry;",
                    "func_148180_b(I)Lcpw/mods/fml/client/config/GuiConfigEntries$IConfigEntry;", "keyTyped(CI)V",
                    "mouseClicked(III)V", "drawScreenPost(IIF)V" },
            at = @At(
                    value = "FIELD",
                    target = "Lcpw/mods/fml/client/config/GuiConfigEntries;listEntries:Ljava/util/List;"),
            remap = false)
    private List<IConfigEntry<?>> gtnhlib$useShownEntries(List<IConfigEntry<?>> entries) {
        return this.gtnhlib$shown != null ? this.gtnhlib$shown : entries;
    }

    @WrapOperation(
            method = "saveConfigElements",
            at = @At(
                    value = "INVOKE",
                    target = "Lcpw/mods/fml/client/config/GuiConfigEntries$IConfigEntry;saveConfigElement()Z"),
            remap = false)
    private boolean gtnhlib$postCategoryEvents(IConfigEntry<?> entry, Operation<Boolean> original) {
        boolean changed = entry.isChanged();
        boolean mcRestart = original.call(entry);
        if (changed) ConfigSidebar.postConfigChanged(entry, mcRestart);
        return mcRestart;
    }

    /** The category buttons are placed around half of this width, which has to be the center of the panel. */
    @ModifyReturnValue(method = "getListWidth", at = @At("RETURN"))
    private int gtnhlib$centerInPanel(int width) {
        return this.gtnhlib$shown != null ? this.left + this.right : width;
    }
}
