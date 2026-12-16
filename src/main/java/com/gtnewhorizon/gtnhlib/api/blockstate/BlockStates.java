package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.block.Block;

import com.gtnewhorizon.gtnhlib.blockstate.mixin.BlockStateHolder;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.LoaderState;

/**
 * Creates and finds the {@link BlockState} of each block and metadata. A state is created on the first request, and
 * stays until the game closes. A registered {@link IBlockStateStorage} gives each state an ID.
 *
 * <p>
 * Any thread may call these methods. Chunks load on Forge's chunk I/O thread, the server thread and the client thread.
 */
public final class BlockStates {

    public static final int MAX_METADATA = 0xFFFF;

    private static final int MIN_STATES_PER_BLOCK = 16;
    private static final Object LOCK = new Object();
    // the states of block IDs without a registered block. Code reads and writes the map under LOCK
    private static final Map<Long, BlockState> UNREGISTERED_STATES = new HashMap<>();
    // the states created before registerStorage() while a storage can register. Code reads and writes the list under
    // LOCK
    private static final List<BlockState> UNNUMBERED_STATES = new ArrayList<>();
    // code writes the storage under LOCK
    @Nullable
    private static volatile IBlockStateStorage storage;

    // class initialization calls getState() for AIR. AIR is declared after the fields that getState() reads
    /** The first state that {@link IBlockStateStorage#addState} receives. */
    public static final BlockState AIR = getState(0, 0);

    private BlockStates() {}

    /**
     * Returns the state of the block with {@code blockId} in FML's ID map, with {@code metadata}. A block ID without a
     * registered block gets a state that reads as air.
     */
    public static BlockState getState(int blockId, int metadata) {
        Block block = Block.getBlockById(blockId);
        // FML's registry returns air for a block ID without a block
        if (Block.getIdFromBlock(block) == blockId) {
            BlockState found = findState(block, metadata);
            return found != null ? found : internRegisteredState(block, metadata);
        }
        synchronized (LOCK) {
            Long key = (long) blockId << Integer.SIZE | metadata;
            BlockState state = UNREGISTERED_STATES.get(key);
            if (state == null) {
                state = BlockState.createUnregisteredState(blockId, metadata);
                number(state);
                UNREGISTERED_STATES.put(key, state);
            }
            return state;
        }
    }

    /** Returns the state of a registered {@code block} with {@code metadata}, or null before the state exists. */
    @Nullable
    public static BlockState findState(Block block, int metadata) {
        BlockState[] blockStates = ((BlockStateHolder) block).gtnhlib$getStates();
        return blockStates != null && metadata < blockStates.length ? blockStates[metadata] : null;
    }

    /** Returns the state of the block of {@code state} with {@code metadata}. */
    public static BlockState getStateWithMetadata(BlockState state, int metadata) {
        if (!state.isRegistered()) {
            return getState(state.getBlockId(), metadata);
        }
        BlockState found = findState(state.getBlock(), metadata);
        return found != null ? found : internRegisteredState(state.getBlock(), metadata);
    }

    /**
     * Registers the storage of block states, and gives each existing state a storage ID.
     *
     * @throws IllegalStateException if a storage is registered already, or mod loading has passed preInit
     */
    public static void registerStorage(IBlockStateStorage newStorage) {
        synchronized (LOCK) {
            if (storage != null) {
                throw new IllegalStateException("A block state storage is registered already");
            }
            if (!canRegisterStorage()) {
                throw new IllegalStateException(
                        "Block state storage " + newStorage.getClass().getName()
                                + " registered after preInit (expected a registration in preInit)");
            }
            for (BlockState state : UNNUMBERED_STATES) {
                state.setStorageId(newStorage.addState(state));
            }
            UNNUMBERED_STATES.clear();
            storage = newStorage;
        }
    }

    // the threads that load chunks start after preInit, and read storage IDs without LOCK
    private static boolean canRegisterStorage() {
        return !Loader.instance().hasReachedState(LoaderState.INITIALIZATION);
    }

    private static BlockState internRegisteredState(Block block, int metadata) {
        synchronized (LOCK) {
            BlockState found = findState(block, metadata);
            if (found != null) {
                return found;
            }
            BlockState state = BlockState.createRegisteredState(block, metadata);
            number(state);
            BlockStateHolder holder = (BlockStateHolder) block;
            BlockState[] blockStates = holder.gtnhlib$getStates();
            if (blockStates == null || metadata >= blockStates.length) {
                int length = blockStates == null ? MIN_STATES_PER_BLOCK : blockStates.length * 2;
                length = Math.min(Math.max(length, metadata + 1), MAX_METADATA + 1);
                blockStates = blockStates == null ? new BlockState[length] : Arrays.copyOf(blockStates, length);
            } else {
                // the storage ID of a state isn't final. A thread without LOCK reads the ID safely only from an array
                // written to the volatile field, so the state goes into a copy
                blockStates = blockStates.clone();
            }
            blockStates[metadata] = state;
            holder.gtnhlib$setStates(blockStates);
            return state;
        }
    }

    // callers hold LOCK
    private static void number(BlockState state) {
        IBlockStateStorage registered = storage;
        if (registered != null) {
            state.setStorageId(registered.addState(state));
        } else if (canRegisterStorage()) {
            UNNUMBERED_STATES.add(state);
        }
    }
}
