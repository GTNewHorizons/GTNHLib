package com.gtnewhorizon.gtnhlib.api.blockstate;

import net.minecraft.world.IBlockAccess;

/**
 * Reads the value of a {@link ContextualProperty} from the surroundings or the tile entity of a block.
 */
@FunctionalInterface
public interface IContextualReader<T> {

    /**
     * Returns a value of the property. Null isn't a value. A renderer can call this on another thread, with an
     * {@code access} that isn't a {@link net.minecraft.world.World}.
     *
     * @param state the state at the position
     */
    T read(IBlockAccess access, int x, int y, int z, BlockState state);
}
