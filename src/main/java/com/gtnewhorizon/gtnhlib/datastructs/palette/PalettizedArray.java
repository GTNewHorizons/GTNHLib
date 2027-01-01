package com.gtnewhorizon.gtnhlib.datastructs.palette;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.function.IntFunction;
import java.util.function.ObjIntConsumer;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import org.jetbrains.annotations.ApiStatus;

/**
 * Stores a fixed number of int values as a palette of the distinct values and the palette index of each entry. An index
 * takes 0, 1, 2, 4 or 8 bits. Adding values widens the indices, and {@link #narrow} returns a copy at the fewest bits.
 * Past 256 values, an array has no palette and stores each value in the fewest bits that hold the largest value,
 * rounded up to a power of 2.
 *
 * <p>
 * The constructor and {@link #copyOf} take an optional {@code resolver}. The resolver maps a value to the object that
 * {@link #getObject} returns for it. When the array has 256 values or fewer, it calls the resolver once for each value
 * in the palette, and stores the objects with the palette. Past 256 values, {@link #getObject} calls the resolver each
 * time.
 *
 * <p>
 * {@link #set} returns a copy when the array doesn't have room for a value. Call set() from one thread at a time, and
 * publish the array that set() returns through a volatile field or a lock. Other threads may read this array, or an
 * array that set() replaced, without a lock. A read during a set() that adds a palette value can return 0, or the
 * object of 0, in place of the new value.
 */
public final class PalettizedArray<T> {

    private static final int MAX_PALETTE_SIZE = 256;
    private static final int MAX_LINEAR_PALETTE_SIZE = 16;

    // the factories fill the words after the constructor returns, so the final fields don't publish the words to other
    // threads
    private final int size;
    private final int bits;
    private final int valuesPerWord;
    // bits is a power of 2, so the word of an entry is index >>> wordShift, and the entry's shift in the word is
    // (index & indexMask) << bitsShift
    private final int wordShift;
    private final int indexMask;
    private final int bitsShift;
    private final int mask;
    private final long[] words;
    // null for an array without a palette
    @Nullable
    private final int[] palette;
    @Nullable
    private final IntFunction<T> resolver;
    // the resolver's object of each palette value, which only the writer fills. Null without a resolver or a palette
    @Nullable
    private final Object[] objects;
    private int paletteSize;
    @Nullable
    private PaletteIndex paletteIndex;
    // true while a restored array can have an entry whose index is past the palette. A damaged save can have such an
    // entry, and the entry reads as the value 0
    private boolean uncheckedPadding;

    /** @throws IllegalArgumentException if {@code size} is less than 1 or {@code initialValue} is negative */
    public PalettizedArray(int size, int initialValue, @Nullable IntFunction<T> resolver) {
        this(checkSize(size), 0, new int[] { checkInitialValue(initialValue) }, 1, resolver);
    }

    /** @throws IllegalArgumentException if a value is negative, or {@code values} is empty */
    public static <T> PalettizedArray<T> copyOf(int[] values, @Nullable IntFunction<T> resolver) {
        checkSize(values.length);
        PalettizedArray<T> collector = new PalettizedArray<>(0, Byte.SIZE, new int[MAX_PALETTE_SIZE], 0, null);
        boolean direct = false;
        int allBits = 0;
        int previous = -1;
        for (int value : values) {
            allBits |= value;
            if (value != previous && !direct) {
                direct = collector.findOrAdd(value) < 0;
                previous = value;
            }
        }
        if (allBits < 0) {
            throw new IllegalArgumentException("A negative value among " + values.length + " (expected 0 or more)");
        }
        if (direct) {
            return packValues(values, countBitsToHold(allBits), null, 0, resolver);
        }
        int paletteSize = collector.paletteSize;
        int bits = paletteSize == 1 ? 0 : countBitsToHold(paletteSize - 1);
        return packValues(values, bits, Arrays.copyOf(collector.palette, 1 << bits), paletteSize, resolver);
    }

