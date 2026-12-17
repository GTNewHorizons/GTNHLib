package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import org.jetbrains.annotations.ApiStatus;

import com.gtnewhorizon.gtnhlib.GTNHLib;
import com.gtnewhorizon.gtnhlib.blockstate.mixin.BlockStateHolder;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.LoaderState;

/**
 * Returns the {@link BlockState} of a block and its values, and reads and writes the states of worlds. A state is
 * created on the first request, and stays until the game closes. A registered {@link IBlockStateStorage} gives each
 * state an ID.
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
    // the blocks with a logged reset of saved values. Code reads and writes the set under LOCK
    private static final Set<Block> RESET_BLOCKS = new HashSet<>();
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
     * Returns the state of the block with {@code blockId} in FML's ID map, with {@code metadata} and saved values.
     * {@code savedValueNames} maps the name of each saved property to the name of the value. A property without a valid
     * value name gets the default value, and the first reset of each block is logged.
     *
     * @throws IllegalArgumentException if {@code metadata} is outside 0 to {@link #MAX_METADATA}
     */
    public static BlockState getState(int blockId, int metadata, Map<String, String> savedValueNames) {
        BlockState state = getState(blockId, metadata);
        PropertyDefinition definition = state.getDefinition();
        if (!definition.hasSavedProperties()) {
            return state;
        }
        List<SavedProperty<?>> savedProperties = definition.getSavedProperties();
        Object[] savedValues = definition.getSavedDefaults().clone();
        boolean isReset = savedValueNames.size() != savedValues.length;
        for (int i = 0; i < savedValues.length; i++) {
            BlockProperty<?> property = savedProperties.get(i);
            String valueName = savedValueNames.get(property.getName());
            Object value = valueName != null ? property.findValue(valueName) : null;
            if (value != null) {
                savedValues[i] = value;
            } else {
                isReset = true;
            }
        }
        if (isReset) {
            logReset(state.getBlock(), savedValueNames, savedProperties);
        }
        return getState(state.getBlock(), metadata, savedValues);
    }

    /**
     * Returns the state of {@code block} with {@code metadata} and the default saved values.
     *
     * @throws IllegalArgumentException if {@code block} isn't registered, or {@code metadata} is outside 0 to
     *                                  {@link #MAX_METADATA}
     */
    public static BlockState getState(Block block, int metadata) {
        checkMetadata(metadata);
        BlockState found = findState(block, metadata);
        return found != null ? found
                : internRegisteredState(block, metadata, getCache(block).definition.getSavedDefaults());
    }

    /**
     * Returns the state of {@code block} with {@code metadata} and {@code savedValues}, which has one value for each
     * property of {@link PropertyDefinition#getSavedProperties} in that order.
     *
     * @throws IllegalArgumentException if {@code block} isn't registered, {@code metadata} is outside 0 to
     *                                  {@link #MAX_METADATA}, or a property doesn't have the saved value
     */
    public static BlockState getState(Block block, int metadata, Object[] savedValues) {
        BlockStateCache cache = getCache(block);
        if (Arrays.equals(savedValues, cache.definition.getSavedDefaults())) {
            return getState(block, metadata);
        }
        checkMetadata(metadata);
        checkSavedValues(block, cache.definition, savedValues);
        BlockState found = cache.findState(metadata, savedValues);
        return found != null ? found : internRegisteredState(block, metadata, savedValues.clone());
    }

    /**
     * Returns the state of a registered {@code block} with {@code metadata} and the default saved values, or null
     * before the state exists.
     */
    @Nullable
    public static BlockState findState(Block block, int metadata) {
        BlockStateCache cache = ((BlockStateHolder) block).gtnhlib$getStateCache();
        return cache != null ? cache.findState(metadata) : null;
    }

    /**
     * Returns the value of {@code property} at a position.
     * {@link #getValue(IBlockAccess, int, int, int, BlockProperty, Object)} lists the methods of a block that need a
     * fallback.
     *
     * @throws IllegalArgumentException if the block at the position doesn't have {@code property}
     * @throws IllegalStateException    if the reader of a {@link ContextualProperty} returns a value that the property
     *                                  doesn't have
     */
    public static <T> T getValue(IBlockAccess access, int x, int y, int z, BlockProperty<T> property) {
        BlockState state = getState(access, x, y, z);
        state.checkProperty(property);
        return property.read(access, x, y, z, state);
    }

    /**
     * Returns the value of {@code property} at a position, or {@code fallback} when the block at the position doesn't
     * have the property. The game calls some methods of a block with a position that has another block:
     * <ul>
     * <li>{@code colorMultiplier()} and other render methods, while a piston moves the block</li>
     * <li>{@code breakBlock()}, after the game sets the new block. {@code onBlockPreDestroy()} can still read the
     * value.</li>
     * <li>{@code getDrops()}, after a player breaks the block</li>
     * </ul>
     *
     * @throws IllegalStateException if the reader of a {@link ContextualProperty} returns a value that the property
     *                               doesn't have
     */
    public static <T> T getValue(IBlockAccess access, int x, int y, int z, BlockProperty<T> property, T fallback) {
        BlockState state = getState(access, x, y, z);
        return state.getDefinition().hasProperty(property) ? property.read(access, x, y, z, state) : fallback;
    }

    /**
     * Sets the value of {@code property} at a position, and returns whether the value changed. {@link #setState} has
     * the effects and {@code flags}.
     *
     * @throws IllegalArgumentException if the block at the position doesn't have {@code property}, or the property
     *                                  doesn't have {@code value}
     */
    public static <T> boolean setValue(World world, int x, int y, int z, StateProperty<T> property, T value,
            int flags) {
        return setState(world, x, y, z, getState(world, x, y, z).with(property, value), flags);
    }

    /**
     * Returns the state at a position. The state has the default saved values unless {@code access} is an
     * {@link IBlockStateAccess} or a {@link World} that stores its blocks in chunks.
     */
    public static BlockState getState(IBlockAccess access, int x, int y, int z) {
        if (access instanceof IBlockStateAccess stateAccess) {
            return stateAccess.gtnhlib$getState(x, y, z);
        }
        BlockState stored = access instanceof World world ? findStoredState(world, x, y, z) : null;
        return stored != null ? stored : getState(access.getBlock(x, y, z), access.getBlockMetadata(x, y, z));
    }

    /** Returns the storage's state, or null without a storage or in a world that doesn't store its blocks in chunks. */
    @Nullable
    private static BlockState findStoredState(World world, int x, int y, int z) {
        IBlockStateStorage registered = storage;
        if (registered == null || world.getChunkProvider() == null) {
            return null;
        }
        BlockState stored = registered.getState(world, x, y, z);
        // the preview worlds of mods such as Schematica override getBlock(), and their chunks are empty. Compare the
        // state with getBlock()
        boolean isWorldState = world instanceof WorldServer || (stored.getBlock() == world.getBlock(x, y, z)
                && stored.getMetadata() == world.getBlockMetadata(x, y, z));
        return isWorldState ? stored : null;
    }

    /**
     * Returns the state at a position with the values of the contextual properties.
     *
     * @throws IllegalStateException if a reader returns a value that its property doesn't have
     */
    public static ContextualState getContextualState(IBlockAccess access, int x, int y, int z) {
        return ContextualState.read(access, x, y, z, getState(access, x, y, z));
    }

    /**
     * Sets the state at a position, and returns whether the state changed. A state of another block has the effects and
     * {@code flags} of {@link World#setBlock(int, int, int, Block, int, int)}. A state of the same block has the
     * effects and {@code flags} of {@link World#setBlockMetadataWithNotify}, so the tile entity stays. A world that
     * doesn't store its blocks in chunks gets the block and the metadata without the saved values.
     *
     * @throws IllegalStateException if the block has saved properties and no storage is registered
     */
    public static boolean setState(World world, int x, int y, int z, BlockState state, int flags) {
        IBlockStateStorage registered = storage;
        if (registered != null && findStoredState(world, x, y, z) != null) {
            return registered.setState(world, x, y, z, state, flags);
        }
        if (registered == null && state.getDefinition().hasSavedProperties()) {
            throw new IllegalStateException(
                    "Block state " + state
                            + " has saved properties, and no block state storage is registered (expected a mod that"
                            + " calls BlockStates.registerStorage())");
        }
        if (world.getBlock(x, y, z) == state.getBlock()) {
            return world.setBlockMetadataWithNotify(x, y, z, state.getMetadata(), flags);
        }
        return world.setBlock(x, y, z, state.getBlock(), state.getMetadata(), flags);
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
     * @throws IllegalArgumentException if {@code block} isn't registered, or the block's definition is invalid
     * @throws IllegalStateException    if the block's definition is being built
     */
    public static PropertyDefinition getDefinition(Block block) {
        return getCache(block).definition;
    }

    /**
     * Builds the definition of each registered block.
     *
     * @throws IllegalArgumentException if a block's definition is invalid
     * @throws IllegalStateException    if a block has saved properties and no storage is registered
     */
    @ApiStatus.Internal
    public static void checkDefinitions() {
        List<String> savingBlocks = new ArrayList<>();
        for (Object block : Block.blockRegistry) {
            if (getDefinition((Block) block).hasSavedProperties()) {
                savingBlocks.add(Block.blockRegistry.getNameForObject(block));
            }
        }
        if (storage == null && !savingBlocks.isEmpty()) {
            throw new IllegalStateException(
                    "Blocks " + savingBlocks
                            + " have saved properties, and no block state storage is registered (expected a mod that"
                            + " calls BlockStates.registerStorage())");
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

    private static void checkSavedValues(Block block, PropertyDefinition definition, Object[] savedValues) {
        List<SavedProperty<?>> savedProperties = definition.getSavedProperties();
        boolean isValid = savedValues.length == savedProperties.size();
        for (int i = 0; isValid && i < savedValues.length; i++) {
            isValid = savedProperties.get(i).indexOf(savedValues[i]) >= 0;
        }
        if (!isValid) {
            throw new IllegalArgumentException(
                    "Saved values " + Arrays.toString(savedValues)
                            + " of block "
                            + Block.blockRegistry.getNameForObject(block)
                            + " (expected one value of each of "
                            + savedProperties
                            + ")");
        }
    }

    // the state keeps the array, so callers don't write into it
    private static BlockState internRegisteredState(Block block, int metadata, Object[] savedValues) {
        synchronized (LOCK) {
            BlockStateCache cache = getCache(block);
            BlockState found = cache.findState(metadata, savedValues);
            if (found != null) {
                return found;
            }
            BlockState state = BlockState.createRegisteredState(block, metadata, cache.definition, savedValues);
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
        if (Block.getIdFromBlock(block) < 0) {
            throw new IllegalArgumentException(
                    "Block " + block
                            + " of "
                            + block.getClass().getName()
                            + " isn't registered (expected a registered block)");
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

    private static void logReset(Block block, Map<String, String> savedValueNames,
            List<SavedProperty<?>> savedProperties) {
        synchronized (LOCK) {
            if (RESET_BLOCKS.add(block)) {
                GTNHLib.LOG.warn(
                        "blockstate.saved.reset block={} saved={} defined={}",
                        Block.blockRegistry.getNameForObject(block),
                        savedValueNames,
                        savedProperties);
            }
        }
    }
}
