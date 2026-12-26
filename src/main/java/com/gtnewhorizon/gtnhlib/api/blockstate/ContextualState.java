package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.StringJoiner;

/**
 * A {@code ContextualState} is a {@link BlockState} and a value for each {@link ContextualProperty} of the block.
 * {@link BlockStates#getContextualState(net.minecraft.world.IBlockAccess, int, int, int)} reads the values at a
 * position once:
 *
 * <pre>
 * 
 * ContextualState fence = BlockStates.getContextualState(world, x, y, z);
 * boolean north = fence.get(NORTH);
 * boolean east = fence.get(EAST);
 * </pre>
 *
 * Use it to read several contextual values of one block, such as in a renderer. The values don't change when the world
 * changes. {@link BlockStates#getContextualState(net.minecraft.item.ItemStack)} returns the {@code ContextualState} of
 * an item. Unlike a {@link BlockState}, compare two with {@link #equals}.
 */
public final class ContextualState {

    private final BlockState state;
    // index i has the value of the definition's `ContextualProperty` i
    private final Object[] contextualValues;

    // states share the array, so callers don't write into it
    ContextualState(BlockState state, Object[] contextualValues) {
        this.state = state;
        this.contextualValues = contextualValues;
    }

    public BlockState getState() {
        return state;
    }

    /**
     * Returns the value of {@code property}. Use {@link BlockState#hasProperty} to verify that the block has the
     * property.
     *
     * @throws IllegalArgumentException if the block doesn't have {@code property}
     */
    @SuppressWarnings("unchecked")
    public <T> T get(BlockProperty<T> property) {
        if (property instanceof StateProperty) {
            return state.get((StateProperty<T>) property);
        }
        state.checkProperty(property);
        return (T) contextualValues[state.getDefinition().indexOfContextual(property)];
    }

    /**
     * Returns this {@code ContextualState} with {@code value} for {@code property}.
     *
     * @throws IllegalArgumentException for a property the block doesn't have, or a value the property doesn't have
     */
    public <T> ContextualState with(BlockProperty<T> property, T value) {
        if (property instanceof StateProperty) {
            return new ContextualState(state.with((StateProperty<T>) property, value), contextualValues);
        }
        state.checkProperty(property);
        if (!property.hasValue(value)) {
            throw property.rejectValue(value);
        }
        Object[] changedValues = contextualValues.clone();
        changedValues[state.getDefinition().indexOfContextual(property)] = value;
        return new ContextualState(state, changedValues);
    }

    /**
     * Returns the text for the value of {@code property}, such as {@code east}.
     *
     * @throws IllegalArgumentException if the block doesn't have {@code property}
     */
    public <T> String getValueName(BlockProperty<T> property) {
        return property.getValueName(get(property));
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ContextualState contextual && state == contextual.state
                && Arrays.equals(contextualValues, contextual.contextualValues);
    }

    @Override
    public int hashCode() {
        return Objects.hash(state, Arrays.hashCode(contextualValues));
    }

    /**
     * Returns the {@code BlockState} and the contextual values:
     *
     * <pre>
     *     mymod:fence@0+[north=true,east=false]
     * </pre>
     */
    @Override
    public String toString() {
        List<ContextualProperty<?>> properties = state.getDefinition().getContextualProperties();
        if (properties.isEmpty()) {
            return state.toString();
        }
        StringJoiner values = new StringJoiner(",", "+[", "]");
        for (ContextualProperty<?> property : properties) {
            values.add(property.getName() + "=" + getValueName(property));
        }
        return state.toString() + values;
    }
}
