package com.gtnewhorizon.gtnhlib.api.blockstate;

import net.minecraft.world.IBlockAccess;

/**
 * An {@link IBlockAccess} that isn't a {@link net.minecraft.world.World}, such as the {@code ChunkCache} that a
 * renderer reads, implements {@code IBlockStateAccess} so that {@link BlockStates} can read {@link SavedProperty}
 * values from it. Without the interface, {@link BlockStates} reads the default values there. Palettized implements it
 * on {@code ChunkCache}.
 */
public interface IBlockStateAccess {

    /**
     * Returns the {@code BlockState} at a position, with the saved values, or {@link BlockStates#AIR} at a position
     * outside the access.
     */
    BlockState gtnhlib$getState(int x, int y, int z);
}
