package com.gtnewhorizon.gtnhlib.mixins.early;

import javax.annotation.Nullable;

import net.minecraft.block.Block;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import com.gtnewhorizon.gtnhlib.api.blockstate.BlockState;
import com.gtnewhorizon.gtnhlib.blockstate.mixin.BlockStateHolder;

/** Adds the states of each block to the block, so a lookup of a state by metadata is a field read and an array read. */
@Mixin(Block.class)
public abstract class MixinBlock_BlockStates implements BlockStateHolder {

    @Unique
    @Nullable
    private volatile BlockState[] gtnhlib$states;

    @Nullable
    @Override
    public BlockState[] gtnhlib$getStates() {
        return gtnhlib$states;
    }

    @Override
    public void gtnhlib$setStates(BlockState[] states) {
        gtnhlib$states = states;
    }
}
