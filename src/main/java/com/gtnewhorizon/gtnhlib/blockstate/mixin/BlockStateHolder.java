package com.gtnewhorizon.gtnhlib.blockstate.mixin;

import javax.annotation.Nullable;

import org.jetbrains.annotations.ApiStatus;

import com.gtnewhorizon.gtnhlib.api.blockstate.BlockStateCache;

/** {@code MixinBlock_BlockStates} adds a {@link BlockStateCache} to each {@link net.minecraft.block.Block}. */
@ApiStatus.Internal
public interface BlockStateHolder {

    @Nullable
    BlockStateCache gtnhlib$getStateCache();

    void gtnhlib$setStateCache(BlockStateCache cache);
}
