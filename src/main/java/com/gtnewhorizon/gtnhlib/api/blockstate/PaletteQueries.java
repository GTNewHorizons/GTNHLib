package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.function.IntPredicate;
import java.util.function.ObjIntConsumer;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

import com.gtnewhorizon.gtnhlib.datastructs.palette.PalettizedArray;

import it.unimi.dsi.fastutil.objects.Reference2BooleanMap;
import it.unimi.dsi.fastutil.objects.Reference2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2IntMap;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;

/**
 * {@code PaletteQueries} checks which blocks a loaded section has, without a read of each block when the section has a
 * palette:
 *
 * <pre>
 * if (PaletteQueries.mayContainBlockId(section, blockId)) {
 *     // read the blocks of the section
 * }
 * </pre>
 *
 * The {@code mayContain} methods read only the palette. False is exact. True can be wrong, because a palette can have
 * states that no block has, and because the methods return true for a section without a palette. The {@code contains}
 * methods, {@link #forEachBlock}, and {@link #getStateCounts} are exact, and can read each block. A {@code mayContain}
 * query for air can too.
 *
 * <p>
 * Sections have palettes when Palettized is installed. A section with more than 256 states doesn't have a palette.
 *
 * <p>
 * Block IDs are the numeric IDs of the loaded world. When Palettized is installed, a block of a removed mod has the
 * same ID as before the removal. Otherwise, the {@code contains} methods, {@link #forEachBlock}, and
 * {@link #getStateCounts} read the block as air.
 */
public final class PaletteQueries {

    private static final int SECTION_SIZE = 4096;

    private PaletteQueries() {}

    public static boolean mayContainBlockId(ExtendedBlockStorage section, int blockId) {
        return mayContain(BlockStates.findSectionStates(section), state -> state.getBlockId() == blockId);
    }

    /** Checks several block IDs in one pass over the palette. */
    public static boolean mayContainBlockId(ExtendedBlockStorage section, IntPredicate blockIds) {
        return mayContain(BlockStates.findSectionStates(section), state -> blockIds.test(state.getBlockId()));
    }

    public static boolean containsBlockId(ExtendedBlockStorage section, int blockId) {
        return contains(section, BlockStates.findSectionStates(section), state -> state.getBlockId() == blockId);
    }

    public static boolean mayContainBlockMeta(ExtendedBlockStorage section, int blockId, int metadata) {
        return mayContain(BlockStates.findSectionStates(section), state -> isBlockMeta(state, blockId, metadata));
    }

    public static boolean containsBlockMeta(ExtendedBlockStorage section, int blockId, int metadata) {
        return contains(
                section,
                BlockStates.findSectionStates(section),
                state -> isBlockMeta(state, blockId, metadata));
    }

    /**
     * Compares each {@link SavedProperty} value too.
     *
     * @throws IllegalStateException if Palettized isn't installed, or doesn't support palette queries
     */
    public static boolean mayContainState(ExtendedBlockStorage section, BlockState state) {
        return mayContain(getStoredStates(section), present -> present == state);
    }

    /**
     * Compares each {@link SavedProperty} value too.
     *
     * @throws IllegalStateException if Palettized isn't installed, or doesn't support palette queries
     */
    public static boolean containsState(ExtendedBlockStorage section, BlockState state) {
        return contains(section, getStoredStates(section), present -> present == state);
    }

