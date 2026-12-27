package com.gtnewhorizon.gtnhlib.mixins.late.flowerpotcompat;

import org.spongepowered.asm.mixin.Mixin;

import com.gtnewhorizon.gtnhlib.api.IFlowerPottable;

import biomesoplenty.common.blocks.BlockBOPMushroom;

@Mixin(value = BlockBOPMushroom.class, remap = false)
public class MixinBOPMushroom implements IFlowerPottable {

    @Override
    public boolean isFlowerPottable(int meta) {
        // These ones don't work well, they clip way too badly
        // Glowshroom, Shadow Shroom
        return (meta != 3 && meta != 5);
    }
}
