package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

import org.jetbrains.annotations.ApiStatus;

import com.github.bsideup.jabel.Desugar;
import com.gtnewhorizon.gtnhlib.GTNHLib;
import com.gtnewhorizon.gtnhlib.blockstate.mixin.BlockStateHolder;
import com.gtnewhorizon.gtnhlib.datastructs.palette.PalettizedArray;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.LoaderState;
import cpw.mods.fml.common.ModContainer;

/**
 * {@code BlockStates} reads and changes the {@link BlockState} of a block in a world:
 *
 * <pre>
 * ForgeDirection facing = BlockStates.getValue(world, x, y, z, FACING);
 * BlockStates.setValue(world, x, y, z, FACING, ForgeDirection.NORTH, 3);
 * </pre>
 *
 * The last argument of {@link #setValue} and {@link #setState} is the {@code flags} of {@code World.setBlock()}.
 *
 * <p>
 * The methods that don't take a world are thread safe.
 */
public final class BlockStates {

    public static final int MAX_METADATA = 0xFFFF;

    // guards the collections below, and writes to `storage`
    private static final Object LOCK = new Object();
    private static final Map<Block, List<ExternalDefiner>> EXTERNAL_DEFINITIONS = new HashMap<>();
    private static final Map<Class<?>, List<ExternalDefiner>> CLASS_DEFINITIONS = new HashMap<>();
    // a definer that reads the definition or a BlockState of its own block finds the block here
    private static final Set<Block> BLOCKS_IN_DEFINITION = new HashSet<>();
    // by block ID and metadata, for a block ID without a registered block
    private static final Map<Long, BlockState> UNREGISTERED_STATES = new HashMap<>();
    // registerStorage() gives each a storage ID
    private static final List<BlockState> UNNUMBERED_STATES = new ArrayList<>();
    // the blocks with a logged reset of saved values
    private static final Set<Block> RESET_BLOCKS = new HashSet<>();
    @Nullable
    private static volatile IBlockStateStorage storage;

    public static final BlockState AIR = getState(0, 0);

    private BlockStates() {}

    /**
     * Returns the value of {@code property} at a position. Use {@link BlockState#hasProperty} to verify that the block
     * has the property, or pass a fallback to {@link #getValue(IBlockAccess, int, int, int, BlockProperty, Object)}.
     *
     * @throws IllegalArgumentException if the block at the position doesn't have {@code property}
     * @throws IllegalStateException    for a value that {@link IContextualReader#read} rejects
     */
    public static <T> T getValue(IBlockAccess access, int x, int y, int z, BlockProperty<T> property) {
        BlockState state = getState(access, x, y, z);
        state.checkProperty(property);
        return property.read(access, x, y, z, state);
    }

    /**
     * Returns the value of {@code property} at a position, or {@code fallback} when the block at the position doesn't
     * have the property. Use this in a method that the game calls on a block that might not be at the position.
     *
     * @throws IllegalStateException for a value that {@link IContextualReader#read} rejects
     */
    public static <T> T getValue(IBlockAccess access, int x, int y, int z, BlockProperty<T> property, T fallback) {
        BlockState state = getState(access, x, y, z);
        return state.getDefinition().hasProperty(property) ? property.read(access, x, y, z, state) : fallback;
    }

    /**
     * Sets the value of {@code property} at a position, and returns whether the value changed. This works as
     * {@link #setState} does, with the same {@code flags}.
     *
     * @throws IllegalArgumentException for a property or a value that {@link BlockState#with} rejects
     */
    public static <T> boolean setValue(World world, int x, int y, int z, StateProperty<T> property, T value,
            int flags) {
        return setState(world, x, y, z, getState(world, x, y, z).with(property, value), flags);
    }

