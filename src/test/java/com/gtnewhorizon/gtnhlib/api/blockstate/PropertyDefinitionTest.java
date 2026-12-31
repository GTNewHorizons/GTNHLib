package com.gtnewhorizon.gtnhlib.api.blockstate;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import net.minecraft.block.BlockStoneSlab;

import org.junit.jupiter.api.Test;

import com.gtnewhorizon.gtnhlib.api.blockstate.VanillaProperties.SlabType;

/**
 * Checks how properties convert values to metadata bits, saved indexes, names, and text, and which values they reject.
 */
class PropertyDefinitionTest {

    @Test
    void metaWriteThenReadReturnsTheValueAndKeepsOtherBits() {
        MetaProperty<Boolean> running = MetaProperty.ofBoolean("running", MetaProperty.bit(0));
        MetaProperty<Integer> level = MetaProperty.ofInteger("level", 3, 12, MetaProperty.bits(1, 4));
        MetaProperty<Facing> facing = MetaProperty
                .ofEnum("facing", MetaProperty.bits(13, 15), null, Facing.WEST, null, Facing.NORTH, Facing.SOUTH);
        Random random = new Random(1);
        int[] boundaries = { 0, BlockStates.MAX_METADATA };
        for (int trial = 0; trial < 1000; trial++) {
            int metadata = trial < boundaries.length ? boundaries[trial] : random.nextInt(BlockStates.MAX_METADATA + 1);
            assertRoundTrip(running, metadata);
            assertRoundTrip(level, metadata);
            assertRoundTrip(facing, metadata);
        }
    }

    @Test
    void metaBitsWithoutAValueReadAsTheFirstValue() {
        final int FIRST = 3;
        final int LAST = 5;
        MetaProperty<Integer> level = MetaProperty.ofInteger("level", FIRST, LAST, 0b11);
        assertEquals(LAST, level.read(0b10));
        assertEquals(FIRST, level.read(0b11));
        MetaProperty<Facing> facing = MetaProperty.ofEnum("facing", 0b11, null, Facing.WEST, null, Facing.NORTH);
        assertEquals(Arrays.asList(Facing.WEST, Facing.NORTH), facing.getValues());
        assertEquals(Facing.WEST, facing.read(0b00));
        assertEquals(Facing.WEST, facing.read(0b10));
        assertEquals(Facing.NORTH, facing.read(0b11));
        assertEquals(0b01, facing.write(0b00, Facing.WEST));
    }

    @Test
    void savedIndexNumbersEachCombinationOnce() {
        SavedProperty<Boolean> runningProperty = SavedProperty.ofBoolean("running", false);
        SavedProperty<Integer> levelProperty = SavedProperty.ofInteger("level", 3, 12, 7);
        SavedProperty<Facing> facingProperty = SavedProperty.ofEnum("facing", Facing.SOUTH);
        PropertyDefinition definition = define(runningProperty, levelProperty, facingProperty);
        Set<Integer> indices = new HashSet<>();
        for (boolean running : runningProperty.getValues()) {
            for (int level : levelProperty.getValues()) {
                for (Facing facing : facingProperty.getValues()) {
                    Object[] values = { running, level, facing };
                    int index = definition.encodeSavedValues(values);
                    assertArrayEquals(values, definition.decodeSavedValues(index));
                    indices.add(index);
                }
            }
        }
        int combinations = definition.countSavedCombinations();
        assertEquals(combinations, indices.size());
        assertThrows(IllegalArgumentException.class, () -> definition.decodeSavedValues(-1));
        assertThrows(IllegalArgumentException.class, () -> definition.decodeSavedValues(combinations));
    }

    @Test
    void valueNamesIdentifyOneValue() {
        SavedProperty<Facing> property = SavedProperty.ofEnum("facing", Facing.NORTH);
        for (Facing facing : Facing.values()) {
            assertEquals(facing, property.findValue(property.getValueName(facing)));
        }
        assertThrows(IllegalArgumentException.class, () -> SavedProperty.ofEnum("unit", Unit.MB));
    }

    @Test
    void bitsCoverTheRangeFromLowestToHighest() {
        for (int lowest = 0; lowest < 16; lowest++) {
            for (int highest = lowest; highest < 16; highest++) {
                int mask = MetaProperty.bits(lowest, highest);
                assertEquals(highest - lowest + 1, Integer.bitCount(mask));
                assertEquals(lowest, Integer.numberOfTrailingZeros(mask));
            }
        }
        assertThrows(IllegalArgumentException.class, () -> MetaProperty.bits(3, 2));
        assertThrows(IllegalArgumentException.class, () -> MetaProperty.bit(16));
    }

