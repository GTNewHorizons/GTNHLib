package com.gtnewhorizon.gtnhlib.datastructs.palette;

import static com.gtnewhorizon.gtnhlib.datastructs.palette.TestArrays.readValues;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.Objects;
import java.util.Random;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

/** Checks that {@link PalettizedArrayCodec} reads back the values it writes, and rejects damaged input. */
class PalettizedArrayCodecTest {

    private static final int SMALL_SIZE = 16;
    private static final int COLUMN_SIZE = 256;
    private static final int SECTION_SIZE = 4096;
    // `PaletteValueCodec.PLAIN` writes a value as one VarInt
    private static final int MAX_PLAIN_VALUE_BYTES = 5;
    private static final long SEED = 1;

    /** Returns each value pool at the size of a small array, of a column's biomes, and of a section's blocks. */
    static Stream<Arguments> arrayCases() {
        final int SMALL_MAX_VALUE = 1 << 12;
        return TestArrays.createValuePools(SMALL_MAX_VALUE, Integer.MAX_VALUE).flatMap(
                pool -> Stream.of(SMALL_SIZE, COLUMN_SIZE, SECTION_SIZE)
                        .map(size -> Arguments.of(size, pool.get()[0], pool.get()[1])));
    }

    /** Returns each array case in each {@link Form}. */
    static Stream<Arguments> roundTripCases() {
        return arrayCases().flatMap(
                arrayCase -> Stream.of(Form.values())
                        .map(form -> Arguments.of(arrayCase.get()[0], arrayCase.get()[1], arrayCase.get()[2], form)));
    }

    @ParameterizedTest
    @MethodSource("roundTripCases")
    void readBackHasTheValuesWritten(int size, int distinctValues, int maxValue, Form form) {
        PalettizedArray<Integer> array = createArray(size, distinctValues, maxValue);

        PalettizedArray<Integer> read = form.writeAndRead(array, size);

        assertSameValues(array, read, size);
    }

    /** A palette index takes 32 bits when the array has more than 65,536 distinct values. */
    @ParameterizedTest
    @EnumSource(Form.class)
    void readBackHasTheValuesOfAPalettePast16BitIndices(Form form) {
        final int DISTINCT_VALUES = (1 << 16) + 1;
        int[] values = new int[DISTINCT_VALUES];
        Arrays.setAll(values, i -> i);
        PalettizedArray<Integer> array = PalettizedArray.copyOf(values, Integer::valueOf);

        assertSameValues(array, form.writeAndRead(array, DISTINCT_VALUES), DISTINCT_VALUES);
    }

    /** Returns the ints of an array with a palette of 17 values, in each damaged form that a read rejects. */
    static Stream<int[]> damagedInts() {
        final int SIZE_INDEX = 0;
        final int BITS_INDEX = 1;
        final int PALETTE_LENGTH_INDEX = 2;
        final int FIRST_VALUE_INDEX = 3;
        int[] valid = PalettizedArrayCodec.writeInts(createArray(SECTION_SIZE, 17, 1 << 12));
        int[] otherSize = valid.clone();
        otherSize[SIZE_INDEX] = COLUMN_SIZE;
        int[] oddBits = valid.clone();
        oddBits[BITS_INDEX] = 3;
        int[] emptyPalette = valid.clone();
        emptyPalette[PALETTE_LENGTH_INDEX] = 0;
        int[] negativeValue = valid.clone();
        negativeValue[FIRST_VALUE_INDEX] = -1;
        return Stream.of(
                Arrays.copyOf(valid, valid.length - 1),
                otherSize,
                oddBits,
                emptyPalette,
                negativeValue,
                new int[0]);
    }

    @ParameterizedTest
    @MethodSource("damagedInts")
    void readRejectsDamagedInts(int[] damagedInts) {
        assertThrows(
                IllegalArgumentException.class,
                () -> PalettizedArrayCodec.readInts(damagedInts, SECTION_SIZE, null));
    }

    /** A packet cut short at any length is rejected. */
    @Test
    void readRejectsCutOffPacket() {
        PalettizedArray<Integer> array = createArray(SECTION_SIZE, 17, 1 << 12);
        ByteBuffer written = ByteBuffer
                .allocate(PalettizedArrayCodec.countMaxPacketBytes(SECTION_SIZE, MAX_PLAIN_VALUE_BYTES));
        PalettizedArrayCodec.writePacket(array, written);

        for (int cut = 0; cut < written.position(); cut++) {
            ByteBuffer buffer = ByteBuffer.wrap(written.array(), 0, cut);
            assertThrows(
                    IllegalArgumentException.class,
                    () -> PalettizedArrayCodec.readPacket(buffer, SECTION_SIZE, null));
        }
    }

    /**
     * Returns an array whose entries take values of a pool of {@link TestArrays#pickDistinct} at random. The initial
     * value can stay in the palette after every entry is overwritten, so a small array can have more palette values
     * than entries.
     */
    private static PalettizedArray<Integer> createArray(int size, int distinctValues, int maxValue) {
        Random random = new Random(SEED + Objects.hash(size, distinctValues, maxValue));
        int[] pool = TestArrays.pickDistinct(random, distinctValues, maxValue);
        PalettizedArray<Integer> array = new PalettizedArray<>(size, 0, Integer::valueOf);
        for (int i = 0; i < size; i++) {
            array = array.set(i, pool[random.nextInt(pool.length)]);
        }
        return array;
    }

    private static void assertSameValues(PalettizedArray<Integer> expected, PalettizedArray<Integer> actual, int size) {
        assertArrayEquals(readValues(expected, size), readValues(actual, size));
        for (int i = 0; i < size; i++) {
            assertEquals(expected.getObject(i), actual.getObject(i));
        }
    }

    /** The forms that {@link PalettizedArrayCodec} writes: NBT ints, and a packet in each byte order. */
    enum Form {

        INTS {

            @Override
            PalettizedArray<Integer> writeAndRead(PalettizedArray<Integer> array, int size) {
                int[] ints = PalettizedArrayCodec.writeInts(array);
                return PalettizedArrayCodec.readInts(ints, size, Integer::valueOf);
            }
        },
        BIG_ENDIAN_PACKET {

            @Override
            PalettizedArray<Integer> writeAndRead(PalettizedArray<Integer> array, int size) {
                return writeAndReadPacket(array, size, ByteOrder.BIG_ENDIAN);
            }
        },
        LITTLE_ENDIAN_PACKET {

            @Override
            PalettizedArray<Integer> writeAndRead(PalettizedArray<Integer> array, int size) {
                return writeAndReadPacket(array, size, ByteOrder.LITTLE_ENDIAN);
            }
        };

        abstract PalettizedArray<Integer> writeAndRead(PalettizedArray<Integer> array, int size);

        /** Returns the array read back from a packet, and checks that the read ends where the write ended. */
        private static PalettizedArray<Integer> writeAndReadPacket(PalettizedArray<Integer> array, int size,
                ByteOrder order) {
            ByteBuffer buffer = ByteBuffer
                    .allocate(PalettizedArrayCodec.countMaxPacketBytes(size, MAX_PLAIN_VALUE_BYTES)).order(order);
            PalettizedArrayCodec.writePacket(array, buffer);
            int position = buffer.position();
            buffer.flip();
            PalettizedArray<Integer> read = PalettizedArrayCodec.readPacket(buffer, size, Integer::valueOf);
            assertEquals(position, buffer.position());
            return read;
        }
    }
}
