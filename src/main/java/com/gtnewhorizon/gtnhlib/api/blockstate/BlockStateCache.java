package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.Arrays;

import javax.annotation.Nullable;

import org.jetbrains.annotations.ApiStatus;

/** Stores the property definition and the states of one block. */
@ApiStatus.Internal
public final class BlockStateCache {

    private static final int MIN_STATES = 16;

    final PropertyDefinition definition;
    // the states by metadata. Code writes the field under the lock of BlockStates
    @Nullable
    private volatile BlockState[] states;

    BlockStateCache(PropertyDefinition definition) {
        this.definition = definition;
    }

    @Nullable
    BlockState findState(int metadata) {
        BlockState[] found = states;
        return found != null && metadata < found.length ? found[metadata] : null;
    }

    // callers hold the lock of BlockStates
    void addState(BlockState state) {
        int metadata = state.getMetadata();
        BlockState[] grown = states;
        if (grown == null || metadata >= grown.length) {
            int length = grown == null ? MIN_STATES : grown.length * 2;
            length = Math.min(Math.max(length, metadata + 1), BlockStates.MAX_METADATA + 1);
            grown = grown == null ? new BlockState[length] : Arrays.copyOf(grown, length);
        } else {
            // the storage ID of a state isn't final. A thread without the lock reads the ID safely only from an array
            // written to the volatile field, so the state goes into a copy
            grown = grown.clone();
        }
        grown[metadata] = state;
        states = grown;
    }
}
