package com.gtnewhorizon.gtnhlib.client.model.state;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.gtnewhorizon.gtnhlib.api.blockstate.BlockProperty;
import com.gtnewhorizon.gtnhlib.api.blockstate.ContextualState;
import com.gtnewhorizon.gtnhlib.api.blockstate.PropertyDefinition;

/// Looks up property values by the names in a blockstate JSON.
final class PropertyValues {

    private PropertyValues() {}

    /// Returns the value name of the property named `propertyName`, or null for a block without the property. `meta` is
    /// the metadata of a block that doesn't define a `meta` property.
    @Nullable
    static String findValueName(ContextualState state, String propertyName) {
        final String METADATA_NAME = "meta";
        final PropertyDefinition definition = state.getState().getDefinition();
        BlockProperty<?> property = findProperty(definition.getStateProperties(), propertyName);
        if (property == null) property = findProperty(definition.getContextualProperties(), propertyName);
        if (property != null) return state.getValueName(property);
        return METADATA_NAME.equals(propertyName) ? Integer.toString(state.getState().getMetadata()) : null;
    }

    @Nullable
    private static BlockProperty<?> findProperty(List<? extends BlockProperty<?>> properties, String name) {
        for (BlockProperty<?> property : properties) {
            if (property.getName().equals(name)) return property;
        }
        return null;
    }
}
