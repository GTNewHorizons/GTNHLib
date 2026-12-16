package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.List;
import java.util.StringJoiner;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

/**
 * {@code BlockState} pairs a block with one metadata value. {@link BlockStates} returns the same object for each
 * request of a pair, so states compare with {@code ==}.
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
    private int storageId = NO_STORAGE_ID;

    private BlockState(Block block, int unregisteredBlockId, int metadata, PropertyDefinition definition) {
        this.block = block;
        this.unregisteredBlockId = unregisteredBlockId;
        this.metadata = metadata;
        this.definition = definition;
    }

    static BlockState createRegisteredState(Block block, int metadata, PropertyDefinition definition) {
        return new BlockState(block, REGISTERED, metadata, definition);
    }

    static BlockState createUnregisteredState(int blockId, int metadata) {
        return new BlockState(Blocks.air, blockId, metadata, PropertyDefinition.EMPTY);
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

    private void checkProperty(StateProperty<?> property) {
        if (!definition.hasProperty(property)) {
            throw new IllegalArgumentException(
                    "Block state " + this
                            + " doesn't have the property '"
                            + property.getName()
                            + "' (expected one of "
                            + definition.getStateProperties()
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

    /** @throws IllegalArgumentException if {@code metadata} is outside 0 to {@link BlockStates#MAX_METADATA} */
    public BlockState withMetadata(int metadata) {
        if (metadata == this.metadata) {
            return this;
        }
        return isRegistered() ? BlockStates.getState(block, metadata)
                : BlockStates.getState(unregisteredBlockId, metadata);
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
     *     mymod:tank@8[running=true]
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
