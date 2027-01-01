package com.gtnewhorizon.gtnhlib.mixins.early.fml;

import net.minecraft.client.gui.GuiScreen;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import cpw.mods.fml.client.config.GuiConfigEntries;

@Mixin(GuiConfigEntries.CategoryEntry.class)
public interface AccessorCategoryEntry {

    @Accessor(value = "childScreen", remap = false)
    GuiScreen gtnhlib$getChildScreen();
}
