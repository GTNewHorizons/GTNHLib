package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

/**
 * A name for bits of the metadata. The value at index {@code i} of {@link #getValues} is the bit value {@code i}. A bit
 * value without a value of the property reads as the first value.
 */
public final class MetaProperty<T> extends StateProperty<T> {

    private final int mask;
    private final int shift;

    private MetaProperty(String name, int mask, List<T> values, Function<T, String> valueNamer) {
        super(name, values, valueNamer);
        this.mask = mask;
        this.shift = Integer.numberOfTrailingZeros(mask);
        int field = mask >>> shift;
        boolean isContiguous = mask != 0 && (mask & ~BlockStates.MAX_METADATA) == 0 && (field & field + 1) == 0;
        if (!isContiguous) {
            throw new IllegalArgumentException(
                    "Block property '" + name
                            + "' mask "
                            + Integer.toBinaryString(mask)
                            + " (expected one run of bits within "
                            + Integer.toBinaryString(BlockStates.MAX_METADATA)
                            + ")");
        }
        if (values.size() > field + 1) {
            throw new IllegalArgumentException(
                    "Block property '" + name
                            + "' has "
                            + values.size()
                            + " values (expected at most "
                            + (field + 1)
                            + " for mask "
                            + Integer.toBinaryString(mask)
                            + ")");
        }
    }

    /**
     * Returns a property that is {@code false} for the bit value 0 and {@code true} for the bit value 1.
     *
     * @throws IllegalArgumentException if {@code name} isn't lowercase letters, digits and underscores, or {@code mask}
     *                                  isn't one run of bits of {@link BlockStates#MAX_METADATA}
     */
    public static MetaProperty<Boolean> ofBoolean(String name, int mask) {
        return new MetaProperty<>(name, mask, BOOLEANS, String::valueOf);
    }

    /**
     * Returns a property that is {@code min} for the bit value 0.
     *
     * @throws IllegalArgumentException if {@code name} isn't lowercase letters, digits and underscores, {@code mask}
     *                                  isn't one run of bits of {@link BlockStates#MAX_METADATA}, or the range is empty
     *                                  or has more values than {@code mask}
     */
    public static MetaProperty<Integer> ofInteger(String name, int min, int max, int mask) {
        return new MetaProperty<>(name, mask, listIntegers(name, min, max), String::valueOf);
    }

    /**
     * Returns a property that is {@code valuesByBits[i]} for the bit value {@code i}. Constants of the enum that aren't
     * in {@code valuesByBits} aren't values of the property.
     *
     * @throws IllegalArgumentException if {@code name} isn't lowercase letters, digits and underscores, {@code mask}
     *                                  isn't one run of bits of {@link BlockStates#MAX_METADATA}, or
     *                                  {@code valuesByBits} is empty, has a constant twice, or has more values than
     *                                  {@code mask}
     */
    @SafeVarargs
    public static <E extends Enum<E>> MetaProperty<E> ofEnum(String name, int mask, E... valuesByBits) {
        return new MetaProperty<>(name, mask, Arrays.asList(valuesByBits), BlockProperty::nameConstant);
    }

    /** Returns the mask of metadata bit {@code index}, counted from 0 at the lowest bit. */
    public static int bit(int index) {
        return bits(index, index);
    }

    /**
     * Returns the mask of the metadata bits from {@code lowest} to {@code highest}. {@code bits(4, 7)} is
     * {@code 0b1111_0000}. Vanilla stores bits 0 to 3 of the metadata, and drops the other bits. EndlessIDs stores bits
     * 0 to 15.
     *
     * @throws IllegalArgumentException if the range is empty or outside the metadata bits
     */
    public static int bits(int lowest, int highest) {
        int metadataBits = Integer.bitCount(BlockStates.MAX_METADATA);
        if (lowest < 0 || highest < lowest || highest >= metadataBits) {
            throw new IllegalArgumentException(
                    "Metadata bits " + lowest
                            + " to "
                            + highest
                            + " (expected 0 <= lowest <= highest < "
                            + metadataBits
                            + ")");
        }
        return (int) ((1L << highest + 1) - (1L << lowest));
    }

    int getMask() {
        return mask;
    }

    @Override
    T readState(BlockState state) {
        return read(state.getMetadata());
    }

    @Override
    BlockState writeState(BlockState state, T value) {
        return state.withMetadata(write(state.getMetadata(), value));
    }

    T read(int metadata) {
        int bits = (metadata & mask) >>> shift;
        return getValues().get(bits < getValues().size() ? bits : 0);
    }

    int write(int metadata, T value) {
        return metadata & ~mask | indexOf(value) << shift;
    }
}
