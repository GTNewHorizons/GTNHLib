package com.gtnewhorizon.gtnhlib.datastructs.palette;

import static com.gtnewhorizon.gtnhlib.datastructs.palette.TestArrays.readValues;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Checks {@link PalettizedArray} against a plain int array over random writes. */
class PalettizedArrayTest {

    private static final int SECTION_SIZE = 4096;
    private static final long SEED = 1;

    static Stream<Arguments> valuePools() {
        final int SMALL_MAX_VALUE = 1 << 12;
        return TestArrays.createValuePools(SMALL_MAX_VALUE, Integer.MAX_VALUE);
    }

    /** Returns each value pool with each {@link Start}. */
    static Stream<Arguments> startCases() {
        return valuePools().flatMap(
                pool -> Stream.of(Start.values()).map(start -> Arguments.of(pool.get()[0], pool.get()[1], start)));
    }

    /** An array returns the values it was made with, then the last value written to each entry. */
    @ParameterizedTest
    @MethodSource("startCases")
    void arrayReturnsTheLastValueOfEachEntry(int distinctValues, int maxValue, Start start) {
        Random random = new Random(SEED + Objects.hash(distinctValues, maxValue, start.name()));
        int[] pool = TestArrays.pickDistinct(random, distinctValues, maxValue);
        int[] expected = start.createValues(pool);
        PalettizedArray<Integer> array = start.createArray(expected.clone());

        assertHasValues(expected, array);
        array = writeRandomValues(random, array, expected, pool);

        assertHasValues(expected, array);
    }

    /**
     * The count of a palette index is the number of entries with the index's palette value, in a pass for the index and
     * in one pass for every index. An array without a palette has no palette index to count.
     * {@link PalettizedArray#forEachEntry} passes the entries of a value to the action, and runs the matcher for each
     * palette value, or for each entry when the array doesn't have a palette.
     */
    @ParameterizedTest
    @MethodSource("valuePools")
    void entriesWithIndexAreTheEntriesOfThatPaletteValue(int distinctValues, int maxValue) {
        Random random = new Random(SEED + Objects.hash(distinctValues, maxValue));
        int[] pool = TestArrays.pickDistinct(random, distinctValues, maxValue);
        int[] values = new int[SECTION_SIZE];
        for (int i = 0; i < SECTION_SIZE; i++) {
            values[i] = pool[random.nextInt(pool.length)];
        }
        PalettizedArray<Integer> array = PalettizedArray.copyOf(values, Integer::valueOf);

        int[] palette = array.copyPalette();

        int wanted = values[SECTION_SIZE - 1];
        int[] matcherCalls = new int[1];
        List<Integer> matchedEntries = new ArrayList<>();
        array.forEachEntry(value -> {
            matcherCalls[0]++;
            return value == wanted;
        }, (value, index) -> {
            assertEquals(wanted, value);
            matchedEntries.add(index);
        });
        assertEquals(
                IntStream.range(0, SECTION_SIZE).filter(i -> values[i] == wanted).boxed().collect(Collectors.toList()),
                matchedEntries);
        assertEquals(palette == null ? SECTION_SIZE : palette.length, matcherCalls[0]);
        if (palette == null) {
            assertThrows(IllegalStateException.class, () -> array.countEntriesWithIndex(0));
            assertThrows(IllegalStateException.class, array::countEntriesPerIndex);
            return;
        }
        int[] counts = array.countEntriesPerIndex();
        for (int i = 0; i < palette.length; i++) {
            int entries = 0;
            for (int value : values) {
                entries += value == palette[i] ? 1 : 0;
            }
            assertEquals(entries, array.countEntriesWithIndex(i));
            assertEquals(entries, counts[i]);
        }
    }

    /** After {@link PalettizedArray#narrow}, a write of a value that the palette has doesn't add the value again. */
    @ParameterizedTest
    @MethodSource("valuePools")
    void writesAfterNarrowingReuseThePalette(int distinctValues, int maxValue) {
        Random random = new Random(SEED + Objects.hash(distinctValues, maxValue));
        int[] pool = TestArrays.pickDistinct(random, distinctValues, maxValue);
        int[] expected = Start.COPY_OF.createValues(pool);
        PalettizedArray<Integer> array = Start.COPY_OF.createArray(expected.clone());
        int bits = array.getBits();
        int paletteSize = array.getPaletteSize();

        array = writeRandomValues(random, array.narrow(), expected, pool);

        assertHasValues(expected, array);
        assertEquals(bits, array.getBits());
        assertEquals(paletteSize, array.getPaletteSize());
    }

