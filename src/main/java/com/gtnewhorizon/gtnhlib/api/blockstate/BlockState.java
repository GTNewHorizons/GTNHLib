package com.gtnewhorizon.gtnhlib.api.blockstate;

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
    // the block ID of a state whose block ID doesn't have a registered block, or REGISTERED
    private final int unregisteredBlockId;
    private final int metadata;
    private int storageId = NO_STORAGE_ID;

    BlockState(Block block, int unregisteredBlockId, int metadata) {
        this.block = block;
        this.unregisteredBlockId = unregisteredBlockId;
        this.metadata = metadata;
    }

    static BlockState createRegisteredState(Block block, int metadata) {
        return new BlockState(block, REGISTERED, metadata);
    }

    static BlockState createUnregisteredState(int blockId, int metadata) {
        return new BlockState(Blocks.air, blockId, metadata);
    }

    public Block getBlock() {
        return block;
    }

    /** Returns the block ID in FML's ID map of the loaded world. */
    public int getBlockId() {
        return unregisteredBlockId == REGISTERED ? Block.getIdFromBlock(block) : unregisteredBlockId;
    }

    public boolean isRegistered() {
        return unregisteredBlockId == REGISTERED;
    }

    public int getMetadata() {
        return metadata;
    }

    /**
     * Returns the ID that the {@link IBlockStateStorage} gave this state, or {@link #NO_STORAGE_ID} before a storage is
     * registered.
     */
    public int getStorageId() {
        return storageId;
    }

    void setStorageId(int storageId) {
        this.storageId = storageId;
    }

    @Override
    public String toString() {
        return (isRegistered() ? Block.blockRegistry.getNameForObject(block) : "unregistered:" + unregisteredBlockId)
                + "@"
                + metadata;
    }
}
