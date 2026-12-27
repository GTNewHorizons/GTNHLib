package com.gtnewhorizon.gtnhlib.mixins.late.flowerpotcompat;

import org.spongepowered.asm.mixin.Mixin;

import com.gtnewhorizon.gtnhlib.api.IFlowerPottable;

import biomesoplenty.common.blocks.BlockBOPColorizedSapling;

@Mixin(value = BlockBOPColorizedSapling.class, remap = false)
public class MixinBOPColorizedSapling implements IFlowerPottable {

}
