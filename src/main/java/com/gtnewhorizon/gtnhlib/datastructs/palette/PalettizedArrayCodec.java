package com.gtnewhorizon.gtnhlib.datastructs.palette;

import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;

import javax.annotation.Nullable;

/**
 * Writes a {@link PalettizedArray} as an int array for NBT or as bytes for a packet, and reads it back. The int array
 * has these parts in order:
 *
 * <pre>
 *     layout version     {@link #LAYOUT_VERSION}
 *     size               the number of entries
 *     bits               0, 1, 2, 4 or 8, or 16 past 256 palette values
 *     palette            length, then the ints of each value
 *     words              two ints per long word, low half first
 * </pre>
 *
 * A packet has the same parts without the version. In a packet, the bits are a byte, the size, the palette length and
 * the ints of each value are VarInts, and the words are ints. An array of more than 256 values is written as a palette
 * of its distinct values with 16-bit indices. A read returns an index past the palette as the value 0. A packet's words
 * follow the buffer's byte order, so the reading buffer needs the same order.
 */
public final class PalettizedArrayCodec {

    public static final int LAYOUT_VERSION = 1;

    private static final int MAX_PALETTE_SIZE = 256;
    private static final int PACKED_INDEX_BITS = 16;
    private static final int MAX_VAR_INT_BYTES = 5;

    private PalettizedArrayCodec() {}

    public static int[] writeInts(PalettizedArray<?> array) {
        return writeInts(array, PaletteValueCodec.PLAIN);
    }

    public static int[] writeInts(PalettizedArray<?> array, PaletteValueCodec valueCodec) {
        final int HEADER_INTS = 4;
        PackedValues packed = PackedValues.pack(array);
        int[] words = packed.indices.copyWordHalves();
        IntWriter writer = new IntWriter(HEADER_INTS + packed.palette.length + words.length);
        writer.accept(LAYOUT_VERSION);
        writer.accept(packed.indices.getSize());
        writer.accept(packed.indices.getBits());
        writer.accept(packed.palette.length);
        for (int value : packed.palette) {
            valueCodec.writeValue(value, writer);
        }
        for (int word : words) {
            writer.accept(word);
        }
        return writer.toArray();
    }

    /** @throws IllegalArgumentException if the ints are damaged, of another layout version, or of another size */
    public static <T> PalettizedArray<T> readInts(int[] ints, int expectedSize, @Nullable IntFunction<T> resolver) {
        return readInts(ints, expectedSize, PaletteValueCodec.PLAIN, resolver);
    }

    /** @throws IllegalArgumentException if the ints are damaged, of another layout version, or of another size */
    public static <T> PalettizedArray<T> readInts(int[] ints, int expectedSize, PaletteValueCodec valueCodec,
            @Nullable IntFunction<T> resolver) {
        IntReader reader = new IntReader(ints);
        int version = reader.next();
        if (version != LAYOUT_VERSION) {
            throw new IllegalArgumentException("Layout version " + version + " (expected " + LAYOUT_VERSION + ")");
        }
        checkSize(reader.next(), expectedSize);
        int bits = reader.next();
        int[] palette = new int[checkPaletteLength(reader.next(), expectedSize)];
        for (int i = 0; i < palette.length; i++) {
            palette[i] = valueCodec.readValue(reader::next);
        }
        int[] words = reader.next(countWordHalves(expectedSize, bits));
        return unpack(expectedSize, bits, palette, words, resolver);
    }

    public static void writePacket(PalettizedArray<?> array, ByteBuffer buffer) {
        writePacket(array, PaletteValueCodec.PLAIN, buffer);
    }

    public static void writePacket(PalettizedArray<?> array, PaletteValueCodec valueCodec, ByteBuffer buffer) {
        PackedValues packed = PackedValues.pack(array);
        writeVarInt(packed.indices.getSize(), buffer);
        buffer.put((byte) packed.indices.getBits());
        writeVarInt(packed.palette.length, buffer);
        IntConsumer output = valueInt -> writeVarInt(valueInt, buffer);
        for (int value : packed.palette) {
            valueCodec.writeValue(value, output);
        }
        packed.indices.putWordHalves(buffer);
    }

