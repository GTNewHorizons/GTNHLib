package com.gtnewhorizon.gtnhlib.api.blockstate;

import net.minecraft.world.World;

/**
 * Numbers block states for a mod that stores them in worlds, and reads and writes the states of worlds. A mod registers
 * one storage with {@link BlockStates#registerStorage}.
 */
public interface IBlockStateStorage {

    /**
     * Returns the ID that the storage gives {@code state}. Until the call returns, {@code state.getStorageId()} returns
     * {@link BlockState#NO_STORAGE_ID}. Calls run under the lock of {@link BlockStates}, so an implementation doesn't
     * call {@link BlockStates}.
     */
    int addState(BlockState state);

    BlockState getState(World world, int x, int y, int z);

    /** Implements {@link BlockStates#setState}. */
    boolean setState(World world, int x, int y, int z, BlockState state, int flags);
}