    /**
     * Returns the {@code BlockState} at a position. {@link SavedProperty} values come from a {@link World} or an
     * {@link IBlockStateAccess}. For another {@code access}, or a fake world, they are the defaults.
     */
    public static BlockState getState(IBlockAccess access, int x, int y, int z) {
        if (access instanceof IBlockStateAccess stateAccess) {
            return stateAccess.gtnhlib$getState(x, y, z);
        }
        BlockState stored = access instanceof World world ? findStoredState(world, x, y, z) : null;
        return stored != null ? stored : getState(access.getBlock(x, y, z), access.getBlockMetadata(x, y, z));
    }

    /**
     * Returns the storage's {@code BlockState}, or null without a storage or in a world that doesn't store its blocks
     * in chunks.
     */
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

    @Nullable
    static PalettizedArray<BlockState> findSectionStates(ExtendedBlockStorage section) {
        IBlockStateStorage registered = storage;
        return registered != null ? registered.getSectionStates(section) : null;
    }

    /**
     * Returns the {@code BlockState} at a position with a value for each {@link ContextualProperty} of the block.
     *
     * @throws IllegalStateException for a value that {@link IContextualReader#read} rejects
     */
    public static ContextualState getContextualState(IBlockAccess access, int x, int y, int z) {
        BlockState state = getState(access, x, y, z);
        return new ContextualState(state, state.getDefinition().readContextualValues(access, x, y, z, state));
    }

    /**
     * Returns the {@code ContextualState} of an item:
     *
     * <pre>
     * 
     * ForgeDirection facing = BlockStates.getContextualState(stack).get(FACING);
     * </pre>
     *
     * The metadata is {@link Item#getMetadata} of the item's damage, and each {@link SavedProperty} and
     * {@link ContextualProperty} has the default value, or the value of an {@link IContextualReader#ofState} reader. An
     * {@link IItemStateReader} of the block can change the values. An item without a block has the state {@link #AIR}.
     *
     * @throws IllegalStateException for a value that {@link IContextualReader#read} rejects
     */
    public static ContextualState getContextualState(ItemStack stack) {
        Item item = stack.getItem();
        Block block = Block.getBlockFromItem(item);
        BlockState state = block == AIR.getBlock() ? AIR : getState(block, item.getMetadata(stack.getItemDamage()));
        return state.getDefinition().readItemState(stack, getContextualState(state));
    }

    /**
     * Returns {@code state} with a value for each {@link ContextualProperty}. The value is the default, or the value of
     * an {@link IContextualReader#ofState} reader. Use this for a block without a position.
     *
     * @throws IllegalStateException for a value that {@link IContextualReader#read} rejects
     */
    public static ContextualState getContextualState(BlockState state) {
        return new ContextualState(state, state.getDefinition().readContextualValues(state));
    }

    /**
     * Sets the {@code BlockState} at a position, and returns whether the {@code BlockState} changed. This works as
     * {@code World.setBlock()} does, with the same {@code flags}.
     *
     * <p>
     * When the block at the position is already the block of {@code state}, the tile entity stays, and the light isn't
     * updated. If the light of the block depends on the {@code BlockState}, call {@link World#func_147451_t} after this
     * method.
     *
     * <p>
     * A fake world doesn't store {@link SavedProperty} values. When {@code state} has a saved value other than the
     * default, this method returns false there and doesn't change the block.
     *
     * @throws IllegalStateException if the block has a {@link SavedProperty} and no storage is registered
     */
    public static boolean setState(World world, int x, int y, int z, BlockState state, int flags) {
        IBlockStateStorage registered = storage;
        if (registered != null && findStoredState(world, x, y, z) != null) {
            return registered.setState(world, x, y, z, state, flags);
        }
        if (registered == null && state.getDefinition().hasSavedProperties()) {
            throw new IllegalStateException(
                    "Block state " + state
                            + " has saved properties, which need a mod that stores them (install Palettized)");
        }
        if (state.getSavedValues() != state.getDefinition().getSavedDefaults()) {
            return false;
        }
        if (world.getBlock(x, y, z) == state.getBlock()) {
            return world.setBlockMetadataWithNotify(x, y, z, state.getMetadata(), flags);
        }
        return world.setBlock(x, y, z, state.getBlock(), state.getMetadata(), flags);
    }