    /** @throws IllegalArgumentException if the bytes are damaged or of another size */
    public static <T> PalettizedArray<T> readPacket(ByteBuffer buffer, int expectedSize,
            @Nullable IntFunction<T> resolver) {
        return readPacket(buffer, expectedSize, PaletteValueCodec.PLAIN, resolver);
    }

    /** @throws IllegalArgumentException if the bytes are damaged, end early, or are of another size */
    public static <T> PalettizedArray<T> readPacket(ByteBuffer buffer, int expectedSize, PaletteValueCodec valueCodec,
            @Nullable IntFunction<T> resolver) {
        try {
            checkSize(readVarInt(buffer), expectedSize);
            int bits = buffer.get();
            int[] palette = new int[checkPaletteLength(readVarInt(buffer), expectedSize)];
            IntSupplier input = () -> readVarInt(buffer);
            for (int i = 0; i < palette.length; i++) {
                palette[i] = valueCodec.readValue(input);
            }
            int[] halves = new int[countWordHalves(expectedSize, bits)];
            buffer.asIntBuffer().get(halves);
            buffer.position(buffer.position() + halves.length * Integer.BYTES);
            return unpack(expectedSize, bits, palette, halves, resolver);
        } catch (BufferUnderflowException exception) {
            throw new IllegalArgumentException(
                    "A packet that ends early (expected the parts of the layout to fit in the buffer)",
                    exception);
        }
    }

    /**
     * Returns the most bytes that {@link #writePacket} writes for an array of {@code size} entries.
     *
     * @param maxValueBytes the most bytes of one palette value. {@link #writePacket} writes each int of a value as a
     *                      VarInt
     */
    public static int countMaxPacketBytes(int size, int maxValueBytes) {
        // the bits byte, the size and palette length VarInts, a value per entry, and indices at their widest
        return 1 + 2 * MAX_VAR_INT_BYTES
                + size * maxValueBytes
                + PalettizedArray.countWords(size, PACKED_INDEX_BITS) * Long.BYTES;
    }

    /** @throws IllegalArgumentException if {@code size} isn't {@code expectedSize} */
    private static void checkSize(int size, int expectedSize) {
        if (size != expectedSize) {
            throw new IllegalArgumentException("Size " + size + " (expected " + expectedSize + ")");
        }
    }

    /** @throws IllegalArgumentException if {@code length} is out of range */
    private static int checkPaletteLength(int length, int size) {
        if (length < 1 || length > size) {
            throw new IllegalArgumentException("Palette length " + length + " (expected 1 to " + size + ")");
        }
        return length;
    }

    /** @throws IllegalArgumentException if {@code bits} is negative or over 32 */
    private static int countWordHalves(int size, int bits) {
        if (bits < 0 || bits > Integer.SIZE) {
            throw new IllegalArgumentException("Bits " + bits + " (expected 0 to 32)");
        }
        return bits == 0 ? 0 : 2 * PalettizedArray.countWords(size, bits);
    }

    /** @throws IllegalArgumentException if the bits don't fit the palette length */
    private static <T> PalettizedArray<T> unpack(int size, int bits, int[] palette, int[] wordHalves,
            @Nullable IntFunction<T> resolver) {
        if (palette.length <= MAX_PALETTE_SIZE) {
            return PalettizedArray.restore(size, bits, palette, wordHalves, resolver);
        }
        if (bits != PACKED_INDEX_BITS) {
            throw new IllegalArgumentException(
                    "Bits " + bits
                            + " with "
                            + palette.length
                            + " palette values (expected "
                            + PACKED_INDEX_BITS
                            + " bits past "
                            + MAX_PALETTE_SIZE
                            + " values)");
        }
        int[] values = new int[size];
        PalettizedArray.restore(size, bits, null, wordHalves, null).copyValues(values);
        for (int i = 0; i < values.length; i++) {
            values[i] = values[i] < palette.length ? palette[values[i]] : 0;
        }
        return PalettizedArray.copyOf(values, resolver);
    }