    /**
     * Returns an array from the parts that {@link #getBits}, {@link #copyPalette} and {@link #copyWordHalves} give. An
     * index past the palette reads as 0, and a missing word as all 0.
     *
     * @param palette null for an array without a palette
     * @throws IllegalArgumentException if {@code bits} isn't 0, 1, 2, 4, 8, 16 or 32, the palette doesn't fit in
     *                                  {@code bits}, or {@code size} is less than 1
     */
    static <T> PalettizedArray<T> restore(int size, int bits, @Nullable int[] palette, int[] wordHalves,
            @Nullable IntFunction<T> resolver) {
        checkSize(size);
        boolean validBits = bits == 0 || (bits <= Integer.SIZE && Integer.bitCount(bits) == 1);
        boolean validPalette = palette == null ? bits >= 1
                : bits <= Byte.SIZE && palette.length >= 1 && palette.length <= 1 << bits;
        if (!(validBits && validPalette)) {
            throw new IllegalArgumentException(
                    "Bits " + bits
                            + " with "
                            + (palette == null ? "no palette" : palette.length + " palette values")
                            + " (expected 0, 1, 2, 4, 8, 16 or 32 bits, and a palette of 1 to 2^bits values up to 8 bits)");
        }
        int[] fullPalette = palette == null ? null : Arrays.copyOf(palette, 1 << bits);
        return unpackWordHalves(size, bits, fullPalette, palette == null ? 0 : palette.length, resolver, wordHalves);
    }

    private PalettizedArray(int size, int bits, @Nullable int[] palette, int paletteSize,
            @Nullable IntFunction<T> resolver) {
        this.size = size;
        this.bits = bits;
        this.valuesPerWord = countValuesPerWord(size, bits);
        this.wordShift = bits == 0 ? Integer.SIZE - 1 : Integer.numberOfTrailingZeros(valuesPerWord);
        this.indexMask = bits == 0 ? 0 : valuesPerWord - 1;
        this.bitsShift = bits == 0 ? 0 : Integer.numberOfTrailingZeros(bits);
        this.mask = (int) ((1L << bits) - 1);
        this.words = new long[countWords(size, bits)];
        this.palette = palette;
        this.paletteSize = paletteSize;
        this.resolver = resolver;
        this.objects = resolver != null && palette != null ? new Object[palette.length] : null;
        for (int i = 0; objects != null && i < paletteSize; i++) {
            objects[i] = resolver.apply(palette[i]);
        }
    }

    // packs the values in index order, one word at a time
    private static <T> PalettizedArray<T> packValues(int[] values, int bits, @Nullable int[] palette, int paletteSize,
            @Nullable IntFunction<T> resolver) {
        PalettizedArray<T> array = new PalettizedArray<>(values.length, bits, palette, paletteSize, resolver);
        int value = -1;
        int stored = 0;
        int entry = 0;
        for (int word = 0; word < array.words.length; word++) {
            long packed = 0;
            int end = Math.min(entry + array.valuesPerWord, array.size);
            for (int shift = 0; entry < end; entry++, shift += bits) {
                if (values[entry] != value) {
                    value = values[entry];
                    stored = array.findOrAdd(value);
                }
                packed |= (long) stored << shift;
            }
            array.words[word] = packed;
        }
        return array;
    }

    // each word is two ints, low half first
    private static <T> PalettizedArray<T> unpackWordHalves(int size, int bits, @Nullable int[] palette, int paletteSize,
            @Nullable IntFunction<T> resolver, int[] wordHalves) {
        PalettizedArray<T> array = new PalettizedArray<>(size, bits, palette, paletteSize, resolver);
        for (int word = 0; word < array.words.length && 2 * word + 1 < wordHalves.length; word++) {
            array.words[word] = wordHalves[2 * word] & 0xFFFFFFFFL | (long) wordHalves[2 * word + 1] << Integer.SIZE;
        }
        // a size that isn't a multiple of the entries per word leaves unused fields in the last word, and damaged input
        // can have bits set there. countEntriesWithIndex() expects index 0 in those fields
        int lastWord = array.words.length - 1;
        int lastWordBits = array.countEntriesOfWord(lastWord) * bits;
        if (bits > 0 && lastWordBits < Long.SIZE) {
            array.words[lastWord] &= (1L << lastWordBits) - 1;
        }
        array.uncheckedPadding = palette != null && paletteSize < palette.length;
        return array;
    }

