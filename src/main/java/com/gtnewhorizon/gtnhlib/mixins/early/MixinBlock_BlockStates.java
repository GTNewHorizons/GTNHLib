package com.gtnewhorizon.gtnhlib.mixins.early;

import javax.annotation.Nullable;

import net.minecraft.block.Block;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import com.gtnewhorizon.gtnhlib.api.blockstate.BlockStateCache;
import com.gtnewhorizon.gtnhlib.blockstate.mixin.BlockStateHolder;

/** Adds the {@link BlockStateCache} of each block to the block. */
@Mixin(Block.class)
public abstract class MixinBlock_BlockStates implements BlockStateHolder {

    @Unique
    @Nullable
    private volatile BlockStateCache gtnhlib$stateCache;

    @Nullable
    @Override
    public BlockStateCache gtnhlib$getStateCache() {
        return gtnhlib$stateCache;
    }

    @Override
    public void gtnhlib$setStateCache(BlockStateCache cache) {
        gtnhlib$stateCache = cache;
    }
}
