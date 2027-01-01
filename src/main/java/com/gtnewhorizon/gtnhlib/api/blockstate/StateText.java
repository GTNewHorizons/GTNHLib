package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Writes and reads the {@code name=value} list in the text of a {@link BlockState} or a {@link ContextualState}. */
final class StateText {

    private StateText() {}

    private static final Pattern SPECIAL_CHARACTER = Pattern.compile("[\\\\,]");

    static <T> String formatEntry(BlockProperty<T> property, T value) {
        String valueName = SPECIAL_CHARACTER.matcher(property.getValueName(value)).replaceAll("\\\\$0");
        return property.getName() + "=" + valueName;
    }

    // matches:
    // `north=true`
    // `text=one\, two`
    private static final Pattern ENTRY = Pattern
            .compile("([a-z0-9_]+)=([^\\\\,]*+(?:\\\\.[^\\\\,]*+)*+)", Pattern.DOTALL);
    private static final Pattern ESCAPED_CHARACTER = Pattern.compile("\\\\(.)", Pattern.DOTALL);

    /**
     * Returns the value of each property in {@code entries}, in the order of {@code properties}. Entries of other
     * properties are ignored.
     *
     * @throws IllegalArgumentException if a property has no entry, or an entry has a value that the property can't read
     */
    static Object[] parseValues(List<? extends BlockProperty<?>> properties, String entries) {
        Map<String, String> valueNames = new HashMap<>();
        Matcher entry = ENTRY.matcher(entries);
        while (entry.find()) {
            valueNames.put(entry.group(1), ESCAPED_CHARACTER.matcher(entry.group(2)).replaceAll("$1"));
        }

        Object[] values = new Object[properties.size()];
        for (int i = 0; i < values.length; i++) {
            BlockProperty<?> property = properties.get(i);
            String valueName = valueNames.get(property.getName());
            Object value = valueName != null ? property.findValue(valueName) : null;
            if (value == null) {
                throw new IllegalArgumentException(
                        "Block property '" + property
                                + "' can't read the value "
                                + valueName
                                + " from ["
                                + entries
                                + "] (expected "
                                + property.describeValues()
                                + ")");
            }
            values[i] = value;
        }
        return values;
    }

    /** @throws IllegalArgumentException if {@code stateText} isn't the text of {@code parsedState} */
    static void checkText(String stateText, Object parsedState) {
        if (!parsedState.toString().equals(stateText)) {
            throw new IllegalArgumentException("Block state text '" + stateText + "' (expected '" + parsedState + "')");
        }
    }
}
