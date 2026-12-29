package com.gtnewhorizon.gtnhlib.api.blockstate;

import static com.gtnewhorizon.gtnhlib.client.model.unbaked.MissingModel.MISSING_MODEL;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;
import com.gtnewhorizon.gtnhlib.client.model.state.StateDeserializer;

/** Checks which block states match a variant of a blockstate JSON. */
class ModelVariantTest {

    private static final MetaProperty<Boolean> RUNNING = MetaProperty.ofBoolean("running", MetaProperty.bit(0));
    private static final SavedProperty<Integer> LEVEL = SavedProperty.ofInteger("level", 3, 12, 7);
    private static final ContextualProperty<Shape> SHAPE = ContextualProperty
            .ofEnum("shape", Shape.INNER_LEFT, (access, x, y, z, state) -> Shape.STRAIGHT);

    @Test
    void variantMatchesWhenEachNamedPropertyHasTheValue() {
        ContextualState state = createState(0b1001, RUNNING, LEVEL, SHAPE);
        assertMatch(true, "running=true,level=7,shape=inner_left,meta=9", state);
        assertMatch(true, "", state);
        assertMatch(false, "running=false,level=7", state);
        assertMatch(false, "running=true,level=8", state);
        assertMatch(false, "running=true,shape=straight", state);
        assertMatch(false, "running=true,meta=1", state);
        assertMatch(false, "running=true,facing=north", state);
    }

    @Test
    void metaPropertyOfTheBlockReplacesTheMetadata() {
        ContextualState state = createState(0b1001, MetaProperty.ofInteger("meta", 0, 3, 0b11));
        assertMatch(true, "meta=1", state);
        assertMatch(false, "meta=9", state);
    }

    private static void assertMatch(boolean expected, String variant, ContextualState state) {
        String json = "{\"variants\": {\"" + variant + "\": {\"model\": \"test:block\"}}}";
        boolean isMatch = new StateDeserializer().deserialize(new JsonParser().parse(json), null, null)
                .selectModel(state) != MISSING_MODEL;
        assertEquals(expected, isMatch, variant);
    }

    private static ContextualState createState(int metadata, BlockProperty<?>... properties) {
        PropertyDefinition.Builder builder = new PropertyDefinition.Builder("test:block");
        builder.add(properties);
        PropertyDefinition definition = builder.build();
        BlockState state = BlockState.createRegisteredState(null, metadata, definition, definition.getSavedDefaults());
        return new ContextualState(state, definition.readContextualValues(state));
    }

    private enum Shape {
        STRAIGHT,
        INNER_LEFT
    }
}
