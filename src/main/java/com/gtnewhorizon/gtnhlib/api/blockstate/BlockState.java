package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.List;
import java.util.StringJoiner;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

/**
 * {@code BlockState} combines a block, one metadata value, and the values of the block's saved properties.
 * {@link BlockStates} returns the same object for each request of a combination, so states compare with {@code ==}.
 *
 * <p>
 * A block ID without a registered block gets a state too. The state reads as {@link Blocks#air}, and keeps the block ID
 * for saves.
 */
public final class BlockState {

    public static final int NO_STORAGE_ID = -1;

    private static final int REGISTERED = -1;

    private final Block block;
    // the block ID of a state without a registered block, or REGISTERED
    private final int unregisteredBlockId;
    private final int metadata;
    private final PropertyDefinition definition;
    // index i has the value of the definition's `SavedProperty` i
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

    public Block getBlock() {
        return block;
    }

    /** Returns the block ID in FML's ID map of the loaded world. */
    public int getBlockId() {
        return isRegistered() ? Block.getIdFromBlock(block) : unregisteredBlockId;
    }

    public boolean isRegistered() {
        return unregisteredBlockId == REGISTERED;
    }

    public int getMetadata() {
        return metadata;
    }

    public PropertyDefinition getDefinition() {
        return definition;
    }

    public boolean hasProperty(StateProperty<?> property) {
        return definition.hasProperty(property);
    }

    /** @throws IllegalArgumentException if the block doesn't have {@code property} */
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

    /** @throws IllegalArgumentException if the block doesn't have {@code property} */
    public <T> String getValueName(StateProperty<T> property) {
        return property.getValueName(get(property));
    }

    /**
     * Returns the state of this block with {@code value} for {@code property}.
     *
     * @throws IllegalArgumentException if the block doesn't have {@code property}, or the property doesn't have
     *                                  {@code value}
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
     * Returns the state of this block with {@code metadata} and the same saved values.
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

    /**
     * Returns the index of the saved values, from 0 to {@link PropertyDefinition#countSavedCombinations} minus 1. The
     * index depends on the definition, so don't save the index in a world.
     */
    public int getSavedIndex() {
        return definition.encodeSavedValues(savedValues);
    }

    /**
     * Returns the state of this block and metadata with the saved values of {@code savedIndex}.
     *
     * @throws IllegalArgumentException if {@code savedIndex} is outside the range of {@link #getSavedIndex}
     */
    public BlockState withSavedIndex(int savedIndex) {
        Object[] indexedValues = definition.decodeSavedValues(savedIndex);
        return isRegistered() ? BlockStates.getState(block, metadata, indexedValues) : this;
    }

    Object[] getSavedValues() {
        return savedValues;
    }

    /**
     * Returns the ID that the {@link IBlockStateStorage} gave this state, or {@link #NO_STORAGE_ID} before a storage is
     * registered. The ID of a state can change when the game restarts.
     */
    public int getStorageId() {
        return storageId;
    }

    void setStorageId(int storageId) {
        this.storageId = storageId;
    }

    /**
     * Returns the block name, the metadata, and the properties:
     *
     * <pre>
     *     minecraft:wool@14
     *     mymod:tank@8[running=true,level=5]
     *     unregistered:4021@0
     * </pre>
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
