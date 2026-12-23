package com.gtnewhorizon.gtnhlib.datastructs.palette;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * Writes each palette value as ints for {@link PalettizedArrayCodec}, and reads the value back. {@link #PLAIN} writes
 * each value as it is, and the codec's methods without a value codec use {@link #PLAIN}. A caller whose values mean
 * something only to the writer, such as IDs numbered per session, implements this interface to write what each value
 * stands for. {@link #readValue} reads the ints that {@link #writeValue} wrote, in the same order.
 */
public interface PaletteValueCodec {

    PaletteValueCodec PLAIN = PlainValueCodec.INSTANCE;

    void writeValue(int value, IntConsumer output);

    /** @throws IllegalArgumentException if the ints aren't a valid value */
    int readValue(IntSupplier input);
}
