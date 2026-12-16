package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.block.Block;

import org.jetbrains.annotations.ApiStatus;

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

    private static final Object LOCK = new Object();
    // the definers of blocks of other mods, until the block's definition is built. Code reads and writes the map under
    // LOCK
    private static final Map<Block, Consumer<PropertyDefinition.Builder>> EXTERNAL_DEFINITIONS = new HashMap<>();
    // the blocks whose definers are running. Code reads and writes the set under LOCK
    private static final Set<Block> BLOCKS_IN_DEFINITION = new HashSet<>();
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
     *
     * @throws IllegalArgumentException if {@code metadata} is outside 0 to {@link #MAX_METADATA}
     */
    public static BlockState getState(int blockId, int metadata) {
        Block block = Block.getBlockById(blockId);
        // FML's registry returns air for a block ID without a block
        if (Block.getIdFromBlock(block) == blockId) {
            return getState(block, metadata);
        }
        checkMetadata(metadata);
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

    /**
     * @throws IllegalArgumentException if {@code block} isn't registered, or {@code metadata} is outside 0 to
     *                                  {@link #MAX_METADATA}
     */
    public static BlockState getState(Block block, int metadata) {
        checkMetadata(metadata);
        BlockState found = findState(block, metadata);
        return found != null ? found : internRegisteredState(block, metadata);
    }

    /** Returns the state of a registered {@code block} with {@code metadata}, or null before the state exists. */
    @Nullable
    public static BlockState findState(Block block, int metadata) {
        BlockStateCache cache = ((BlockStateHolder) block).gtnhlib$getStateCache();
        return cache != null ? cache.findState(metadata) : null;
    }

    /**
     * Defines the properties of a block of another mod.
     *
     * @throws IllegalStateException if the block has a definition already
     */
    public static void defineProperties(Block block, Consumer<PropertyDefinition.Builder> definer) {
        synchronized (LOCK) {
            boolean hasDefinition = block instanceof IBlockWithProperties || EXTERNAL_DEFINITIONS.containsKey(block)
                    || ((BlockStateHolder) block).gtnhlib$getStateCache() != null;
            if (hasDefinition) {
                throw new IllegalStateException(
                        "Block " + Block.blockRegistry.getNameForObject(block)
                                + " has a definition already (expected one definition, before code reads the block's"
                                + " definition or states, and before loading completes)");
            }
            EXTERNAL_DEFINITIONS.put(block, definer);
        }
    }

    /**
     * @throws IllegalArgumentException if the block's definition is invalid
     * @throws IllegalStateException    if the block's definition is being built
     */
    public static PropertyDefinition getDefinition(Block block) {
        return getCache(block).definition;
    }

    /**
     * Builds the definition of each registered block.
     *
     * @throws IllegalArgumentException if a block's definition is invalid
     */
    @ApiStatus.Internal
    public static void checkDefinitions() {
        for (Object block : Block.blockRegistry) {
            getDefinition((Block) block);
        }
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

    private static void checkMetadata(int metadata) {
        if (metadata < 0 || metadata > MAX_METADATA) {
            throw new IllegalArgumentException("Metadata " + metadata + " (expected 0 to " + MAX_METADATA + ")");
        }
    }

    private static BlockState internRegisteredState(Block block, int metadata) {
        if (Block.getIdFromBlock(block) < 0) {
            throw new IllegalArgumentException(
                    "Block " + block
                            + " of "
                            + block.getClass().getName()
                            + " isn't registered (expected a registered block)");
        }
        synchronized (LOCK) {
            BlockStateCache cache = getCache(block);
            BlockState found = cache.findState(metadata);
            if (found != null) {
                return found;
            }
            BlockState state = BlockState.createRegisteredState(block, metadata, cache.definition);
            number(state);
            cache.addState(state);
            return state;
        }
    }

    private static BlockStateCache getCache(Block block) {
        BlockStateHolder holder = (BlockStateHolder) block;
        BlockStateCache cache = holder.gtnhlib$getStateCache();
        if (cache != null) {
            return cache;
        }
        synchronized (LOCK) {
            cache = holder.gtnhlib$getStateCache();
            if (cache != null) {
                return cache;
            }
            if (!BLOCKS_IN_DEFINITION.add(block)) {
                throw new IllegalStateException(
                        "The property definition of block " + Block.blockRegistry.getNameForObject(block)
                                + " reads the block's own definition or states");
            }
            try {
                cache = new BlockStateCache(buildDefinition(block));
            } finally {
                BLOCKS_IN_DEFINITION.remove(block);
            }
            holder.gtnhlib$setStateCache(cache);
            EXTERNAL_DEFINITIONS.remove(block);
            return cache;
        }
    }

    // callers hold LOCK
    private static PropertyDefinition buildDefinition(Block block) {
        PropertyDefinition.Builder builder = new PropertyDefinition.Builder(
                String.valueOf(Block.blockRegistry.getNameForObject(block)));
        if (block instanceof IBlockWithProperties definingBlock) {
            definingBlock.defineProperties(builder);
        } else {
            Consumer<PropertyDefinition.Builder> definer = EXTERNAL_DEFINITIONS.get(block);
            if (definer != null) {
                definer.accept(builder);
            }
        }
        return builder.build();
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
