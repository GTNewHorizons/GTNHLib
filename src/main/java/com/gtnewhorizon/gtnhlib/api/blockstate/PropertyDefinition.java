package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.item.ItemStack;
import net.minecraft.world.IBlockAccess;

import com.google.common.collect.ImmutableList;

/**
 * A {@code PropertyDefinition} is the list of the properties of one block. {@link BlockStates#getDefinition} and
 * {@link BlockState#getDefinition} return the {@code PropertyDefinition} of a block. A block without properties has an
 * empty one.
 */
public final class PropertyDefinition {

    public static final int MAX_SAVED_COMBINATIONS = 1 << 16;

    static final PropertyDefinition EMPTY = new PropertyDefinition(
            ImmutableList.of(),
            ImmutableList.of(),
            1,
            ImmutableList.of(),
            ImmutableList.of(),
            ImmutableList.of());

    private final List<StateProperty<?>> stateProperties;
    private final List<SavedProperty<?>> savedProperties;
    private final Object[] savedDefaults;
    private final int savedCombinations;
    private final List<ContextualProperty<?>> contextualProperties;
    private final List<IItemStateReader> itemReaders;
    private final List<IContextualPlacer> placers;

    private PropertyDefinition(List<MetaProperty<?>> metaProperties, List<SavedProperty<?>> savedProperties,
            int savedCombinations, List<ContextualProperty<?>> contextualProperties, List<IItemStateReader> itemReaders,
            List<IContextualPlacer> placers) {
        this.stateProperties = ImmutableList.<StateProperty<?>>builder().addAll(metaProperties).addAll(savedProperties)
                .build();
        this.savedProperties = ImmutableList.copyOf(savedProperties);
        this.savedDefaults = new Object[savedProperties.size()];
        for (int i = 0; i < savedDefaults.length; i++) {
            savedDefaults[i] = savedProperties.get(i).getDefaultValue();
        }
        this.savedCombinations = savedCombinations;
        this.contextualProperties = ImmutableList.copyOf(contextualProperties);
        this.itemReaders = ImmutableList.copyOf(itemReaders);
        this.placers = ImmutableList.copyOf(placers);
    }

    /** Returns the {@link MetaProperty} list in definition order, then the {@link SavedProperty} list. */
    public List<StateProperty<?>> getStateProperties() {
        return stateProperties;
    }

    /** Returns the properties in definition order. */
    public List<SavedProperty<?>> getSavedProperties() {
        return savedProperties;
    }

    /** Returns the properties in definition order. */
    public List<ContextualProperty<?>> getContextualProperties() {
        return contextualProperties;
    }

    public boolean hasProperty(BlockProperty<?> property) {
        return stateProperties.contains(property) || contextualProperties.contains(property);
    }

    public boolean hasSavedProperties() {
        return !savedProperties.isEmpty();
    }

    /**
     * Returns whether the block has an {@link IContextualPlacer}, which a block needs when its shape depends on the
     * neighbors or the tile entity.
     */
    public boolean hasPlacers() {
        return !placers.isEmpty();
    }

    /**
     * Returns how many combinations of {@link SavedProperty} values the block has. Two booleans and a number from 0 to
     * 15 make 64. A block without a {@code SavedProperty} has 1.
     */
    public int countSavedCombinations() {
        return savedCombinations;
    }

    int indexOfSaved(SavedProperty<?> property) {
        return savedProperties.indexOf(property);
    }

    int indexOfContextual(BlockProperty<?> property) {
        return contextualProperties.indexOf(property);
    }

    Object[] readContextualValues(IBlockAccess access, int x, int y, int z, BlockState state) {
        Object[] values = new Object[contextualProperties.size()];
        for (int i = 0; i < values.length; i++) {
            values[i] = contextualProperties.get(i).read(access, x, y, z, state);
        }
        return values;
    }

    Object[] readContextualValues(BlockState state) {
        Object[] values = new Object[contextualProperties.size()];
        for (int i = 0; i < values.length; i++) {
            values[i] = contextualProperties.get(i).readWithoutPosition(state);
        }
        return values;
    }

    /**
     * Returns a copy of {@code contextualValues} with the {@link IContextualReader#ofState} values of {@code state}.
     */
    Object[] updateContextualValues(Object[] contextualValues, BlockState state) {
        Object[] values = contextualValues.clone();
        for (int i = 0; i < values.length; i++) {
            ContextualProperty<?> property = contextualProperties.get(i);
            if (property.isReadFromState()) {
                values[i] = property.readWithoutPosition(state);
            }
        }
        return values;
    }

    ContextualState readItemState(ItemStack stack, ContextualState defaultState) {
        ContextualState state = defaultState;
        for (IItemStateReader reader : itemReaders) {
            state = reader.read(stack, state);
        }
        return state;
    }

    void placeContextualValues(BlockStateFakeWorld world, int x, int y, int z, ContextualState state) {
        for (IContextualPlacer placer : placers) {
            placer.place(world, x, y, z, state);
        }
    }