    private static int checkSize(int size) {
        if (size < 1) {
            throw new IllegalArgumentException("Size " + size + " (expected 1 or more)");
        }
        return size;
    }

    private static int checkInitialValue(int initialValue) {
        if (initialValue < 0) {
            throw new IllegalArgumentException("Initial value " + initialValue + " (expected 0 or more)");
        }
        return initialValue;
    }

    public int get(int index) {
        int stored = readStored(index);
        return palette == null ? stored : palette[stored];
    }

    /**
     * Returns the resolver's object of the value at {@code index}.
     *
     * @throws IllegalStateException if the array has no resolver
     */
    @Nullable
    @SuppressWarnings("unchecked")
    public T getObject(int index) {
        int stored = readStored(index);
        if (objects != null) {
            T object = (T) objects[stored];
            // a reader on another thread can see an index before the writer fills the index's object
            return object != null ? object : resolver.apply(palette[stored]);
        }
        if (resolver == null) {
            throw rejectMissingResolver();
        }
        return resolver.apply(palette == null ? stored : palette[stored]);
    }

    /**
     * Returns the resolver's object of the palette value at {@code paletteIndex}.
     *
     * @throws IllegalStateException    if the array has no resolver or no palette
     * @throws IllegalArgumentException if {@code paletteIndex} is negative or isn't below {@link #getPaletteSize}
     */
    @Nullable
    @SuppressWarnings("unchecked")
    public T getPaletteObject(int paletteIndex) {
        if (resolver == null) {
            throw rejectMissingResolver();
        }
        if (palette == null) {
            throw rejectDirectValues();
        }
        if (paletteIndex < 0 || paletteIndex >= paletteSize) {
            throw new IllegalArgumentException(
                    "Palette index " + paletteIndex + " (expected 0 to " + (paletteSize - 1) + ")");
        }
        T object = objects != null ? (T) objects[paletteIndex] : null;
        return object != null ? object : resolver.apply(palette[paletteIndex]);
    }

    /**
     * Sets the entry at {@code index} to {@code value}. Returns this array, or a copy with the change when this array
     * doesn't have room for {@code value}.
     *
     * @throws IllegalArgumentException if {@code value} is negative
     */
    public PalettizedArray<T> set(int index, int value) {
        if (value < 0) {
            throw new IllegalArgumentException("Value " + value + " at index " + index + " (expected 0 or more)");
        }
        int stored = findOrAdd(value);
        if (stored >= 0) {
            // a single-value array has nothing to write
            if (bits != 0) {
                setStored(index, stored);
            }
            return this;
        }
        PalettizedArray<T> resized = resizeFor(value);
        resized.setStored(index, resized.findOrAdd(value));
        return resized;
    }

    public PalettizedArray<T> copy() {
        PalettizedArray<T> copy = new PalettizedArray<>(
                size,
                bits,
                palette == null ? null : palette.clone(),
                paletteSize,
                resolver);
        System.arraycopy(words, 0, copy.words, 0, words.length);
        copy.uncheckedPadding = uncheckedPadding;
        return copy;
    }

    /**
     * Returns a copy at the fewest bits without unused palette values, or this array when it has the fewest bits. An
     * array without a palette gets one again when 256 or fewer distinct values remain. Frees the hash table that
     * {@link #set} finds a palette value with, and the next {@link #set} builds the hash table again.
     */
    public PalettizedArray<T> narrow() {
        paletteIndex = null;
        if (palette == null) {
            int[] values = new int[size];
            copyValues(values);
            PalettizedArray<T> packed = copyOf(values, resolver);
            return packed.bits < bits ? packed : this;
        }
        if (bits == 0) {
            return this;
        }
        boolean[] used = new boolean[palette.length];
        markUsed(used);
        int[] remap = new int[palette.length];
        int[] usedValues = new int[paletteSize];
        int usedSize = 0;
        for (int i = 0; i < used.length; i++) {
            if (!used[i]) {
                continue;
            }
            if (i >= paletteSize) {
                return this;
            }
            remap[i] = usedSize;
            usedValues[usedSize++] = palette[i];
        }
        int narrowBits = usedSize == 1 ? 0 : countBitsToHold(usedSize - 1);
        if (narrowBits == bits) {
            return this;
        }
        int[] narrowPalette = Arrays.copyOf(usedValues, 1 << narrowBits);
        return copyNarrower(narrowBits, narrowPalette, usedSize, remap);
    }

