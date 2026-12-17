package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.world.IBlockAccess;

import com.google.common.collect.ImmutableList;

/** Lists the properties of one block. */
public final class PropertyDefinition {

    static final PropertyDefinition EMPTY = new PropertyDefinition(
            ImmutableList.of(),
            ImmutableList.of(),
            1,
            ImmutableList.of());

    private final List<StateProperty<?>> stateProperties;
    private final List<SavedProperty<?>> savedProperties;
    private final Object[] savedDefaults;
    private final int savedCombinations;
    private final List<ContextualProperty<?>> contextualProperties;

    private PropertyDefinition(List<MetaProperty<?>> metaProperties, List<SavedProperty<?>> savedProperties,
            int savedCombinations, List<ContextualProperty<?>> contextualProperties) {
        this.stateProperties = ImmutableList.<StateProperty<?>>builder().addAll(metaProperties).addAll(savedProperties)
                .build();
        this.savedProperties = ImmutableList.copyOf(savedProperties);
        this.savedDefaults = new Object[savedProperties.size()];
        for (int i = 0; i < savedDefaults.length; i++) {
            savedDefaults[i] = savedProperties.get(i).getDefaultValue();
        }
        this.savedCombinations = savedCombinations;
        this.contextualProperties = ImmutableList.copyOf(contextualProperties);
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

    /** Collects the properties of one block. */
    public static final class Builder {

        private final String blockName;
        private final List<MetaProperty<?>> metaProperties = new ArrayList<>();
        private final List<SavedProperty<?>> savedProperties = new ArrayList<>();
        private final List<ContextualProperty<?>> contextualProperties = new ArrayList<>();
        private final Set<String> names = new HashSet<>();
        private int usedBits;
        private int savedCombinations = 1;

        Builder(String blockName) {
            this.blockName = blockName;
        }

        /**
         * @throws IllegalArgumentException if two properties of the block have the same name, two {@link MetaProperty}
         *                                  objects use the same bit, or the {@link SavedProperty} values have more than
         *                                  {@link Integer#MAX_VALUE} combinations
         */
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

        private void addMeta(MetaProperty<?> property) {
            int mask = property.getMask();
            if ((mask & usedBits) != 0) {
                throw reject(property, "mask " + Integer.toBinaryString(mask) + " overlaps another MetaProperty");
            }
            usedBits |= mask;
            metaProperties.add(property);
        }

        private void addSaved(SavedProperty<?> property) {
            long combinations = (long) savedCombinations * property.getValues().size();
            if (combinations > Integer.MAX_VALUE) {
                throw reject(
                        property,
                        "makes " + combinations
                                + " combinations of saved values (expected at most "
                                + Integer.MAX_VALUE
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
                    : new PropertyDefinition(metaProperties, savedProperties, savedCombinations, contextualProperties);
        }
    }
}
