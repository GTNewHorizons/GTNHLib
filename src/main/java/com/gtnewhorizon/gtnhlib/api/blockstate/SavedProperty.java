package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.List;
import java.util.function.Function;

import com.google.common.collect.ImmutableList;

/**
 * Data that a world stores beside the block and the metadata, with an {@link IBlockStateStorage}. The value is the
 * default value in these cases:
 * <ul>
 * <li>{@code World.setBlock()} places the block or changes the metadata. {@link BlockStates#setState} sets the value,
 * and {@code World.setBlockMetadataWithNotify()} keeps the value.</li>
 * <li>The world was saved before the block had the property.</li>
 * <li>The property doesn't have the stored value. Worlds store the names of the property and the value, so a new name
 * is a new property or value.</li>
 * </ul>
 */
public final class SavedProperty<T> extends StateProperty<T> {

    private final T defaultValue;

    private SavedProperty(String name, List<T> values, Function<T, String> valueNamer, T defaultValue) {
        super(name, values, valueNamer);
        this.defaultValue = defaultValue;
        if (indexOf(defaultValue) < 0) {
            throw rejectValue(defaultValue);
        }
    }

    /** @throws IllegalArgumentException if {@code name} isn't lowercase letters, digits and underscores */
    public static SavedProperty<Boolean> ofBoolean(String name, boolean defaultValue) {
        return new SavedProperty<>(name, BOOLEANS, String::valueOf, defaultValue);
    }

    /**
     * @throws IllegalArgumentException if {@code name} isn't lowercase letters, digits and underscores, the range is
     *                                  empty or has more than {@link #MAX_VALUES} values, or {@code defaultValue} is
     *                                  outside the range
     */
    public static SavedProperty<Integer> ofInteger(String name, int min, int max, int defaultValue) {
        return new SavedProperty<>(name, listIntegers(name, min, max), String::valueOf, defaultValue);
    }

    /**
     * Returns a property with each constant of the enum of {@code defaultValue}.
     *
     * @throws IllegalArgumentException if {@code name} isn't lowercase letters, digits and underscores, or the enum has
     *                                  more than {@link #MAX_VALUES} constants, or two constants with the same
     *                                  lowercase name
     */
    public static <E extends Enum<E>> SavedProperty<E> ofEnum(String name, E defaultValue) {
        List<E> constants = ImmutableList.copyOf(defaultValue.getDeclaringClass().getEnumConstants());
        return new SavedProperty<>(name, constants, BlockProperty::nameConstant, defaultValue);
    }

    public T getDefaultValue() {
        return defaultValue;
    }

    @Override
    T readState(BlockState state) {
        return state.getSavedValue(this);
    }

    @Override
    BlockState writeState(BlockState state, T value) {
        return state.withSavedValue(this, value);
    }
}
