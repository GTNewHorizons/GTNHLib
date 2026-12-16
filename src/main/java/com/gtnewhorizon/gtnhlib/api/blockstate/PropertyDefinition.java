package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.google.common.collect.ImmutableList;

/** Lists the properties of one block. */
public final class PropertyDefinition {

    static final PropertyDefinition EMPTY = new PropertyDefinition(ImmutableList.of());

    private final List<StateProperty<?>> stateProperties;

    private PropertyDefinition(List<StateProperty<?>> stateProperties) {
        this.stateProperties = ImmutableList.copyOf(stateProperties);
    }

    /** Returns the properties in definition order. */
    public List<StateProperty<?>> getStateProperties() {
        return stateProperties;
    }

    public boolean hasProperty(StateProperty<?> property) {
        return stateProperties.contains(property);
    }

    /** Collects the properties of one block. */
    public static final class Builder {

        private final String blockName;
        private final List<StateProperty<?>> stateProperties = new ArrayList<>();
        private final Set<String> names = new HashSet<>();
        private int usedBits;

        Builder(String blockName) {
            this.blockName = blockName;
        }

        /**
         * @throws IllegalArgumentException if two properties of the block have the same name or use the same bit
         */
        public void add(MetaProperty<?>... properties) {
            for (MetaProperty<?> property : properties) {
                if (!names.add(property.getName())) {
                    throw reject(property, "is a second property with this name");
                }
                int mask = property.getMask();
                if ((mask & usedBits) != 0) {
                    throw reject(property, "mask " + Integer.toBinaryString(mask) + " overlaps another MetaProperty");
                }
                usedBits |= mask;
                stateProperties.add(property);
            }
        }

        private IllegalArgumentException reject(BlockProperty<?> property, String reason) {
            return new IllegalArgumentException(
                    "Block " + blockName + " property '" + property.getName() + "' " + reason);
        }

        PropertyDefinition build() {
            return names.isEmpty() ? EMPTY : new PropertyDefinition(stateProperties);
        }
    }
}