    // sets `used[i]` for each index `i` that an entry has
    private void markUsed(boolean[] used) {
        // when the array has the fewest bits, narrow() returns the array once every palette index is found. Otherwise
        // narrow() needs every index, because a damaged index past the palette keeps the array as it is
        boolean hasFewestBits = paletteSize > 1 && countBitsToHold(paletteSize - 1) == bits;
        int usedSize = 0;
        long previous = ~words[0];
        for (int i = 0; i < words.length; i++) {
            long word = words[i];
            // a section of terrain has many equal words in a row
            if (word == previous) {
                continue;
            }
            previous = word;
            for (int entries = countEntriesOfWord(i); entries > 0; entries--, word >>>= bits) {
                int stored = (int) word & mask;
                if (!used[stored]) {
                    used[stored] = true;
                    usedSize++;
                }
            }
            if (hasFewestBits && usedSize == paletteSize) {
                return;
            }
        }
    }

    // copies the entries into the same number of bits or fewer, one word at a time
    private PalettizedArray<T> copyNarrower(int targetBits, int[] targetPalette, int targetPaletteSize, int[] remap) {
        PalettizedArray<T> copy = new PalettizedArray<>(size, targetBits, targetPalette, targetPaletteSize, resolver);
        if (targetBits == 0) {
            return copy;
        }
        int wordsPerCopiedWord = bits / targetBits;
        int copiedWordBits = valuesPerWord * targetBits;
        long previous = 0;
        long packed = 0;
        for (int i = 0; i < words.length; i++) {
            long word = words[i];
            int entries = countEntriesOfWord(i);
            // countEntriesWithIndex() expects index 0 in the unused fields of the last word
            if (i == 0 || word != previous || entries < valuesPerWord) {
                previous = word;
                packed = 0;
                for (int shift = 0; entries > 0; entries--, word >>>= bits, shift += targetBits) {
                    packed |= (long) remap[(int) word & mask] << shift;
                }
            }
            copy.words[i / wordsPerCopiedWord] |= packed << i % wordsPerCopiedWord * copiedWordBits;
        }
        return copy;
    }

    private int countEntriesOfWord(int word) {
        return Math.min(valuesPerWord, size - word * valuesPerWord);
    }

    /** Copies the values into {@code target}, which needs at least as many entries as the array. */
    public void copyValues(int[] target) {
        int entry = 0;
        for (long word : words) {
            int end = Math.min(entry + valuesPerWord, size);
            for (int shift = 0; entry < end; entry++, shift += bits) {
                int stored = (int) (word >>> shift) & mask;
                target[entry] = palette == null ? stored : palette[stored];
            }
        }
    }

    int getSize() {
        return size;
    }

    int getBits() {
        return bits;
    }

    /** Returns the number of palette values, or 0 for an array without a palette. */
    public int getPaletteSize() {
        return palette == null ? 0 : paletteSize;
    }

    /** Returns the palette values in palette order, or null for an array without a palette. */
    @Nullable
    public int[] copyPalette() {
        return palette == null ? null : Arrays.copyOf(palette, paletteSize);
    }

    /** Returns the words as two ints each, low half first. A single-value array returns no words. */
    int[] copyWordHalves() {
        if (bits == 0) {
            return new int[0];
        }
        int[] halves = new int[2 * words.length];
        for (int word = 0; word < words.length; word++) {
            halves[2 * word] = (int) words[word];
            halves[2 * word + 1] = (int) (words[word] >>> Integer.SIZE);
        }
        return halves;
    }

    /** Puts the ints of {@link #copyWordHalves} into {@code buffer} in the byte order of {@code buffer}. */
    void putWordHalves(ByteBuffer buffer) {
        if (bits == 0) {
            return;
        }
        // putLong() into a big-endian buffer writes the high half first. Rotate the halves to put the low half first
        boolean bigEndian = buffer.order() == ByteOrder.BIG_ENDIAN;
        for (long word : words) {
            buffer.putLong(bigEndian ? Long.rotateLeft(word, Integer.SIZE) : word);
        }
    }