    /**
     * Runs {@code action} on each block in the section that matches:
     *
     * <pre>
     * PaletteQueries.forEachBlock(
     *         chunk,
     *         section,
     *         state -&gt; state.getBlock() == Blocks.chest,
     *         (state, x, y, z) -&gt; LOG.info("Chest at {}, {}, {}", x, y, z));
     * </pre>
     *
     * {@code x}, {@code y}, and {@code z} are world coordinates.
     *
     * <p>
     * {@code matcher} runs on a {@link BlockState}, which has no world position. Its result must depend only on the
     * state.
     *
     * <p>
     * {@code action} can safely change the block at {@code x}, {@code y}, {@code z}. If it changes another block in the
     * section, the scan may still use the old block.
     *
     * @param chunk the chunk that {@code section} is in
     */
    public static void forEachBlock(Chunk chunk, ExtendedBlockStorage section, Predicate<BlockState> matcher,
            BlockAction action) {
        ObjIntConsumer<BlockState> indexedAction = (state, index) -> action.accept(
                state,
                chunk.xPosition * 16 + (index & 15),
                section.getYLocation() + (index >> 8),
                chunk.zPosition * 16 + (index >> 4 & 15));
        PalettizedArray<BlockState> states = BlockStates.findSectionStates(section);
        if (states != null) {
            states.forEachEntry(matcher, indexedAction);
            return;
        }

        Reference2BooleanMap<BlockState> results = new Reference2BooleanOpenHashMap<>();
        BlockState previous = null;
        boolean matches = false;
        for (int i = 0; i < SECTION_SIZE; i++) {
            BlockState state = readState(section, null, i);
            if (state != previous) {
                previous = state;
                if (!results.containsKey(state)) {
                    results.put(state, matcher.test(state));
                }
                matches = results.getBoolean(state);
            }
            if (matches) {
                indexedAction.accept(state, i);
            }
        }
    }

    /** Returns a new map with the number of blocks of each state in the section, air included. */
    public static Reference2IntMap<BlockState> getStateCounts(ExtendedBlockStorage section) {
        PalettizedArray<BlockState> states = BlockStates.findSectionStates(section);
        Reference2IntOpenHashMap<BlockState> stateCounts = new Reference2IntOpenHashMap<>();
        if (hasPalette(states)) {
            int[] indexCounts = states.countEntriesPerIndex();
            for (int i = 0; i < indexCounts.length; i++) {
                if (indexCounts[i] > 0) {
                    // a damaged save can have an index past the palette. Such a block reads as air
                    BlockState state = i < states.getPaletteSize() ? states.getPaletteObject(i) : BlockStates.AIR;
                    stateCounts.addTo(state, indexCounts[i]);
                }
            }
            return stateCounts;
        }
        for (int i = 0; i < SECTION_SIZE; i++) {
            stateCounts.addTo(readState(section, states, i), 1);
        }
        return stateCounts;
    }

    private static boolean mayContain(@Nullable PalettizedArray<BlockState> states, Predicate<BlockState> matcher) {
        if (!hasPalette(states)) {
            return true;
        }
        for (int i = 0; i < states.getPaletteSize(); i++) {
            if (matcher.test(states.getPaletteObject(i))) {
                return true;
            }
        }
        return matcher.test(BlockStates.AIR) && states.hasEntryPastPalette();
    }

    private static boolean contains(ExtendedBlockStorage section, @Nullable PalettizedArray<BlockState> states,
            Predicate<BlockState> matcher) {
        if (hasPalette(states)) {
            for (int i = 0; i < states.getPaletteSize(); i++) {
                if (matcher.test(states.getPaletteObject(i)) && states.countEntriesWithIndex(i) > 0) {
                    return true;
                }
            }
            return matcher.test(BlockStates.AIR) && states.hasEntryPastPalette();
        }
        for (int i = 0; i < SECTION_SIZE; i++) {
            if (matcher.test(readState(section, states, i))) {
                return true;
            }
        }
        return false;
    }

    private static PalettizedArray<BlockState> getStoredStates(ExtendedBlockStorage section) {
        PalettizedArray<BlockState> states = BlockStates.findSectionStates(section);
        if (states == null) {
            throw new IllegalStateException(
                    "A query for a block state needs a mod that stores block states in palettes "
                            + "(install Palettized)");
        }
        return states;
    }

    private static boolean hasPalette(@Nullable PalettizedArray<BlockState> states) {
        return states != null && states.getPaletteSize() > 0;
    }

    private static boolean isBlockMeta(BlockState state, int blockId, int metadata) {
        return state.getBlockId() == blockId && state.getMetadata() == metadata;
    }

    private static BlockState readState(ExtendedBlockStorage section, @Nullable PalettizedArray<BlockState> states,
            int index) {
        if (states != null) {
            return states.getObject(index);
        }
        int x = index & 15;
        int y = index >> 8;
        int z = index >> 4 & 15;
        return BlockStates.getState(section.getBlockByExtId(x, y, z), section.getExtBlockMetadata(x, y, z));
    }

    @FunctionalInterface
    public interface BlockAction {

        void accept(BlockState state, int x, int y, int z);
    }
}
