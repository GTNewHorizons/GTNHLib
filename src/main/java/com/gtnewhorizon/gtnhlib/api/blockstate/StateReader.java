package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.function.Function;

import net.minecraft.world.IBlockAccess;

/** The reader that {@link IContextualReader#ofState} returns. */
final class StateReader<T> implements IContextualReader<T> {

    private final Function<BlockState, T> reader;

    StateReader(Function<BlockState, T> reader) {
        this.reader = reader;
    }

    @Override
    public T read(IBlockAccess access, int x, int y, int z, BlockState state) {
        return reader.apply(state);
    }
}