    @Test
    void propertyRejectsValuesThatItCantStore() {
        assertThrows(IllegalArgumentException.class, () -> MetaProperty.ofInteger("level", 3, 12, 0b111));
        assertThrows(IllegalArgumentException.class, () -> MetaProperty.ofInteger("level", 3, 12, 0b1011_0000));
        assertThrows(IllegalArgumentException.class, () -> MetaProperty.ofBoolean("running", 0x1_0000));
        assertThrows(
                IllegalArgumentException.class,
                () -> MetaProperty.ofEnum("facing", 0b11, Facing.NORTH, Facing.NORTH));
        assertThrows(IllegalArgumentException.class, () -> SavedProperty.ofInteger("level", 3, 12, 2));
        assertThrows(
                IllegalArgumentException.class,
                () -> ContextualProperty.ofInteger("level", 3, 12, 2, (access, x, y, z, state) -> x));
    }

    @Test
    void blockRejectsPropertiesThatClash() {
        MetaProperty<Boolean> running = MetaProperty.ofBoolean("running", 0b100);
        MetaProperty<Integer> overlapping = MetaProperty.ofInteger("level", 0, 1, 0b1100);
        assertThrows(IllegalArgumentException.class, () -> define(running, overlapping));
        SavedProperty<Boolean> sameName = SavedProperty.ofBoolean("running", false);
        assertThrows(IllegalArgumentException.class, () -> define(running, sameName));
        PropertyDefinition.Builder builder = new PropertyDefinition.Builder("test:block");
        builder.add(running);
        assertTrue(builder.isConflicting(overlapping));
        assertTrue(builder.isConflicting(sameName));
        assertFalse(builder.isConflicting(MetaProperty.ofInteger("level", 0, 1, 0b1000)));
        final int HALF_BITS_VALUES = 1 << 8;
        SavedProperty<Integer> low = SavedProperty.ofInteger("low", 1, HALF_BITS_VALUES, 1);
        SavedProperty<Integer> high = SavedProperty.ofInteger("high", 1, HALF_BITS_VALUES, 1);
        SavedProperty<Integer> tooHigh = SavedProperty.ofInteger("high", 1, HALF_BITS_VALUES + 1, 1);
        assertEquals(PropertyDefinition.MAX_SAVED_COMBINATIONS, define(low, high).countSavedCombinations());
        assertThrows(IllegalArgumentException.class, () -> define(low, tooHigh));
    }

    @Test
    void contextualReaderReturnsAValueOfTheProperty() {
        final int DEFAULT_LEVEL = 7;
        final int WORLD_LEVEL = 12;
        final int OUTDATED_LEVEL = 3;
        ContextualProperty<Integer> level = ContextualProperty
                .ofInteger("level", 3, 12, DEFAULT_LEVEL, (access, x, y, z, state) -> x);
        ContextualProperty<Integer> stateLevel = ContextualProperty
                .ofInteger("state_level", 3, 12, DEFAULT_LEVEL, IContextualReader.ofState(BlockState::getMetadata));
        MetaProperty<Integer> metadata = MetaProperty.ofInteger("metadata", 0, 15, 0b1111);
        PropertyDefinition definition = define(metadata, level, stateLevel);
        for (int value : level.getValues()) {
            assertEquals(value, level.read(null, value, 0, 0, null));
            BlockState state = BlockState.createRegisteredState(null, value, definition, definition.getSavedDefaults());
            assertArrayEquals(new Object[] { DEFAULT_LEVEL, value }, definition.readContextualValues(state));
            // with() needs a registered block to change the metadata. Start from an outdated value
            Object[] outdatedValues = { WORLD_LEVEL, OUTDATED_LEVEL };
            ContextualState changed = new ContextualState(state, outdatedValues).with(metadata, value);
            assertEquals(WORLD_LEVEL, changed.get(level));
            assertEquals(value, changed.get(stateLevel));
        }
        assertThrows(IllegalStateException.class, () -> level.read(null, 2, 0, 0, null));
        assertThrows(IllegalStateException.class, () -> level.read(null, 13, 0, 0, null));

        assertSlabType(SlabType.BOTTOM, false, 0);
        assertSlabType(SlabType.TOP, false, 0b1000);
        assertSlabType(SlabType.DOUBLE, true, 0);
    }

    @Test
    void unlistedPropertyAcceptsEachValueButNull() {
        ContextualProperty<String> plant = ContextualProperty
                .ofUnlisted("plant", name -> name, "none", (access, x, y, z, state) -> x == 0 ? null : "fern" + x);
        assertEquals("fern1", plant.read(null, 1, 0, 0, null));
        assertThrows(IllegalStateException.class, () -> plant.read(null, 0, 0, 0, null));
    }

