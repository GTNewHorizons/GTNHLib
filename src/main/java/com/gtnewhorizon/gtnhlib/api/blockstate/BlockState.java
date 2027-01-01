package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.List;
import java.util.StringJoiner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

import org.jetbrains.annotations.ApiStatus;

/**
 * A {@code BlockState} is one combination of a block, metadata, and a value for each {@link SavedProperty}. The
 * metadata encodes the value of each {@link MetaProperty}.
 *
 * <p>
 * Each combination has one {@code BlockState}, which {@link BlockStates} creates on the first request, so you can
 * compare them with {@code ==}. A {@code BlockState} is immutable. {@link #with} returns the {@code BlockState} with
 * the value of any one property changed.
 *
 * <p>
 * To change a value of a block in a world, call {@link BlockStates#setValue}:
 *
 * <pre>
 * BlockStates.setValue(world, x, y, z, FACING, ForgeDirection.NORTH, 3);
 * </pre>
 *
 * To change several values in one block update, chain {@link #with} calls and pass the result to
 * {@link BlockStates#setState}.
 *
 * <p>
 * A {@link ContextualProperty} isn't part of a {@code BlockState}, because the value isn't stored. The property has an
 * {@link IContextualReader}, which computes the value. {@link BlockStates#getValue} calls the reader on each call. For
 * example, the reader of a fence's {@code north} property checks the block to the north.
 */
public final class BlockState {

    @ApiStatus.Internal
    public static final int NO_STORAGE_ID = -1;

    private static final int REGISTERED = -1;

    private final Block block;
    private final int unregisteredBlockId;
    private final int metadata;
    private final PropertyDefinition definition;
    private final Object[] savedValues;
    private int storageId = NO_STORAGE_ID;

    private BlockState(Block block, int unregisteredBlockId, int metadata, PropertyDefinition definition,
            Object[] savedValues) {
        this.block = block;
        this.unregisteredBlockId = unregisteredBlockId;
        this.metadata = metadata;
        this.definition = definition;
        this.savedValues = savedValues;
    }

    static BlockState createRegisteredState(Block block, int metadata, PropertyDefinition definition,
            Object[] savedValues) {
        return new BlockState(block, REGISTERED, metadata, definition, savedValues);
    }

    static BlockState createUnregisteredState(int blockId, int metadata) {
        return new BlockState(
                Blocks.air,
                blockId,
                metadata,
                PropertyDefinition.EMPTY,
                PropertyDefinition.EMPTY.getSavedDefaults());
    }

    // matches:
    // `minecraft:wool@14`
    // `mymod:tank@8[running=true,level=5]`
    private static final Pattern TEXT = Pattern.compile("(.+?)@(\\d{1,5})(?:\\[(.*)])?");

    /**
     * Returns the {@code BlockState} whose {@link #toString} is {@code stateText}. A saved text becomes invalid when a
     * mod removes the block or changes the block's stored properties. The block must be registered.
     *
     * @throws IllegalArgumentException if {@code stateText} is invalid
     */
    public static BlockState fromString(String stateText) {
        Matcher matcher = TEXT.matcher(stateText);
        if (!matcher.matches()) {
            throw new IllegalArgumentException(
                    "Block state text '" + stateText
                            + "' (expected a text such as mymod:tank@8[running=true,level=5])");
        }

        String blockName = matcher.group(1);
        if (!Block.blockRegistry.containsKey(blockName)) {
            throw new IllegalArgumentException(
                    "Block state text '" + stateText + "' (expected a registered block, not '" + blockName + "')");
        }

        Block block = (Block) Block.blockRegistry.getObject(blockName);
        BlockState state = BlockStates.getState(block, Integer.parseInt(matcher.group(2)));
        List<SavedProperty<?>> savedProperties = state.definition.getSavedProperties();
        if (!savedProperties.isEmpty()) {
            String entries = matcher.group(3) != null ? matcher.group(3) : "";
            state = BlockStates.getState(block, state.metadata, StateText.parseValues(savedProperties, entries));
        }
        StateText.checkText(stateText, state);
        return state;
    }

    public Block getBlock() {
        return block;
    }

    public int getMetadata() {
        return metadata;
    }

    public PropertyDefinition getDefinition() {
        return definition;
    }

    public boolean hasProperty(BlockProperty<?> property) {
        return definition.hasProperty(property);
    }

    /**
     * Returns the value of {@code property}. Use {@link #hasProperty} to verify that the block has the property.
     *
     * @throws IllegalArgumentException if the block doesn't have {@code property}
     */
    public <T> T get(StateProperty<T> property) {
        checkProperty(property);
        return property.readState(this);
    }

