package com.gtnewhorizon.gtnhlib.mixins.late.flowerpotcompat;

import org.spongepowered.asm.mixin.Mixin;

import com.gtnewhorizon.gtnhlib.api.IFlowerPottable;

import biomesoplenty.common.blocks.BlockBOPFlower2;

@Mixin(value = BlockBOPFlower2.class, remap = false)
public class MixinBOPFlower2 implements IFlowerPottable {

    @Override
    public boolean isFlowerPottable(int meta) {
        // These ones don't work well, they clip way too badly
        // Lily of the Valley, Bluebells
        return (meta != 1 && meta != 5);
    }
}
