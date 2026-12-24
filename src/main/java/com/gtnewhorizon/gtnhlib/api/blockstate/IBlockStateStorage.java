package com.gtnewhorizon.gtnhlib.api.blockstate;

import net.minecraft.world.World;

import org.jetbrains.annotations.ApiStatus;

/**
 * An {@code IBlockStateStorage} stores the {@link BlockState} of each block in a world, with the {@link SavedProperty}
 * values. Palettized implements it. A mod that only uses block properties doesn't need this interface.
 *
 * <p>
 * One mod registers one {@code IBlockStateStorage} with {@link BlockStates#registerStorage} in preInit.
 * {@link BlockStates} then calls these methods.
 */
@ApiStatus.Internal
public interface IBlockStateStorage {

    /**
     * Returns the ID that the storage gives {@code state}, which is 0 or more. The first call is for
     * {@link BlockStates#AIR}. Until the call returns, {@code state.getStorageId()} returns
     * {@link BlockState#NO_STORAGE_ID}. Calls run under the lock of {@link BlockStates}, so an implementation doesn't
     * call {@link BlockStates}.
     */
    int addState(BlockState state);

    /**
     * Returns the {@code BlockState} at a position, with the saved values. {@link BlockStates} passes only a world with
     * a chunk provider.
     */
    BlockState getState(World world, int x, int y, int z);

    /**
     * Sets the {@code BlockState} at a position, with the saved values. The effects and the result are those of
     * {@link BlockStates#setState}.
     */
    boolean setState(World world, int x, int y, int z, BlockState state, int flags);
}