    @Test
    void textOfValuesParsesToTheSameValues() {
        final int MAX_LENGTH = 12;
        SavedProperty<Facing> facing = SavedProperty.ofEnum("facing", Facing.NORTH);
        ContextualProperty<String> text = ContextualProperty
                .ofUnlisted("text", name -> name, name -> name, "", (access, x, y, z, state) -> "");
        ContextualProperty<Integer> item = ContextualProperty
                .ofUnlisted("item", String::valueOf, Integer::valueOf, 0, (access, x, y, z, state) -> x);
        ContextualProperty<Integer> unparsed = ContextualProperty
                .ofUnlisted("item", String::valueOf, 0, (access, x, y, z, state) -> x);
        String characters = "a=,\\[]+@\n";
        String[] boundaries = { "", ",", "\\", "a\\", ",item=5", "\\,item=5" };
        Random random = new Random(1);
        for (int trial = 0; trial < 1000; trial++) {
            StringBuilder randomText = new StringBuilder();
            for (int i = random.nextInt(MAX_LENGTH); i > 0; i--) {
                randomText.append(characters.charAt(random.nextInt(characters.length())));
            }
            Object[] values = { Facing.values()[trial % Facing.values().length],
                    trial < boundaries.length ? boundaries[trial] : randomText.toString(), random.nextInt() };
            String entries = String.join(
                    ",",
                    StateText.formatEntry(facing, (Facing) values[0]),
                    StateText.formatEntry(text, (String) values[1]),
                    StateText.formatEntry(item, (Integer) values[2]));
            assertArrayEquals(values, StateText.parseValues(Arrays.asList(facing, text, item), entries));
        }
        assertThrows(IllegalArgumentException.class, () -> StateText.parseValues(Arrays.asList(facing), "facing=up"));
        assertThrows(IllegalArgumentException.class, () -> StateText.parseValues(Arrays.asList(facing), "item=5"));
        assertThrows(IllegalArgumentException.class, () -> StateText.parseValues(Arrays.asList(item), "item=five"));
        assertThrows(IllegalArgumentException.class, () -> StateText.parseValues(Arrays.asList(unparsed), "item=5"));
    }

    @Test
    void eachItemReaderGetsTheResultOfTheReaderBefore() {
        final int DEFAULT_LEVEL = 7;
        ContextualProperty<Integer> level = ContextualProperty
                .ofInteger("level", 3, 12, DEFAULT_LEVEL, (access, x, y, z, state) -> x);
        ContextualProperty<Integer> copy = ContextualProperty
                .ofInteger("copy", 3, 12, DEFAULT_LEVEL, (access, x, y, z, state) -> x);
        for (int value : level.getValues()) {
            PropertyDefinition.Builder builder = new PropertyDefinition.Builder("test:block");
            builder.add(level, copy);
            builder.addItemReader((stack, state) -> state.with(level, value));
            builder.addItemReader((stack, state) -> state.with(copy, state.get(level)));
            PropertyDefinition definition = builder.build();
            BlockState state = BlockState.createRegisteredState(null, 0, definition, definition.getSavedDefaults());
            ContextualState defaults = new ContextualState(state, definition.readContextualValues(state));

            assertEquals(value, definition.readItemState(null, defaults).get(copy));
            assertEquals(DEFAULT_LEVEL, defaults.get(level));
            assertThrows(IllegalArgumentException.class, () -> defaults.with(level, 2));
            assertThrows(IllegalArgumentException.class, () -> defaults.with(level, 13));
        }
    }

    private static void assertSlabType(SlabType expected, boolean isDoubleSlab, int metadata) {
        PropertyDefinition definition = define(VanillaProperties.SLAB_TYPE);
        BlockState slab = BlockState.createRegisteredState(
                new BlockStoneSlab(isDoubleSlab),
                metadata,
                definition,
                definition.getSavedDefaults());
        assertArrayEquals(new Object[] { expected }, definition.readContextualValues(slab));
    }

    private static PropertyDefinition define(BlockProperty<?>... properties) {
        PropertyDefinition.Builder builder = new PropertyDefinition.Builder("test:block");
        builder.add(properties);
        return builder.build();
    }

    private static <T> void assertRoundTrip(MetaProperty<T> property, int metadata) {
        for (T value : property.getValues()) {
            int written = property.write(metadata, value);
            assertEquals(value, property.read(written));
            assertEquals(metadata & ~property.getMask(), written & ~property.getMask());
        }
    }

    private enum Facing {
        NORTH,
        EAST,
        SOUTH,
        WEST
    }

    private enum Unit {
        mB,
        MB
    }
}
