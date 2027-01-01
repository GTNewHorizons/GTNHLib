package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.List;
import java.util.function.Function;

import javax.annotation.Nullable;

import net.minecraft.world.IBlockAccess;

import com.google.common.collect.ImmutableList;

/**
 * A {@code ContextualProperty} is a property that isn't stored. It has an {@link IContextualReader}, which computes the
 * value. {@link BlockStates#getValue} calls the reader on each call.
 *
 * <pre>
 * 
 * public static final ContextualProperty&lt;Boolean&gt; NORTH = ContextualProperty
 *         .ofBoolean("north", false, (access, x, y, z, state) -&gt; access.getBlock(x, y, z - 1) instanceof BlockFence);
 * </pre>
 *
 * {@code NORTH} is true for a fence with another fence to the north. The argument before the reader is the default
 * value. An item has the default value, because the block of an item doesn't have a position. If the value depends only
 * on the {@link BlockState}, use {@link IContextualReader#ofState}. The reader then computes the value for an item too.
 *
 * <p>
 * A {@code ContextualProperty} can't be set, so {@link BlockStates#setValue} and {@link BlockState#with} don't accept
 * one. To change the value, change what the reader reads, such as the neighbor block or the tile entity.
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
public final class ContextualProperty<T> extends BlockProperty<T> {

    private final T defaultValue;
    private final IContextualReader<T> reader;
    // null for a property that lists its values, or that `ContextualState.fromString()` can't read
    @Nullable
    private final Function<String, T> unlistedParser;

    private ContextualProperty(String name, List<T> values, Function<T, String> valueNamer, T defaultValue,
            IContextualReader<T> reader) {
        super(name, values, valueNamer);
        this.defaultValue = checkDefault(defaultValue);
        this.reader = reader;
        this.unlistedParser = null;
    }

    private ContextualProperty(String name, Function<T, String> unlistedNamer,
            @Nullable Function<String, T> unlistedParser, T defaultValue, IContextualReader<T> reader) {
        super(name, unlistedNamer);
        this.defaultValue = checkDefault(defaultValue);
        this.reader = reader;
        this.unlistedParser = unlistedParser;
    }

    private T checkDefault(T value) {
        if (!hasValue(value)) {
            throw rejectValue(value);
        }
        return value;
    }

    /** @throws IllegalArgumentException for an argument that {@link ContextualProperty} rejects */
    public static ContextualProperty<Boolean> ofBoolean(String name, boolean defaultValue,
            IContextualReader<Boolean> reader) {
        return new ContextualProperty<>(name, BOOLEANS, String::valueOf, defaultValue, reader);
    }

    /** @throws IllegalArgumentException for an argument that {@link ContextualProperty} rejects */
    public static ContextualProperty<Integer> ofInteger(String name, int min, int max, int defaultValue,
            IContextualReader<Integer> reader) {
        return new ContextualProperty<>(name, listIntegers(name, min, max), String::valueOf, defaultValue, reader);
    }

    /**
     * Returns a property with each constant of the enum of {@code defaultValue}.
     *
     * @throws IllegalArgumentException for an argument that {@link ContextualProperty} rejects
     */
    public static <E extends Enum<E>> ContextualProperty<E> ofEnum(String name, E defaultValue,
            IContextualReader<E> reader) {
        List<E> constants = ImmutableList.copyOf(defaultValue.getDeclaringClass().getEnumConstants());
        return new ContextualProperty<>(name, constants, BlockProperty::nameConstant, defaultValue, reader);
    }

    /**
     * Returns a property that accepts any value of its type. An example is the item in a flower pot. {@code T} needs an
     * {@code equals()} that compares contents. {@link net.minecraft.item.ItemStack} doesn't override {@code equals()}.
     *
     * @throws IllegalArgumentException for an argument that {@link ContextualProperty} rejects
     */
    public static <T> ContextualProperty<T> ofUnlisted(String name, Function<T, String> valueNamer, T defaultValue,
            IContextualReader<T> reader) {
        return new ContextualProperty<>(name, valueNamer, null, defaultValue, reader);
    }

    /**
     * Returns a property that accepts any value of its type, and that {@link ContextualState#fromString} can read.
     * {@code valueParser} is the inverse of {@code valueNamer}, and throws an {@link IllegalArgumentException} for a
     * text that isn't the name of a value:
     *
     * <pre>
     * ContextualProperty.ofUnlisted("item", String::valueOf, Integer::valueOf, 0, reader);
     * </pre>
     *
     * @throws IllegalArgumentException for an argument that {@link ContextualProperty} rejects
     */
    public static <T> ContextualProperty<T> ofUnlisted(String name, Function<T, String> valueNamer,
            Function<String, T> valueParser, T defaultValue, IContextualReader<T> reader) {
        return new ContextualProperty<>(name, valueNamer, valueParser, defaultValue, reader);
    }

    public T getDefaultValue() {
        return defaultValue;
    }

    /**
     * Returns the value whose {@link #getValueName} is {@code valueName}, or null. An unlisted property without a
     * {@code valueParser} returns null for each name.
     *
     * @throws IllegalArgumentException if the {@code valueParser} rejects {@code valueName}
     */
    @Override
    @Nullable
    public T findValue(String valueName) {
        return unlistedParser != null ? unlistedParser.apply(valueName) : super.findValue(valueName);
    }

    /** @throws IllegalStateException if the reader returns null or a value that the property doesn't list */
    @Override
    T read(IBlockAccess access, int x, int y, int z, BlockState state) {
        T value = reader.read(access, x, y, z, state);
        if (!hasValue(value)) {
            throw new IllegalStateException(
                    "Contextual property '" + getName()
                            + "' of "
                            + state
                            + " read "
                            + value
                            + " (expected "
                            + describeValues()
                            + ")");
        }
        return value;
    }

    /** @throws IllegalStateException if the reader returns null or a value that the property doesn't list */
    T readWithoutPosition(BlockState state) {
        return isReadFromState() ? read(null, 0, 0, 0, state) : defaultValue;
    }

    boolean isReadFromState() {
        return reader instanceof StateReader;
    }
}
