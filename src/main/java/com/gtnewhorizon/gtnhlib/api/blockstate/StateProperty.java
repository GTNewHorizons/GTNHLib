package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.List;
import java.util.function.Function;

import net.minecraft.world.IBlockAccess;

/** A property with a value in each {@link BlockState} of a block. */
public abstract class StateProperty<T> extends BlockProperty<T> {

    StateProperty(String name, List<T> values, Function<T, String> valueNamer) {
        super(name, values, valueNamer);
    }

    @Override
    T read(IBlockAccess access, int x, int y, int z, BlockState state) {
        return readState(state);
    }

    /** Returns the value in a state with the property. */
    abstract T readState(BlockState state);

    /** Returns {@code state} with {@code value}, for a state with the property and a value of the property. */
    abstract BlockState writeState(BlockState state, T value);
}
