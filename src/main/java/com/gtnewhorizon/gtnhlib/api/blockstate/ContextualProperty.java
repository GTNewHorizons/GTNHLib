package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.List;
import java.util.function.Function;

import net.minecraft.world.IBlockAccess;

import com.google.common.collect.ImmutableList;

/**
 * A {@code ContextualProperty} is a property that isn't stored. It has an {@link IContextualReader}, which computes the
 * value. {@link BlockStates#getValue} calls the reader on each call.
 *
 * <pre>
 * 
 * public static final ContextualProperty&lt;Boolean&gt; NORTH = ContextualProperty
 *         .ofBoolean("north", (access, x, y, z, state) -&gt; access.getBlock(x, y, z - 1) instanceof BlockFence);
 * </pre>
 *
 * {@code NORTH} is true for a fence with another fence to the north. A {@code ContextualProperty} can't be set, so
 * {@link BlockStates#setValue} and {@link BlockState#with} don't accept one. To change the value, change what the
 * reader reads, such as the neighbor block or the tile entity.
 *
 * <p>
 * Each method that creates a property throws an {@link IllegalArgumentException} for:
 * <ul>
 * <li>a name that isn't lowercase letters, digits and underscores</li>
 * <li>an empty range, or more than {@link #MAX_VALUES} values</li>
 * <li>an enum with two constants that have the same lowercase name</li>
 * </ul>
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

    /** @throws IllegalArgumentException for an argument that {@link ContextualProperty} rejects */
    public static ContextualProperty<Boolean> ofBoolean(String name, IContextualReader<Boolean> reader) {
        return new ContextualProperty<>(name, BOOLEANS, String::valueOf, reader);
    }

    /** @throws IllegalArgumentException for an argument that {@link ContextualProperty} rejects */
    public static ContextualProperty<Integer> ofInteger(String name, int min, int max,
            IContextualReader<Integer> reader) {
        return new ContextualProperty<>(name, listIntegers(name, min, max), String::valueOf, reader);
    }

    /**
     * Returns a property with each constant of {@code enumClass}.
     *
     * @throws IllegalArgumentException for an argument that {@link ContextualProperty} rejects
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
     * @throws IllegalArgumentException for an argument that {@link ContextualProperty} rejects
     */
    public static <T> ContextualProperty<T> ofUnlisted(String name, Function<T, String> valueNamer,
            IContextualReader<T> reader) {
        return new ContextualProperty<>(name, valueNamer, reader);
    }

    /** @throws IllegalStateException if the reader returns null or a value that the property doesn't list */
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
