package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;

import javax.annotation.Nullable;

import net.minecraft.world.IBlockAccess;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;

/**
 * A {@code BlockProperty} has a name and a list of values, such as {@code facing} with north, east, south, and west.
 * There are three kinds, and they differ in where the value comes from:
 * <ul>
 * <li>A {@link MetaProperty} is stored in the metadata of a block.</li>
 * <li>A {@link SavedProperty} is saved in the world, separately from the metadata.</li>
 * <li>A {@link ContextualProperty} has an {@link IContextualReader}, which computes the value.</li>
 * </ul>
 *
 * <p>
 * {@link BlockStates#getValue} reads each kind. Two properties with the same name are different properties, so keep
 * each property in a static field and pass that field wherever the property is used.
 */
public abstract class BlockProperty<T> {

    public static final int MAX_VALUES = 1 << 16;

    static final List<Boolean> BOOLEANS = ImmutableList.of(false, true);

    private static final Pattern NAME = Pattern.compile("[a-z0-9_]+");

    private final String name;
    private final List<T> values;
    private final Map<T, Integer> indexByValue;
    private final Map<T, String> nameByValue;
    private final Map<String, T> valueByName;
    // null for a property that lists its values
    @Nullable
    private final Function<T, String> unlistedNamer;

    // the subclasses are in this package, so other code can't add a kind of property
    BlockProperty(String name, List<T> values, Function<T, String> valueNamer) {
        checkName(name);
        if (values.isEmpty() || values.size() > MAX_VALUES) {
            throw new IllegalArgumentException(
                    "Block property '" + name
                            + "' has "
                            + values.size()
                            + " values (expected 1 to "
                            + MAX_VALUES
                            + ")");
        }

        ImmutableMap.Builder<T, Integer> indices = ImmutableMap.builder();
        ImmutableMap.Builder<T, String> names = ImmutableMap.builder();
        ImmutableMap.Builder<String, T> valuesByName = ImmutableMap.builder();
        for (int i = 0; i < values.size(); i++) {
            T value = values.get(i);
            indices.put(value, i);
            String valueName = valueNamer.apply(value);
            names.put(value, valueName);
            valuesByName.put(valueName, value);
        }

        this.name = name;
        this.values = ImmutableList.copyOf(values);
        // throws when the values have a constant twice
        this.indexByValue = indices.build();
        this.nameByValue = names.build();
        // throws when two enum constants have the same lowercase name
        this.valueByName = valuesByName.build();
        this.unlistedNamer = null;
    }

    BlockProperty(String name, Function<T, String> unlistedNamer) {
        checkName(name);
        this.name = name;
        this.values = ImmutableList.of();
        this.indexByValue = ImmutableMap.of();
        this.nameByValue = ImmutableMap.of();
        this.valueByName = ImmutableMap.of();
        this.unlistedNamer = unlistedNamer;
    }

    private static void checkName(String name) {
        if (!isValidName(name)) {
            throw new IllegalArgumentException(
                    "Block property name '" + name + "' (expected lowercase letters, digits and underscores)");
        }
    }

    static boolean isValidName(String name) {
        return NAME.matcher(name).matches();
    }

    /** @throws IllegalArgumentException if the range is empty or has more than {@link #MAX_VALUES} values */
    static List<Integer> listIntegers(String name, int min, int max) {
        if (max < min || (long) max - min >= MAX_VALUES) {
            throw new IllegalArgumentException(
                    "Block property '" + name
                            + "' range "
                            + min
                            + " to "
                            + max
                            + " (expected min <= max, and at most "
                            + MAX_VALUES
                            + " values)");
        }
        ImmutableList.Builder<Integer> values = ImmutableList.builder();
        for (int i = 0; i <= max - min; i++) {
            values.add(min + i);
        }
        return values.build();
    }

    static String nameConstant(Enum<?> constant) {
        return constant.name().toLowerCase(Locale.ROOT);
    }

    public String getName() {
        return name;
    }

    /** Returns the values in index order, or an empty list for an unlisted property. */
    public List<T> getValues() {
        return values;
    }

    /** Returns whether the property accepts any value of its type, as {@link ContextualProperty#ofUnlisted} does. */
    public boolean isUnlisted() {
        return unlistedNamer != null;
    }

    /** Returns the index of {@code value} in {@link #getValues}, or -1 for a value the property doesn't have. */
    public int indexOf(Object value) {
        Integer index = indexByValue.get(value);
        return index != null ? index : -1;
    }

    boolean hasValue(@Nullable Object value) {
        return isUnlisted() ? value != null : indexOf(value) >= 0;
    }

    /**
     * Returns the text for {@code value} in saves and messages, such as {@code east} for {@code EAST}.
     *
     * @throws IllegalArgumentException if the property doesn't have {@code value}
     */
    public String getValueName(T value) {
        if (unlistedNamer != null) {
            return unlistedNamer.apply(value);
        }
        String valueName = nameByValue.get(value);
        if (valueName == null) {
            throw rejectValue(value);
        }
        return valueName;
    }

    /** Returns the listed value whose {@link #getValueName} is {@code valueName}, or null. */
    @Nullable
    public T findValue(String valueName) {
        return valueByName.get(valueName);
    }

    /** Returns the value for a block with the property. {@code state} is the {@code BlockState} at the position. */
    abstract T read(IBlockAccess access, int x, int y, int z, BlockState state);

    IllegalArgumentException rejectValue(@Nullable Object value) {
        return new IllegalArgumentException(
                "Block property '" + name
                        + "' doesn't have the value "
                        + value
                        + " (expected "
                        + describeValues()
                        + ")");
    }

    String describeValues() {
        return isUnlisted() ? "a value" : "one of " + values;
    }

    @Override
    public String toString() {
        return name;
    }
}
