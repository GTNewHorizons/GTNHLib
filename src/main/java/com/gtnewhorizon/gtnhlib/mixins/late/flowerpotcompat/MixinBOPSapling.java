package com.gtnewhorizon.gtnhlib.mixins.late.flowerpotcompat;

import org.spongepowered.asm.mixin.Mixin;

import com.gtnewhorizon.gtnhlib.api.IFlowerPottable;

import biomesoplenty.common.blocks.BlockBOPSapling;

@Mixin(value = BlockBOPSapling.class, remap = false)
public class MixinBOPSapling implements IFlowerPottable {

}
