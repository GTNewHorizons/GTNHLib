package com.gtnewhorizon.gtnhlib.blockstate.mixin;

import javax.annotation.Nullable;

import org.jetbrains.annotations.ApiStatus;

import com.gtnewhorizon.gtnhlib.api.blockstate.BlockState;

/**
 * Each {@link net.minecraft.block.Block} has an array of its states by metadata. {@code MixinBlock_BlockStates} adds
 * the array to {@code Block}.
 */
@ApiStatus.Internal
public interface BlockStateHolder {

    /** Returns null for a block without a state. A slot of a metadata value without a state is null. */
    @Nullable
    BlockState[] gtnhlib$getStates();

    void gtnhlib$setStates(BlockState[] states);
}