    /**
     * Returns the number of entries with palette index {@code paletteIndex}.
     *
     * @throws IllegalStateException if the array has no palette
     */
    public int countEntriesWithIndex(int paletteIndex) {
        if (palette == null) {
            throw rejectDirectValues();
        }
        if (bits == 0) {
            return paletteIndex == 0 ? size : 0;
        }
        // a word XOR copies of the index has a zero field at each entry with the index. The shifts fold the bits of
        // each field into the field's lowest bit, and Long.bitCount() counts the fields whose lowest bit stays 0
        long lowestBits = Long.divideUnsigned(-1L, mask);
        long pattern = paletteIndex * lowestBits;
        int count = 0;
        for (long word : words) {
            long differences = word ^ pattern;
            if (bits >= 2) {
                differences |= differences >>> 1;
            }
            if (bits >= 4) {
                differences |= differences >>> 2;
            }
            if (bits >= 8) {
                differences |= differences >>> 4;
            }
            count += Long.bitCount(~differences & lowestBits);
        }
        // the unused fields of the last word are index 0
        return paletteIndex == 0 ? count - (words.length * valuesPerWord - size) : count;
    }

    /**
     * Returns the number of entries with each palette index, by index, in one pass over the entries. An array read from
     * damaged input can have indices past the palette, and those indices get counts too.
     *
     * @throws IllegalStateException if the array has no palette
     */
    public int[] countEntriesPerIndex() {
        if (palette == null) {
            throw rejectDirectValues();
        }
        int[] counts = new int[palette.length];
        if (bits == 0) {
            counts[0] = size;
            return counts;
        }
        int next;
        for (int i = 0; i < words.length; i = next) {
            long word = words[i];
            int entries = countEntriesOfWord(i);
            // equal words have the same counts. The last word can have fewer entries
            next = i + 1;
            while (next < words.length && words[next] == word && countEntriesOfWord(next) == entries) {
                next++;
            }
            for (; entries > 0; entries--, word >>>= bits) {
                counts[(int) word & mask] += next - i;
            }
        }
        return counts;
    }

    /**
     * Runs {@code action} on the object and the index of each entry that matches, in index order. {@code matcher} can
     * run once for many entries with the same value, so its result must depend only on the object. Don't write into the
     * array in {@code action}.
     *
     * @throws IllegalStateException if the array has no resolver
     */
    public void forEachEntry(Predicate<? super T> matcher, ObjIntConsumer<? super T> action) {
        if (resolver == null) {
            throw rejectMissingResolver();
        }
        if (palette == null) {
            for (int i = 0; i < size; i++) {
                T object = getObject(i);
                if (matcher.test(object)) {
                    action.accept(object, i);
                }
            }
            return;
        }
        forEachPaletteEntry(matcher, action);
    }

    @SuppressWarnings("unchecked")
    private void forEachPaletteEntry(Predicate<? super T> matcher, ObjIntConsumer<? super T> action) {
        // another thread can write an entry during the last loop. Pass the object that `matcher` tested
        Object[] tested = new Object[palette.length];
        boolean[] matches = new boolean[palette.length];
        boolean hasMatch = false;
        int usedSize = paletteSize;
        boolean isZeroRejected = false;
        for (int i = 0; i < usedSize; i++) {
            T object = getPaletteObject(i);
            tested[i] = object;
            matches[i] = matcher.test(object);
            hasMatch |= matches[i];
            if (palette[i] == 0 && !matches[i]) {
                isZeroRejected = true;
            }
        }

        // An entry whose index is past the palette reads as the value 0. Test the indices that entries have, because a
        // resolver can reject 0, and a write during the last loop can put a new value at an unused index.
        if (uncheckedPadding && !isZeroRejected) {
            int[] counts = countEntriesPerIndex();
            for (int i = usedSize; i < counts.length; i++) {
                if (counts[i] > 0) {
                    T object = resolver.apply(palette[i]);
                    tested[i] = object;
                    matches[i] = matcher.test(object);
                    hasMatch |= matches[i];
                }
            }
        }
        if (!hasMatch) {
            return;
        }

        for (int i = 0; i < size; i++) {
            int stored = readStored(i);
            if (matches[stored]) {
                action.accept((T) tested[stored], i);
            }
        }
    }