    /**
     * Returns the {@code BlockState} of {@code block} with {@code metadata} and the default saved values.
     *
     * @throws IllegalArgumentException for an unregistered block, or a metadata outside 0 to {@link #MAX_METADATA}
     */
    public static BlockState getState(Block block, int metadata) {
        checkMetadata(metadata);
        BlockState found = findState(block, metadata);
        return found != null ? found
                : internRegisteredState(block, metadata, getCache(block).definition.getSavedDefaults());
    }

    /**
     * Adds properties to a block of another mod. Call this in a mod's preInit, before code reads a {@code BlockState}
     * of the block. Several mods can add properties to one block. The properties of
     * {@link IBlockWithProperties#defineProperties} come first, then the properties of each mod, by mod ID, and then
     * {@link VanillaProperties}. To add properties to each block of a class, call
     * {@link #defineProperties(Class, Consumer)}.
     *
     * @throws IllegalStateException if code has read the block's definition already, or the call isn't in a mod's
     *                               preInit
     */
    public static void defineProperties(Block block, Consumer<PropertyDefinition.Builder> definer) {
        ExternalDefiner external = createExternalDefiner(
                "block " + Block.blockRegistry.getNameForObject(block),
                (definedBlock, properties) -> definer.accept(properties));
        synchronized (LOCK) {
            checkUndefined(block);
            EXTERNAL_DEFINITIONS.computeIfAbsent(block, key -> new ArrayList<>()).add(external);
        }
    }

    /**
     * Adds properties to each block that is an instance of {@code blockClass}. The block can be from another mod, and
     * can be registered after this call:
     *
     * <pre>
     * BlockStates.defineProperties(BlockStairs.class, properties -&gt; properties.add(FACING, HALF));
     * </pre>
     *
     * Call this in a mod's preInit, before code reads a {@code BlockState} of such a block. The properties of each mod
     * are in this order: the properties of the block, of the block's class, and of each superclass.
     *
     * @throws IllegalStateException if code has read the definition of such a block already, or the call isn't in a
     *                               mod's preInit
     */
    public static void defineProperties(Class<? extends Block> blockClass,
            Consumer<PropertyDefinition.Builder> definer) {
        defineProperties(blockClass, (block, properties) -> definer.accept(properties));
    }

    /** Adds properties that depend on the block. {@code definer} runs once for each block of {@code blockClass}. */
    static void defineProperties(Class<? extends Block> blockClass,
            BiConsumer<Block, PropertyDefinition.Builder> definer) {
        ExternalDefiner external = createExternalDefiner(blockClass.getName(), definer);
        synchronized (LOCK) {
            for (Object block : Block.blockRegistry) {
                if (blockClass.isInstance(block)) {
                    checkUndefined((Block) block);
                }
            }
            CLASS_DEFINITIONS.computeIfAbsent(blockClass, key -> new ArrayList<>()).add(external);
        }
    }

    private static ExternalDefiner createExternalDefiner(String target,
            BiConsumer<Block, PropertyDefinition.Builder> definer) {
        ModContainer mod = Loader.instance().activeModContainer();
        if (mod == null || !isPreInit()) {
            throw new IllegalStateException(
                    "Properties of " + target
                            + " defined outside preInit (expected BlockStates.defineProperties() in a mod's preInit)");
        }
        return new ExternalDefiner(mod.getModId(), definer);
    }

    private static void checkUndefined(Block block) {
        if (((BlockStateHolder) block).gtnhlib$getStateCache() != null) {
            throw new IllegalStateException(
                    "Block " + Block.blockRegistry.getNameForObject(block)
                            + " has a definition already (expected BlockStates.defineProperties() before code reads"
                            + " the block's definition or states)");
        }
    }

    /**
     * Returns the {@link PropertyDefinition} of {@code block}.
     *
     * @throws IllegalArgumentException if {@code block} isn't registered, or the block's definition is invalid
     */
    public static PropertyDefinition getDefinition(Block block) {
        return getCache(block).definition;
    }

    // methods for an `IBlockStateStorage`, not for BlockState users