    private static void writeVarInt(int value, ByteBuffer buffer) {
        while ((value & ~0x7F) != 0) {
            buffer.put((byte) (value & 0x7F | 0x80));
            value >>>= 7;
        }
        buffer.put((byte) value);
    }

    private static int readVarInt(ByteBuffer buffer) {
        final int MAX_SHIFT = 7 * (MAX_VAR_INT_BYTES - 1);
        int value = 0;
        for (int shift = 0;; shift += 7) {
            byte part = buffer.get();
            value |= (part & 0x7F) << shift;
            if ((part & 0x80) == 0) {
                return value;
            }
            if (shift >= MAX_SHIFT) {
                throw new IllegalArgumentException(
                        "A VarInt longer than " + MAX_VAR_INT_BYTES
                                + " bytes (expected at most "
                                + MAX_VAR_INT_BYTES
                                + ")");
            }
        }
    }

    /**
     * {@code PackedValues} has a palette of an array's distinct values and the palette index of each entry. Past 256
     * values, the indices take 16 bits.
     */
    private static final class PackedValues {

        final int[] palette;
        // the palette index of each entry
        final PalettizedArray<?> indices;

        private PackedValues(int[] palette, PalettizedArray<?> indices) {
            this.palette = palette;
            this.indices = indices;
        }

        static PackedValues pack(PalettizedArray<?> array) {
            int[] palette = array.copyPalette();
            if (palette != null) {
                return new PackedValues(palette, array);
            }
            int[] values = new int[array.getSize()];
            array.copyValues(values);
            // an array whose words store the values themselves can have 256 or fewer distinct values again
            PalettizedArray<?> packed = PalettizedArray.copyOf(values, null);
            palette = packed.copyPalette();
            if (palette != null) {
                return new PackedValues(palette, packed);
            }
            Map<Integer, Integer> indices = new HashMap<>();
            int[] distinct = new int[values.length];
            for (int i = 0; i < values.length; i++) {
                Integer index = indices.get(values[i]);
                if (index == null) {
                    index = indices.size();
                    indices.put(values[i], index);
                    distinct[index] = values[i];
                }
                values[i] = index;
            }
            return new PackedValues(Arrays.copyOf(distinct, indices.size()), PalettizedArray.copyOf(values, null));
        }
    }

    /** Appends ints to an array that grows as needed. */
    private static final class IntWriter implements IntConsumer {

        private int[] ints;
        private int size;

        IntWriter(int initialCapacity) {
            ints = new int[initialCapacity];
        }

        @Override
        public void accept(int value) {
            if (size == ints.length) {
                ints = Arrays.copyOf(ints, Math.max(1, size * 2));
            }
            ints[size++] = value;
        }

        int[] toArray() {
            return Arrays.copyOf(ints, size);
        }
    }

    /** Reads the ints of an int array in order, and rejects a read past the end. */
    private static final class IntReader {

        private final int[] ints;
        private int position;

        IntReader(int[] ints) {
            this.ints = ints;
        }

        /** @throws IllegalArgumentException if the read reaches past the end */
        int next() {
            if (position == ints.length) {
                throw rejectRead(1);
            }
            return ints[position++];
        }

        /** @throws IllegalArgumentException if {@code count} is negative or reaches past the end */
        int[] next(int count) {
            if (count < 0 || count > ints.length - position) {
                throw rejectRead(count);
            }
            int[] read = new int[count];
            System.arraycopy(ints, position, read, 0, count);
            position += count;
            return read;
        }

        private IllegalArgumentException rejectRead(int count) {
            return new IllegalArgumentException(
                    "A read of " + count
                            + " ints at "
                            + position
                            + " of "
                            + ints.length
                            + " (expected the parts of the layout to fit in the array)");
        }
    }
}