    // states share the array, so callers don't write into it
    Object[] getSavedDefaults() {
        return savedDefaults;
    }

    int encodeSavedValues(Object[] savedValues) {
        int index = 0;
        int radix = 1;
        for (int i = 0; i < savedValues.length; i++) {
            BlockProperty<?> property = savedProperties.get(i);
            index += property.indexOf(savedValues[i]) * radix;
            radix *= property.getValues().size();
        }
        return index;
    }

    Object[] decodeSavedValues(int index) {
        if (index < 0 || index >= savedCombinations) {
            throw new IllegalArgumentException(
                    "Saved values index " + index + " (expected 0 to " + (savedCombinations - 1) + ")");
        }
        Object[] savedValues = new Object[savedProperties.size()];
        int remaining = index;
        for (int i = 0; i < savedValues.length; i++) {
            List<?> values = savedProperties.get(i).getValues();
            savedValues[i] = values.get(remaining % values.size());
            remaining /= values.size();
        }
        return savedValues;
    }

    /**
     * A block adds properties to a {@code Builder} in {@link IBlockWithProperties#defineProperties}. Each block gets
     * one {@code Builder}. {@link #add} throws an {@link IllegalArgumentException} for:
     * <ul>
     * <li>two properties with the same name</li>
     * <li>two {@link MetaProperty} objects that use the same metadata bit</li>
     * <li>more than {@link #MAX_SAVED_COMBINATIONS} combinations of {@link SavedProperty} values</li>
     * </ul>
     */
    public static final class Builder {

        private final String blockName;
        private final List<MetaProperty<?>> metaProperties = new ArrayList<>();
        private final List<SavedProperty<?>> savedProperties = new ArrayList<>();
        private final List<ContextualProperty<?>> contextualProperties = new ArrayList<>();
        private final List<IItemStateReader> itemReaders = new ArrayList<>();
        private final List<IContextualPlacer> placers = new ArrayList<>();
        private final Set<String> names = new HashSet<>();
        private int usedBits;
        private int savedCombinations = 1;

        Builder(String blockName) {
            this.blockName = blockName;
        }

        /** @throws IllegalArgumentException for a property that {@link Builder} rejects */
        public void add(BlockProperty<?>... properties) {
            for (BlockProperty<?> property : properties) {
                if (!names.add(property.getName())) {
                    throw reject(property, "is a second property with this name");
                }
                if (property instanceof MetaProperty<?>meta) {
                    addMeta(meta);
                } else if (property instanceof SavedProperty<?>saved) {
                    addSaved(saved);
                } else {
                    contextualProperties.add((ContextualProperty<?>) property);
                }
            }
        }

        /**
         * Adds a reader for {@link BlockStates#getContextualState(ItemStack)}. When a block has several readers, each
         * reader gets the result of the reader before it. They run in the order of
         * {@link BlockStates#defineProperties}.
         */
        public void addItemReader(IItemStateReader reader) {
            itemReaders.add(reader);
        }

        /**
         * Adds a placer for {@link BlockStateFakeWorld#placeState}. When a block has several placers, they run in the
         * order of {@link BlockStates#defineProperties}.
         */
        public void addPlacer(IContextualPlacer placer) {
            placers.add(placer);
        }

        boolean hasProperty(String name) {
            return names.contains(name);
        }

        private void addMeta(MetaProperty<?> property) {
            int mask = property.getMask();
            if ((mask & usedBits) != 0) {
                throw reject(property, "mask " + Integer.toBinaryString(mask) + " overlaps another MetaProperty");
            }
            usedBits |= mask;
            metaProperties.add(property);
        }

        /** Returns whether {@link #add} rejects {@code property} for its name or its metadata bits. */
        boolean isConflicting(BlockProperty<?> property) {
            return names.contains(property.getName())
                    || (property instanceof MetaProperty<?>meta && (meta.getMask() & usedBits) != 0);
        }

        private void addSaved(SavedProperty<?> property) {
            long combinations = (long) savedCombinations * property.getValues().size();
            if (combinations > MAX_SAVED_COMBINATIONS) {
                throw reject(
                        property,
                        "makes " + combinations
                                + " combinations of saved values (expected at most "
                                + MAX_SAVED_COMBINATIONS
                                + ")");
            }
            savedCombinations = (int) combinations;
            savedProperties.add(property);
        }

        private IllegalArgumentException reject(BlockProperty<?> property, String reason) {
            return new IllegalArgumentException(
                    "Block " + blockName + " property '" + property.getName() + "' " + reason);
        }

        PropertyDefinition build() {
            return names.isEmpty() ? EMPTY
                    : new PropertyDefinition(
                            metaProperties,
                            savedProperties,
                            savedCombinations,
                            contextualProperties,
                            itemReaders,
                            placers);
        }
    }
}
