package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.List;
import java.util.function.Function;

import net.minecraft.world.IBlockAccess;

import com.google.common.collect.ImmutableList;

/**
 * A value that an {@link IContextualReader} computes from outside the {@link BlockState}, such as from a neighbor block
 * or the tile entity. A world doesn't store the value.
 */
public final class ContextualProperty<T> extends BlockProperty<T> {

    private final IContextualReader<T> reader;

    private ContextualProperty(String name, List<T> values, Function<T, String> valueNamer,
            IContextualReader<T> reader) {
        super(name, values, valueNamer);
        this.reader = reader;
    }

    private ContextualProperty(String name, Function<T, String> unlistedNamer, IContextualReader<T> reader) {
        super(name, unlistedNamer);
        this.reader = reader;
    }

    /** @throws IllegalArgumentException if {@code name} isn't lowercase letters, digits and underscores */
    public static ContextualProperty<Boolean> ofBoolean(String name, IContextualReader<Boolean> reader) {
        return new ContextualProperty<>(name, BOOLEANS, String::valueOf, reader);
    }

    /**
     * @throws IllegalArgumentException if {@code name} isn't lowercase letters, digits and underscores, or the range is
     *                                  empty or has more than {@link #MAX_VALUES} values
     */
    public static ContextualProperty<Integer> ofInteger(String name, int min, int max,
            IContextualReader<Integer> reader) {
        return new ContextualProperty<>(name, listIntegers(name, min, max), String::valueOf, reader);
    }

    /**
     * Returns a property with each constant of {@code enumClass}.
     *
     * @throws IllegalArgumentException if {@code name} isn't lowercase letters, digits and underscores, or the enum has
     *                                  more than {@link #MAX_VALUES} constants, or two constants with the same
     *                                  lowercase name
     */
    public static <E extends Enum<E>> ContextualProperty<E> ofEnum(String name, Class<E> enumClass,
            IContextualReader<E> reader) {
        List<E> constants = ImmutableList.copyOf(enumClass.getEnumConstants());
        return new ContextualProperty<>(name, constants, BlockProperty::nameConstant, reader);
    }

    /**
     * Returns a property that accepts any value of its type. An example is the item in a flower pot. {@code T} needs an
     * {@code equals()} that compares contents. {@link net.minecraft.item.ItemStack} doesn't override {@code equals()}.
     *
     * @throws IllegalArgumentException if {@code name} isn't lowercase letters, digits and underscores
     */
    public static <T> ContextualProperty<T> ofUnlisted(String name, Function<T, String> valueNamer,
            IContextualReader<T> reader) {
        return new ContextualProperty<>(name, valueNamer, reader);
    }

    /** @throws IllegalStateException if the reader returns a value that the property doesn't have */
    @Override
    T read(IBlockAccess access, int x, int y, int z, BlockState state) {
        T value = reader.read(access, x, y, z, state);
        boolean isValid = isUnlisted() ? value != null : indexOf(value) >= 0;
        if (!isValid) {
            throw new IllegalStateException(
                    "Contextual property '" + getName()
                            + "' of "
                            + state
                            + " read "
                            + value
                            + " (expected "
                            + (isUnlisted() ? "a value" : "one of " + getValues())
                            + ")");
        }
        return value;
    }
}
