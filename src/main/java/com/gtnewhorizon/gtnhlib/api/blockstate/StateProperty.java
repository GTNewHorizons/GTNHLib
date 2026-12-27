package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.List;
import java.util.function.Function;

import net.minecraft.world.IBlockAccess;

/**
 * A {@code StateProperty} is a {@link MetaProperty} or a {@link SavedProperty}. Their values are part of a
 * {@link BlockState}, so {@link BlockState#get}, {@link BlockState#with} and {@link BlockStates#setValue} accept them.
 * A {@link ContextualProperty} isn't one.
 */
public abstract class StateProperty<T> extends BlockProperty<T> {

    StateProperty(String name, List<T> values, Function<T, String> valueNamer) {
        super(name, values, valueNamer);
    }

    @Override
    T read(IBlockAccess access, int x, int y, int z, BlockState state) {
        return readState(state);
    }

    /** Returns the value in a {@code BlockState} with the property. */
    abstract T readState(BlockState state);

    /**
     * Returns {@code state} with {@code value}, for a {@code BlockState} with the property and a value of the property.
     */
    abstract BlockState writeState(BlockState state, T value);
}