    /**
     * Returns whether an entry has an index past the palette. An array read from damaged input can have such an entry,
     * and the entry reads as the value 0.
     *
     * @throws IllegalStateException if the array has no palette
     */
    @ApiStatus.Internal
    public boolean hasEntryPastPalette() {
        int[] counts = countEntriesPerIndex();
        for (int i = paletteSize; i < counts.length; i++) {
            if (counts[i] > 0) {
                return true;
            }
        }
        return false;
    }

    private static IllegalStateException rejectMissingResolver() {
        return new IllegalStateException("An array without a resolver (expected a resolver to return objects)");
    }

    private IllegalStateException rejectDirectValues() {
        return new IllegalStateException(
                "An array of " + bits + " bits without a palette (expected an array with a palette)");
    }

    /** Returns the number of words of {@code size} entries of {@code bits}. A 0-bit array has one word. */
    static int countWords(int size, int bits) {
        int valuesPerWord = countValuesPerWord(size, bits);
        return (size + valuesPerWord - 1) / valuesPerWord;
    }

    // a single-value array has 0 bits and one word that holds every entry, so a read of it doesn't branch
    private static int countValuesPerWord(int size, int bits) {
        return bits == 0 ? Math.max(size, 1) : Long.SIZE / bits;
    }

    private int readStored(int index) {
        return (int) (words[index >>> wordShift] >>> ((index & indexMask) << bitsShift)) & mask;
    }

    private void setStored(int index, int stored) {
        int word = index >>> wordShift;
        int shift = (index & indexMask) << bitsShift;
        words[word] = words[word] & ~((mask & 0xFFFFFFFFL) << shift) | (stored & 0xFFFFFFFFL) << shift;
    }

    /**
     * Returns the stored form of {@code value}, or -1 when the array doesn't have room for the value. A new value goes
     * into the palette when the palette has room.
     */
    private int findOrAdd(int value) {
        if (palette == null) {
            return (value & ~mask) == 0 ? value : -1;
        }
        if (paletteIndex == null && paletteSize > MAX_LINEAR_PALETTE_SIZE) {
            indexPalette();
        }
        int found = paletteIndex != null ? paletteIndex.get(value) : findLinearly(value);
        if (found >= 0) {
            return found;
        }
        if (uncheckedPadding) {
            claimDamagedIndices();
        }
        if (paletteSize == palette.length) {
            return -1;
        }
        int added = paletteSize;
        palette[added] = value;
        if (objects != null) {
            objects[added] = resolver.apply(value);
        }
        paletteSize++;
        if (paletteIndex != null) {
            paletteIndex.put(value, added);
        } else if (paletteSize > MAX_LINEAR_PALETTE_SIZE) {
            indexPalette();
        }
        return added;
    }

    private int findLinearly(int value) {
        for (int i = 0; i < paletteSize; i++) {
            if (palette[i] == value) {
                return i;
            }
        }
        return -1;
    }

    // findOrAdd() puts a new value at the index `paletteSize`. The palette grows to cover each index past `paletteSize`
    // that an entry has. Such an entry keeps the value 0 of the padding, and the next new value goes to an index that
    // no entry has
    private void claimDamagedIndices() {
        uncheckedPadding = false;
        int[] counts = countEntriesPerIndex();
        int claimed = paletteSize;
        for (int i = paletteSize; i < palette.length; i++) {
            if (counts[i] > 0) {
                claimed = i + 1;
            }
        }
        for (int i = paletteSize; i < claimed; i++) {
            if (objects != null) {
                objects[i] = resolver.apply(palette[i]);
            }
            if (paletteIndex != null) {
                paletteIndex.put(palette[i], i);
            }
        }
        paletteSize = claimed;
        if (paletteIndex == null && paletteSize > MAX_LINEAR_PALETTE_SIZE) {
            indexPalette();
        }
    }