    /**
     * Returns the {@code BlockState} of the block with {@code blockId} in FML's ID map, with {@code metadata}. A block
     * ID without a registered block gets a {@code BlockState} that reads as air.
     *
     * @throws IllegalArgumentException if {@code metadata} is outside 0 to {@link #MAX_METADATA}
     */
    @ApiStatus.Internal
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
     * Returns the {@code BlockState} of the block with {@code blockId} in FML's ID map, with {@code metadata} and saved
     * values. {@code savedValueNames} maps the name of each {@link SavedProperty} to the name of the value. A property
     * without a valid value name gets the default value, and the first reset of each block is logged.
     *
     * @throws IllegalArgumentException if {@code metadata} is outside 0 to {@link #MAX_METADATA}
     */
    @ApiStatus.Internal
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
     * Returns the {@code BlockState} of {@code block} with {@code metadata} and {@code savedValues}, which has one
     * value for each property of {@link PropertyDefinition#getSavedProperties} in that order.
     *
     * @throws IllegalArgumentException for an unregistered block, an invalid metadata, or an unlisted saved value
     */
    @ApiStatus.Internal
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
     * Returns the {@code BlockState} of a registered {@code block} with {@code metadata} and the default saved values,
     * or null before the {@code BlockState} exists.
     */
    @ApiStatus.Internal
    @Nullable
    public static BlockState findState(Block block, int metadata) {
        BlockStateCache cache = ((BlockStateHolder) block).gtnhlib$getStateCache();
        return cache != null ? cache.findState(metadata) : null;
    }

    /**
     * Registers {@code newStorage}, and gives each existing {@code BlockState} a storage ID. Call this in preInit.
     *
     * @throws IllegalStateException if a storage is registered already, or mod loading has passed preInit
     */
    @ApiStatus.Internal
    public static void registerStorage(IBlockStateStorage newStorage) {
        synchronized (LOCK) {
            if (storage != null) {
                throw new IllegalStateException("A block state storage is registered already");
            }
            // the threads that load chunks start after preInit, and read storage IDs without LOCK
            if (!isPreInit()) {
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

    /**
     * Builds the definition of each registered block.
     *
     * @throws IllegalArgumentException if a block's definition is invalid
     * @throws IllegalStateException    if a block has a {@link SavedProperty} and no storage is registered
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
                            + " have saved properties, which need a mod that stores them (install Palettized)");
        }
    }

    private static boolean isPreInit() {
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
        String blockName = String.valueOf(Block.blockRegistry.getNameForObject(block));
        PropertyDefinition.Builder builder = new PropertyDefinition.Builder(blockName);
        if (block instanceof IBlockWithProperties definingBlock) {
            definingBlock.defineProperties(builder);
        }
        List<ExternalDefiner> definers = new ArrayList<>(
                EXTERNAL_DEFINITIONS.getOrDefault(block, Collections.emptyList()));
        for (Class<?> blockClass = block.getClass(); blockClass != null; blockClass = blockClass.getSuperclass()) {
            definers.addAll(CLASS_DEFINITIONS.getOrDefault(blockClass, Collections.emptyList()));
        }
        // packets need the same order of saved properties on the client and the server. `VanillaProperties` skips the
        // properties that clash with a mod's, so GTNHLib is last
        definers.sort(
                Comparator.comparing((ExternalDefiner external) -> external.modId().equals(GTNHLib.MODID))
                        .thenComparing(ExternalDefiner::modId));
        for (ExternalDefiner external : definers) {
            external.definer().accept(block, builder);
        }
        OldPropertyRedirect.addOldProperties(block, blockName, builder);
        return builder.build();
    }

    // callers hold LOCK
    private static void number(BlockState state) {
        IBlockStateStorage registered = storage;
        if (registered != null) {
            state.setStorageId(registered.addState(state));
        } else if (isPreInit()) {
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

    @Desugar
    private record ExternalDefiner(String modId, BiConsumer<Block, PropertyDefinition.Builder> definer) {}
}
