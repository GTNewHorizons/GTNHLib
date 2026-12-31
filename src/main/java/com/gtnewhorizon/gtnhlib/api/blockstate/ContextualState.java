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

    private static final String CONTEXTUAL_START = "+[";

    private final BlockState state;
    // index i has the value of the definition's `ContextualProperty` i
    private final Object[] contextualValues;

    // the state keeps the array, so callers don't write into it
    ContextualState(BlockState state, Object[] contextualValues) {
        this.state = state;
        this.contextualValues = contextualValues;
    }

    /**
     * Returns the {@code ContextualState} whose {@link #toString} is {@code stateText}. A saved text becomes invalid
     * when a mod removes the block or changes the block's properties.
     *
     * @throws IllegalArgumentException if {@code stateText} is invalid, or the block has an unlisted property without a
     *                                  {@code valueParser}
     */
    public static ContextualState fromString(String stateText) {
        int valuesStart = stateText.indexOf(CONTEXTUAL_START);
        boolean hasValues = valuesStart >= 0 && stateText.endsWith("]");
        BlockState state = BlockState.fromString(hasValues ? stateText.substring(0, valuesStart) : stateText);
        String entries = hasValues
                ? stateText.substring(valuesStart + CONTEXTUAL_START.length(), stateText.length() - 1)
                : "";

        ContextualState parsed = new ContextualState(
                state,
                StateText.parseValues(state.getDefinition().getContextualProperties(), entries));
        StateText.checkText(stateText, parsed);
        return parsed;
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
     * Returns this {@code ContextualState} with {@code value} for {@code property}. When {@code property} is stored,
     * each {@link IContextualReader#ofState} reader computes its value again. To set such a value, set it last.
     *
     * @throws IllegalArgumentException for a property the block doesn't have, or a value the property doesn't have
     * @throws IllegalStateException    for a value that {@link IContextualReader#read} rejects
     */
    public <T> ContextualState with(BlockProperty<T> property, T value) {
        if (property instanceof StateProperty) {
            BlockState changedState = state.with((StateProperty<T>) property, value);
            return new ContextualState(
                    changedState,
                    state.getDefinition().updateContextualValues(contextualValues, changedState));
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
     * Returns the text of the {@link BlockState}, and then the contextual properties in {@code +[...]}. The stored
     * properties are in {@code [...]}:
     *
     * <pre>
     *     mymod:gate@6[facing=north,open=true]                           stored only
     *     mymod:fence@0+[north=true,east=false]                          contextual only
     *     mymod:stairs@2[half=bottom,facing=south]+[shape=inner_left]    both
     *     mymod:sign@0+[text=one\, two]                                  a comma in a value
     * </pre>
     *
     * A comma or a backslash in a value has a backslash before it.
     */
    @Override
    public String toString() {
        List<ContextualProperty<?>> properties = state.getDefinition().getContextualProperties();
        if (properties.isEmpty()) {
            return state.toString();
        }
        StringJoiner values = new StringJoiner(",", CONTEXTUAL_START, "]");
        for (ContextualProperty<?> property : properties) {
            values.add(formatEntry(property));
        }
        return state.toString() + values;
    }

    private <T> String formatEntry(BlockProperty<T> property) {
        return StateText.formatEntry(property, get(property));
    }
}
