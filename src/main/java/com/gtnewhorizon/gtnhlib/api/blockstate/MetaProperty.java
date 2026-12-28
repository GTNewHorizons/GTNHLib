package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.google.common.collect.ImmutableList;

/**
 * A {@code MetaProperty} is a property stored in the metadata of a block.
 *
 * <pre>
 *
 * public static final MetaProperty&lt;ForgeDirection&gt; FACING = MetaProperty
 *         .ofEnum("facing", 0b0011, NORTH, EAST, SOUTH, WEST);
 * </pre>
 *
 * {@code FACING} is bits 0 and 1 of the metadata. The values are numbered in the order given: 0 is north, 1 is east, 2
 * is south, and 3 is west. A number without a value, such as 3 for a property with three values, reads as the first
 * value.
 *
 * <p>
 * {@link #ofEnum} skips a number for each {@code null}. For example, the facing of a vanilla furnace starts at 2:
 *
 * <pre>
 * MetaProperty.ofEnum("facing", 0b0111, null, null, NORTH, SOUTH, WEST, EAST);
 * </pre>
 *
 * <p>
 * {@link #bits} returns the mask for a range of bits. {@code MetaProperty.bits(0, 1)} is {@code 0b0011}.
 *
 * <p>
 * Each method that creates a property throws an {@link IllegalArgumentException} for:
 * <ul>
 * <li>a name that isn't lowercase letters, digits and underscores</li>
 * <li>a mask that isn't one unbroken run of metadata bits, such as {@code 0b0101}</li>
 * <li>more values than the mask has room for</li>
 * <li>an empty list of values, or the same value twice</li>
 * </ul>
 */
public final class MetaProperty<T> extends StateProperty<T> {

    private final int mask;
    private final int shift;
    // a number without a value has the first value
    private final List<T> valuesByBits;
    private final int[] bitsByIndex;

    private MetaProperty(String name, int mask, List<T> valuesByBits, Function<T, String> valueNamer) {
        super(name, valuesByBits.stream().filter(Objects::nonNull).collect(Collectors.toList()), valueNamer);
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
        if (valuesByBits.size() > field + 1) {
            throw new IllegalArgumentException(
                    "Block property '" + name
                            + "' has "
                            + valuesByBits.size()
                            + " values (expected at most "
                            + (field + 1)
                            + " for mask "
                            + Integer.toBinaryString(mask)
                            + ")");
        }

        List<T> filledValues = new ArrayList<>(valuesByBits);
        this.bitsByIndex = new int[getValues().size()];
        for (int bits = 0; bits < filledValues.size(); bits++) {
            T value = filledValues.get(bits);
            if (value == null) {
                filledValues.set(bits, getValues().get(0));
            } else {
                bitsByIndex[indexOf(value)] = bits;
            }
        }
        this.valuesByBits = ImmutableList.copyOf(filledValues);
    }

    /**
     * Returns a property with {@code false} stored as 0 and {@code true} stored as 1.
     *
     * @throws IllegalArgumentException for an argument that {@link MetaProperty} rejects
     */
    public static MetaProperty<Boolean> ofBoolean(String name, int mask) {
        return new MetaProperty<>(name, mask, BOOLEANS, String::valueOf);
    }

    /**
     * Returns a property with the whole numbers from {@code min} to {@code max}. {@code min} is stored as 0.
     *
     * @throws IllegalArgumentException for an argument that {@link MetaProperty} rejects
     */
    public static MetaProperty<Integer> ofInteger(String name, int min, int max, int mask) {
        return new MetaProperty<>(name, mask, listIntegers(name, min, max), String::valueOf);
    }

    /**
     * Returns a property with {@code valuesByBits[i]} stored as {@code i}. A {@code null} skips the number. Constants
     * of the enum that aren't in {@code valuesByBits} aren't values of the property.
     *
     * @throws IllegalArgumentException for an argument that {@link MetaProperty} rejects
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
        return valuesByBits.get(bits < valuesByBits.size() ? bits : 0);
    }

    int write(int metadata, T value) {
        return metadata & ~mask | bitsByIndex[indexOf(value)] << shift;
    }
}
