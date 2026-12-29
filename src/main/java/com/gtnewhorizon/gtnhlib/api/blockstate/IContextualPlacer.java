package com.gtnewhorizon.gtnhlib.api.blockstate;

/**
 * An {@code IContextualPlacer} places what a {@link ContextualProperty} reads, such as a neighbor block or a tile
 * entity, in a {@link BlockStateFakeWorld}. A block adds one in {@link IBlockWithProperties#defineProperties}:
 *
 * <pre>
 * properties.add(NORTH);
 * properties.addPlacer((world, x, y, z, state) -&gt; {
 *     if (state.get(NORTH)) {
 *         world.setBlock(x, y, z - 1, state.getState().getBlock(), 0, 0);
 *     }
 * });
 * </pre>
 */
@FunctionalInterface
public interface IContextualPlacer {

    /**
     * Places the surroundings or the tile entity of a block, so that each property reads its value in {@code state}.
     * The block is at the position already. An implementation must be thread safe.
     */
    void place(BlockStateFakeWorld world, int x, int y, int z, ContextualState state);
}
