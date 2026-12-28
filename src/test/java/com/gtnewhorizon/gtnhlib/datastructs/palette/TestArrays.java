package com.gtnewhorizon.gtnhlib.datastructs.palette;

import java.util.LinkedHashSet;
import java.util.Random;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.params.provider.Arguments;

/** Generates the value pools of {@link PalettizedArray} tests, and reads arrays for a test to compare. */
public final class TestArrays {

    private TestArrays() {}

    /**
     * Returns pools of distinct values at the sizes where the layout changes:
     * <ul>
     * <li>one value</li>
     * <li>a full palette of 1, 2, 4, and 8 bits</li>
     * <li>one value past each full palette</li>
     * <li>a pool past a full palette of 8 bits</li>
     * </ul>
     * Each size comes once with {@code smallMaxValue} and once with {@code largeMaxValue}.
     */
    public static Stream<Arguments> createValuePools(int smallMaxValue, int largeMaxValue) {
        return Stream.of(1, 2, 3, 4, 5, 16, 17, 256, 257, 1000)
                .flatMap(count -> Stream.of(Arguments.of(count, smallMaxValue), Arguments.of(count, largeMaxValue)));
    }

    /** Returns {@code count} distinct values: {@code maxValue}, then 0, then random values below {@code maxValue}. */
    public static int[] pickDistinct(Random random, int count, int maxValue) {
        Set<Integer> values = new LinkedHashSet<>();
        values.add(maxValue);
        values.add(0);
        while (values.size() < count) {
            values.add(random.nextInt(maxValue));
        }
        return values.stream().limit(count).mapToInt(Integer::intValue).toArray();
    }

    public static int[] readValues(PalettizedArray<?> array, int size) {
        int[] values = new int[size];
        array.copyValues(values);
        return values;
    }
}
