package com.gtnewhorizon.gtnhlib.api.blockstate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Random;

import org.junit.jupiter.api.Test;

class PropertyDefinitionTest {

    @Test
    void metaWriteThenReadReturnsTheValueAndKeepsOtherBits() {
        MetaProperty<Boolean> running = MetaProperty.ofBoolean("running", MetaProperty.bit(0));
        MetaProperty<Integer> level = MetaProperty.ofInteger("level", 3, 12, MetaProperty.bits(1, 4));
        MetaProperty<Facing> facing = MetaProperty
                .ofEnum("facing", MetaProperty.bits(14, 15), Facing.WEST, Facing.NORTH, Facing.SOUTH);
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
    }

    @Test
    void blockRejectsPropertiesThatClash() {
        MetaProperty<Boolean> running = MetaProperty.ofBoolean("running", 0b100);
        MetaProperty<Integer> overlapping = MetaProperty.ofInteger("level", 0, 1, 0b1100);
        assertThrows(IllegalArgumentException.class, () -> define(running, overlapping));
        MetaProperty<Boolean> sameName = MetaProperty.ofBoolean("running", 0b1);
        assertThrows(IllegalArgumentException.class, () -> define(running, sameName));
    }

    private static PropertyDefinition define(MetaProperty<?>... properties) {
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
}
