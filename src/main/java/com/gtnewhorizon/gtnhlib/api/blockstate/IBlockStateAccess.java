package com.gtnewhorizon.gtnhlib.api.blockstate;

import net.minecraft.world.IBlockAccess;

/**
 * Reads the states for {@link BlockStates#getState(IBlockAccess, int, int, int)}. Implement the interface on an
 * {@link IBlockAccess} that isn't a loaded world, such as a renderer's copy of chunks.
 */
public interface IBlockStateAccess {

    BlockState gtnhlib$getState(int x, int y, int z);
}
