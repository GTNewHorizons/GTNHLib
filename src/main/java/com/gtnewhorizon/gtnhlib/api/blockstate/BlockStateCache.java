package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReferenceArray;

import javax.annotation.Nullable;

import org.jetbrains.annotations.ApiStatus;

import com.github.bsideup.jabel.Desugar;

/** Stores the property definition and the states of one block. */
@ApiStatus.Internal
public final class BlockStateCache {

    private static final int MIN_STATES = 16;

    final PropertyDefinition definition;
    // the states with the default saved values, by metadata. Code writes the field and the array under the lock of
    // BlockStates. The storage ID of a state isn't final, so a thread without the lock needs the atomic array to read
    // it
    @Nullable
    private volatile AtomicReferenceArray<BlockState> defaultStates;
    // the states with other saved values. Code adds states under the lock of BlockStates
    private final Map<StateKey, BlockState> otherStates = new ConcurrentHashMap<>();

    BlockStateCache(PropertyDefinition definition) {
        this.definition = definition;
    }

    @Nullable
    BlockState findState(int metadata) {
        AtomicReferenceArray<BlockState> found = defaultStates;
        return found != null && metadata < found.length() ? found.get(metadata) : null;
    }

    /** Compares {@code savedValues} with the array of the defaults by {@code ==}. */
    @Nullable
    BlockState findState(int metadata, Object[] savedValues) {
        if (savedValues == definition.getSavedDefaults()) {
            return findState(metadata);
        }
        return otherStates.get(new StateKey(metadata, Arrays.asList(savedValues)));
    }

    // callers hold the lock of BlockStates
    void addState(BlockState state) {
        int metadata = state.getMetadata();
        Object[] savedValues = state.getSavedValues();
        if (savedValues != definition.getSavedDefaults()) {
            otherStates.put(new StateKey(metadata, Arrays.asList(savedValues)), state);
            return;
        }
        AtomicReferenceArray<BlockState> states = defaultStates;
        if (states == null || metadata >= states.length()) {
            states = growStates(states, metadata + 1);
            defaultStates = states;
        }
        states.set(metadata, state);
    }

    private static AtomicReferenceArray<BlockState> growStates(@Nullable AtomicReferenceArray<BlockState> states,
            int minLength) {
        int oldLength = states == null ? 0 : states.length();
        int length = Math.max(Math.max(oldLength * 2, MIN_STATES), minLength);
        AtomicReferenceArray<BlockState> grown = new AtomicReferenceArray<>(
                Math.min(length, BlockStates.MAX_METADATA + 1));
        for (int i = 0; i < oldLength; i++) {
            grown.set(i, states.get(i));
        }
        return grown;
    }

    @Desugar
    private record StateKey(int metadata, List<Object> savedValues) {}
}