    @Test
    void unusedValuesDoNotGrowThePalette() {
        final int CHANGES = 10_000;
        final int STATES_IN_USE = 4;
        // the states in use, the value written last, and the value being added, in a power of 2
        final int MAX_BITS = 4;
        Random random = new Random(SEED);
        int[] expected = new int[SECTION_SIZE];
        PalettizedArray<Integer> array = new PalettizedArray<>(SECTION_SIZE, 0, Integer::valueOf);

        // each change writes a value that later writes don't use, then the final value
        for (int change = 0; change < CHANGES; change++) {
            int index = random.nextInt(SECTION_SIZE);
            int value = random.nextInt(STATES_IN_USE);
            array = array.set(index, STATES_IN_USE + change).set(index, value);
            expected[index] = value;
            assertTrue(array.getBits() <= MAX_BITS);
        }
        assertHasValues(expected, array);
    }

    /** {@link PalettizedArray#narrow} keeps each value at the fewest bits after half of the values go unused. */
    @ParameterizedTest
    @MethodSource("valuePools")
    void narrowedArrayKeepsTheValuesAtTheFewestBits(int distinctValues, int maxValue) {
        final int MAX_PALETTE_SIZE = 256;
        Random random = new Random(SEED + Objects.hash(distinctValues, maxValue));
        int[] pool = TestArrays.pickDistinct(random, distinctValues, maxValue);
        int[] expected = fillFromPool(pool);
        // without a palette, the largest value sets the bits of every entry
        PalettizedArray<Integer> array = PalettizedArray.copyOf(expected.clone(), Integer::valueOf)
                .set(0, Integer.MAX_VALUE);
        int[] remainingPool = Arrays.copyOf(pool, Math.max(1, distinctValues / 2));
        for (int i = 0; i < SECTION_SIZE; i++) {
            expected[i] = remainingPool[i % remainingPool.length];
            array = array.set(i, expected[i]);
        }

        PalettizedArray<Integer> narrowed = array.narrow();

        assertHasValues(expected, narrowed);
        boolean hasPalette = remainingPool.length <= MAX_PALETTE_SIZE;
        if (narrowed.getBits() < array.getBits()) {
            assertEquals(hasPalette ? remainingPool.length : 0, narrowed.getPaletteSize());
        } else {
            assertSame(array, narrowed);
        }
        if (narrowed.getBits() > 0) {
            int narrowerBits = narrowed.getBits() / 2;
            int largestStored = hasPalette ? remainingPool.length - 1 : maxValue;
            assertTrue(largestStored >= 1 << narrowerBits);
        }
        assertSame(narrowed, narrowed.narrow());
        writeRandomValues(random, narrowed, expected, pool);
    }

    /**
     * An entry read from damaged input whose index is past the palette reads 0 after {@link PalettizedArray#narrow},
     * and after new values fill the palette. Bits set in the unused fields of the last word don't count as entries.
     * Without such an entry, {@link PalettizedArray#forEachEntry} doesn't resolve the value 0, and a value added during
     * the loop doesn't read as 0.
     */
    @Test
    void damageInRestoredInputStaysOutOfTheEntries() {
        final int SAVED_VALUE = 5;
        final int NEW_VALUES = 3;
        final int BITS = 2;
        // 2 bits fit 32 entries in a word, so the second word has one entry and 31 unused fields
        final int SIZE = 33;
        PalettizedArray<Integer> array = restoreDamaged(SIZE, SAVED_VALUE);

        assertEquals(SIZE - 1, array.countEntriesWithIndex(0));
        assertTrue(array.hasEntryPastPalette());
        List<Integer> zeroEntries = new ArrayList<>();
        array.forEachEntry(value -> value == 0, (value, index) -> zeroEntries.add(index));
        assertEquals(Collections.singletonList(1), zeroEntries);
        PalettizedArray<Integer> undamaged = PalettizedArray
                .restore(SIZE, BITS, new int[] { SAVED_VALUE }, new int[0], value -> {
                    assertEquals(SAVED_VALUE, value);
                    return value;
                });
        assertFalse(undamaged.hasEntryPastPalette());
        int[] actionCalls = new int[1];
        undamaged.forEachEntry(value -> value == SAVED_VALUE, (value, index) -> actionCalls[0]++);
        assertEquals(SIZE, actionCalls[0]);
        // entry 1 has the saved value, and the others have 0
        PalettizedArray<Integer> changing = PalettizedArray
                .restore(SIZE, BITS, new int[] { 0, SAVED_VALUE }, new int[] { 0b0100, 0 }, Integer::valueOf);
        changing.forEachEntry(value -> value == 0, (value, index) -> {
            assertNotEquals(1, index);
            changing.set(1, SAVED_VALUE + 1);
        });
        assertEquals(0, array.narrow().get(1));
        for (int i = 0; i < NEW_VALUES; i++) {
            array = array.set(2 + i, SAVED_VALUE + 1 + i);
        }

        assertEquals(0, array.get(1));
        assertEquals(SAVED_VALUE, array.get(0));
        assertEquals(SAVED_VALUE + NEW_VALUES, array.get(1 + NEW_VALUES));
    }