    /**
     * Returns a copy with room for {@code value}. When the entries don't use every palette value, the copy drops the
     * unused values and has the same bits. Otherwise the copy has more bits.
     */
    private PalettizedArray<T> resizeFor(int value) {
        if (palette == null) {
            return copyWithoutPalette(value);
        }
        if (bits == 0) {
            return copyWider();
        }
        boolean[] used = new boolean[palette.length];
        markUsed(used);
        PalettizedArray<T> compacted = compact(used);
        if (compacted != null) {
            return compacted;
        }
        return paletteSize < MAX_PALETTE_SIZE ? copyWider() : copyWithoutPalette(value);
    }

    // copies the entries into the next number of bits, half a word at a time
    private PalettizedArray<T> copyWider() {
        int widerBits = bits == 0 ? 1 : bits * 2;
        int[] widerPalette = Arrays.copyOf(palette, 1 << widerBits);
        PalettizedArray<T> copy = new PalettizedArray<>(size, widerBits, widerPalette, paletteSize, resolver);
        if (bits == 0) {
            return copy;
        }
        int previous = 0;
        long packed = 0;
        for (int i = 0; i < copy.words.length; i++) {
            int half = (int) (words[i / 2] >>> i % 2 * Integer.SIZE);
            if (half != previous) {
                previous = half;
                packed = 0;
                for (int shift = 0; shift < Long.SIZE; shift += widerBits, half >>>= bits) {
                    packed |= (long) (half & mask) << shift;
                }
            }
            copy.words[i] = packed;
        }
        return copy;
    }

    // the copy stores the values themselves, and has room for `value`
    private PalettizedArray<T> copyWithoutPalette(int value) {
        int[] values = new int[size];
        copyValues(values);
        int maxValue = value;
        for (int entryValue : values) {
            maxValue = Math.max(maxValue, entryValue);
        }
        return packValues(values, countBitsToHold(maxValue), null, 0, resolver);
    }

    /**
     * Returns a copy without the palette values whose {@code used} flag is false, or null when every flag is true. A
     * {@link #set} that overwrites the last entry of a value leaves the value in the palette.
     */
    @Nullable
    private PalettizedArray<T> compact(boolean[] used) {
        int[] remap = new int[palette.length];
        int[] newPalette = new int[palette.length];
        int newSize = 0;
        for (int i = 0; i < paletteSize; i++) {
            if (used[i]) {
                remap[i] = newSize;
                newPalette[newSize++] = palette[i];
            }
        }
        if (newSize == paletteSize) {
            return null;
        }
        return copyNarrower(bits, newPalette, newSize, remap);
    }

    // rounded up to a power of 2
    private static int countBitsToHold(int value) {
        int bits = Math.max(1, Integer.SIZE - Integer.numberOfLeadingZeros(value));
        return bits == 1 ? 1 : Integer.highestOneBit(bits - 1) << 1;
    }

    private void indexPalette() {
        paletteIndex = new PaletteIndex(palette.length);
        for (int i = 0; i < paletteSize; i++) {
            paletteIndex.put(palette[i], i);
        }
    }

    /** Maps each palette value to the value's palette index in an open-addressing hash table. */
    private static final class PaletteIndex {

        private final int[] values;
        // the palette index plus 1, or 0 for an empty slot
        private final int[] indices;
        private final int slotMask;
        private final int hashShift;

        /** @param paletteLength a power of 2 */
        PaletteIndex(int paletteLength) {
            int slots = paletteLength * 2;
            values = new int[slots];
            indices = new int[slots];
            slotMask = slots - 1;
            hashShift = Integer.SIZE - Integer.numberOfTrailingZeros(slots);
        }

        int get(int value) {
            for (int slot = computeSlot(value);; slot = slot + 1 & slotMask) {
                int stored = indices[slot];
                if (stored == 0) {
                    return -1;
                }
                if (values[slot] == value) {
                    return stored - 1;
                }
            }
        }

        void put(int value, int index) {
            int slot = computeSlot(value);
            while (indices[slot] != 0) {
                slot = slot + 1 & slotMask;
            }
            values[slot] = value;
            indices[slot] = index + 1;
        }

        // Fibonacci hashing
        private int computeSlot(int value) {
            final int PHI = 0x9E3779B9;
            return value * PHI >>> hashShift;
        }
    }
}
