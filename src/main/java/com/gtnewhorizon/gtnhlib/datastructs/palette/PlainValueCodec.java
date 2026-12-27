package com.gtnewhorizon.gtnhlib.datastructs.palette;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** Writes each palette value as one int, the value itself. */
enum PlainValueCodec implements PaletteValueCodec {

    INSTANCE;

    @Override
    public void writeValue(int value, IntConsumer output) {
        output.accept(value);
    }

    @Override
    public int readValue(IntSupplier input) {
        int value = input.getAsInt();
        if (value < 0) {
            throw new IllegalArgumentException("Palette value " + value + " (expected 0 or more)");
        }
        return value;
    }
}