    /**
     * {@link PalettizedArray#set} of the value of a one-value array returns the array, and set() of another value
     * returns a copy. The entries stay 0.
     */
    @Test
    void singleValueArrayNeverChanges() {
        final int MAX_VALUE = 16;
        Random random = new Random(SEED);
        PalettizedArray<Integer> array = new PalettizedArray<>(SECTION_SIZE, 0, Integer::valueOf);

        for (int value = 0; value < MAX_VALUE; value++) {
            for (int index : new int[] { 0, SECTION_SIZE - 1, random.nextInt(SECTION_SIZE) }) {
                assertEquals(value == 0, array.set(index, value) == array);
            }
        }
        assertArrayEquals(new int[SECTION_SIZE], readValues(array, SECTION_SIZE));
    }

    /**
     * The constructor rejects a negative value. {@link PalettizedArray#getObject},
     * {@link PalettizedArray#getPaletteObject}, and {@link PalettizedArray#forEachEntry} throw when the array has no
     * resolver. {@link PalettizedArray#getPaletteObject} also throws when the array has no palette, and for an index
     * past the palette.
     */
    @Test
    void invalidUseIsRejected() {
        int[] distinctValues = new int[SECTION_SIZE];
        for (int i = 0; i < SECTION_SIZE; i++) {
            distinctValues[i] = i;
        }
        PalettizedArray<Integer> withoutResolver = new PalettizedArray<>(SECTION_SIZE, 0, null);
        PalettizedArray<Integer> withoutPalette = PalettizedArray.copyOf(distinctValues, Integer::valueOf);
        PalettizedArray<Integer> oneValue = new PalettizedArray<>(SECTION_SIZE, 0, Integer::valueOf);

        assertThrows(IllegalArgumentException.class, () -> new PalettizedArray<>(SECTION_SIZE, -1, null));
        assertThrows(IllegalStateException.class, () -> withoutResolver.getObject(0));
        assertThrows(IllegalStateException.class, () -> withoutResolver.getPaletteObject(0));
        assertThrows(
                IllegalStateException.class,
                () -> withoutResolver.forEachEntry(value -> true, (value, index) -> {}));
        assertThrows(IllegalStateException.class, () -> withoutPalette.getPaletteObject(0));
        assertThrows(IllegalArgumentException.class, () -> oneValue.getPaletteObject(1));
    }

    /**
     * Returns a restored 2-bit array with {@code savedValue} as its only palette value. Entry 1 and every unused field
     * of the second word have index 3, which is past the palette.
     */
    private static PalettizedArray<Integer> restoreDamaged(int size, int savedValue) {
        final int BITS = 2;
        int[] wordHalves = { 0b1100, 0, ~0b11, -1 };
        return PalettizedArray.restore(size, BITS, new int[] { savedValue }, wordHalves, Integer::valueOf);
    }

    /** Returns entries that take the values of {@code pool} in turn. */
    private static int[] fillFromPool(int[] pool) {
        int[] values = new int[SECTION_SIZE];
        for (int i = 0; i < SECTION_SIZE; i++) {
            values[i] = pool[i % pool.length];
        }
        return values;
    }

    /** Checks each entry of {@code array} against {@code expected} through get(), copyValues() and getObject(). */
    private static void assertHasValues(int[] expected, PalettizedArray<Integer> array) {
        assertArrayEquals(expected, readValues(array, SECTION_SIZE));
        for (int i = 0; i < SECTION_SIZE; i++) {
            assertEquals(expected[i], array.get(i));
            assertEquals(Integer.valueOf(expected[i]), array.getObject(i));
        }
    }

    /**
     * Writes values of {@code pool} to random entries of {@code array} and of {@code expected}. Before each write, the
     * entry of {@code array} has to equal the entry of {@code expected}.
     */
    private static PalettizedArray<Integer> writeRandomValues(Random random, PalettizedArray<Integer> array,
            int[] expected, int[] pool) {
        final int WRITES = 20_000;
        PalettizedArray<Integer> written = array;
        for (int write = 0; write < WRITES; write++) {
            int index = random.nextInt(SECTION_SIZE);
            int value = pool[random.nextInt(pool.length)];
            assertEquals(expected[index], written.get(index));
            written = written.set(index, value);
            expected[index] = value;
        }
        return written;
    }

    /** The two ways to make an array: the constructor from one value, and copyOf() from a pool's values. */
    enum Start {

        CONSTRUCTOR {

            @Override
            int[] createValues(int[] pool) {
                int[] values = new int[SECTION_SIZE];
                Arrays.fill(values, pool[0]);
                return values;
            }

            @Override
            PalettizedArray<Integer> createArray(int[] values) {
                return new PalettizedArray<>(SECTION_SIZE, values[0], Integer::valueOf);
            }
        },
        COPY_OF {

            @Override
            int[] createValues(int[] pool) {
                return fillFromPool(pool);
            }

            @Override
            PalettizedArray<Integer> createArray(int[] values) {
                return PalettizedArray.copyOf(values, Integer::valueOf);
            }
        };

        abstract int[] createValues(int[] pool);

        abstract PalettizedArray<Integer> createArray(int[] values);
    }
}
