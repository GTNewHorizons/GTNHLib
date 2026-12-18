package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.StringJoiner;

import net.minecraft.world.IBlockAccess;

/**
 * A {@code ContextualState} is the {@link BlockState} at a position and the value of each {@link ContextualProperty} of
 * the block, read once:
 *
 * <pre>
 * 
 * ContextualState fence = BlockStates.getContextualState(world, x, y, z);
 * boolean north = fence.get(NORTH);
 * boolean east = fence.get(EAST);
 * </pre>
 *
 * Use it to read several contextual values of one block, such as in a renderer. The values don't change when the world
 * changes. Unlike a {@link BlockState}, compare two with {@link #equals}.
 */
public final class ContextualState {

    private final BlockState state;
    // index i has the value of the definition's `ContextualProperty` i
    private final Object[] contextualValues;

    private ContextualState(BlockState state, Object[] contextualValues) {
        this.state = state;
        this.contextualValues = contextualValues;
    }

    static ContextualState read(IBlockAccess access, int x, int y, int z, BlockState state) {
        return new ContextualState(state, state.getDefinition().readContextualValues(access, x, y, z, state));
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
