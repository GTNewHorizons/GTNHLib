package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.List;
import java.util.function.Function;

import com.google.common.collect.ImmutableList;

/**
 * A {@code SavedProperty} is a property saved in the world, separately from the metadata. An {@link IBlockStateStorage}
 * stores the values. <a href="https://github.com/GTNewHorizons/Palettized">Palettized</a> does this, and if you use
 * {@code SavedProperty} you must make Palettized a dependency. Without an {@link IBlockStateStorage}, GTNHLib throws an
 * {@link IllegalStateException} when mod loading completes.
 *
 * <pre>
 * 
 * public static final SavedProperty&lt;ForgeDirection&gt; FACING = SavedProperty.ofEnum("facing", NORTH);
 * </pre>
 *
 * The last argument is the default value. A block has the default value when:
 * <ul>
 * <li>{@code World.setBlock()} placed the block or changed the metadata. To set a value, call
 * {@link BlockStates#setState} or {@link BlockStates#setValue}. {@code World.setBlockMetadataWithNotify()} keeps the
 * value.</li>
 * <li>the world was saved before the block had the property</li>
 * <li>the saved value isn't a value of the property. Worlds save the property and the value by name, so a renamed
 * property or value reads as the default.</li>
 * </ul>
 *
 * <p>
 * Each method that creates a property throws an {@link IllegalArgumentException} for:
 * <ul>
 * <li>a name that isn't lowercase letters, digits and underscores</li>
 * <li>a default value that isn't a value of the property</li>
 * <li>an empty range, or more than {@link #MAX_VALUES} values</li>
 * <li>an enum with two constants that have the same lowercase name</li>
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

    /** @throws IllegalArgumentException for an argument that {@link SavedProperty} rejects */
    public static SavedProperty<Boolean> ofBoolean(String name, boolean defaultValue) {
        return new SavedProperty<>(name, BOOLEANS, String::valueOf, defaultValue);
    }

    /** @throws IllegalArgumentException for an argument that {@link SavedProperty} rejects */
    public static SavedProperty<Integer> ofInteger(String name, int min, int max, int defaultValue) {
        return new SavedProperty<>(name, listIntegers(name, min, max), String::valueOf, defaultValue);
    }

    /**
     * Returns a property with each constant of the enum of {@code defaultValue}.
     *
     * @throws IllegalArgumentException for an argument that {@link SavedProperty} rejects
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
