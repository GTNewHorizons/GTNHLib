package com.gtnewhorizon.gtnhlib.api.blockstate;

import net.minecraft.item.ItemStack;

/**
 * An {@code IItemStateReader} changes the property values of a block's item. A block adds one in
 * {@link IBlockWithProperties#defineProperties}:
 *
 * <pre>
 * properties.add(FACING, COLOR);
 * properties.addItemReader((stack, state) -&gt; state.with(FACING, NORTH).with(COLOR, readColor(stack)));
 * </pre>
 *
 * The item faces north, and the color comes from the NBT of the stack. A block needs an {@code IItemStateReader} only
 * when the values that {@link BlockStates#getContextualState(ItemStack)} starts from are wrong for the item.
 */
@FunctionalInterface
public interface IItemStateReader {

    /**
     * Returns {@code state} with the values of the item. A renderer can call this each frame and on another thread, so
     * an implementation must be fast and thread safe.
     *
     * @param state the state from the item's damage, with the default saved and contextual values
     */
    ContextualState read(ItemStack stack, ContextualState state);
}