    void checkProperty(BlockProperty<?> property) {
        if (!definition.hasProperty(property)) {
            throw new IllegalArgumentException(
                    "Block state " + this
                            + " doesn't have the property '"
                            + property.getName()
                            + "' (expected one of "
                            + definition.getStateProperties()
                            + " or "
                            + definition.getContextualProperties()
                            + ")");
        }
    }

    /**
     * Returns the text for the value of {@code property}, such as {@code east}.
     *
     * @throws IllegalArgumentException if the block doesn't have {@code property}
     */
    public <T> String getValueName(StateProperty<T> property) {
        return property.getValueName(get(property));
    }

    /**
     * Returns the {@code BlockState} of this block with {@code value} for {@code property}.
     *
     * @throws IllegalArgumentException for a property the block doesn't have, or a value the property doesn't list
     */
    public <T> BlockState with(StateProperty<T> property, T value) {
        checkProperty(property);
        if (property.indexOf(value) < 0) {
            throw property.rejectValue(value);
        }
        return property.writeState(this, value);
    }

    @SuppressWarnings("unchecked")
    <T> T getSavedValue(SavedProperty<T> property) {
        return (T) savedValues[definition.indexOfSaved(property)];
    }

    <T> BlockState withSavedValue(SavedProperty<T> property, T value) {
        Object[] changedValues = savedValues.clone();
        changedValues[definition.indexOfSaved(property)] = value;
        return BlockStates.getState(block, metadata, changedValues);
    }

    /**
     * Returns the {@code BlockState} of this block with {@code metadata} and the same properties.
     *
     * @throws IllegalArgumentException if {@code metadata} is outside 0 to {@link BlockStates#MAX_METADATA}
     */
    public BlockState withMetadata(int metadata) {
        if (metadata == this.metadata) {
            return this;
        }
        return isRegistered() ? BlockStates.getState(block, metadata, savedValues)
                : BlockStates.getState(unregisteredBlockId, metadata);
    }

    // methods for an `IBlockStateStorage`, not for BlockState users

    /** Returns the block ID in FML's ID map of the loaded world. */
    @ApiStatus.Internal
    public int getBlockId() {
        return isRegistered() ? Block.getIdFromBlock(block) : unregisteredBlockId;
    }

    /**
     * Returns false for a block ID without a block, such as the ID of a removed mod's block. {@link #getBlock} then
     * returns {@link Blocks#air}, and {@link #getBlockId} returns the original ID.
     */
    @ApiStatus.Internal
    public boolean isRegistered() {
        return unregisteredBlockId == REGISTERED;
    }

    /**
     * Returns the index of the saved values, from 0 to {@link PropertyDefinition#countSavedCombinations} minus 1. The
     * index depends on the definition, so don't save the index in a world.
     */
    @ApiStatus.Internal
    public int getSavedIndex() {
        return definition.encodeSavedValues(savedValues);
    }

    /**
     * Returns the {@code BlockState} of this block and metadata with the saved values of {@code savedIndex}.
     *
     * @throws IllegalArgumentException if {@code savedIndex} is outside the range of {@link #getSavedIndex}
     */
    @ApiStatus.Internal
    public BlockState withSavedIndex(int savedIndex) {
        Object[] indexedValues = definition.decodeSavedValues(savedIndex);
        return isRegistered() ? BlockStates.getState(block, metadata, indexedValues) : this;
    }

    Object[] getSavedValues() {
        return savedValues;
    }

    /**
     * Returns the ID that the {@link IBlockStateStorage} gave this {@code BlockState}, or {@link #NO_STORAGE_ID} before
     * a storage is registered. The ID can change when the game restarts.
     */
    @ApiStatus.Internal
    public int getStorageId() {
        return storageId;
    }

    void setStorageId(int storageId) {
        this.storageId = storageId;
    }

    /**
     * Returns the block name, the metadata, and the stored properties in {@code [...]}:
     *
     * <pre>
     *     minecraft:wool@14
     *     mymod:gate@6[facing=north,open=true]
     *     mymod:tank@8[running=true,level=5]
     *     unregistered:4021@0
     * </pre>
     *
     * Each {@link MetaProperty} comes before each {@link SavedProperty}. {@code running} is a {@code MetaProperty}, and
     * {@code level} is a {@code SavedProperty}. {@link ContextualState#toString} has the {@link ContextualProperty}
     * values too.
     */
    @Override
    public String toString() {
        String name = isRegistered() ? Block.blockRegistry.getNameForObject(block)
                : "unregistered:" + unregisteredBlockId;
        List<StateProperty<?>> properties = definition.getStateProperties();
        if (properties.isEmpty()) {
            return name + "@" + metadata;
        }
        StringJoiner values = new StringJoiner(",", "[", "]");
        for (StateProperty<?> property : properties) {
            values.add(property.getName() + "=" + getValueName(property));
        }
        return name + "@" + metadata + values;
    }
}
