package com.gtnewhorizon.gtnhlib.test.util;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.gtnewhorizon.gtnhlib.util.numberformatting.RomanNumerals;

public class RomanNumeralsTest {

    @Test
    void singleNumerals() {
        Assertions.assertEquals("I", RomanNumerals.toRoman(1));
        Assertions.assertEquals("V", RomanNumerals.toRoman(5));
        Assertions.assertEquals("X", RomanNumerals.toRoman(10));
        Assertions.assertEquals("L", RomanNumerals.toRoman(50));
        Assertions.assertEquals("C", RomanNumerals.toRoman(100));
        Assertions.assertEquals("D", RomanNumerals.toRoman(500));
        Assertions.assertEquals("M", RomanNumerals.toRoman(1000));
    }

    @Test
    void subtractedNumerals() {
        Assertions.assertEquals("IV", RomanNumerals.toRoman(4));
        Assertions.assertEquals("IX", RomanNumerals.toRoman(9));
        Assertions.assertEquals("XL", RomanNumerals.toRoman(40));
        Assertions.assertEquals("XC", RomanNumerals.toRoman(90));
        Assertions.assertEquals("CD", RomanNumerals.toRoman(400));
        Assertions.assertEquals("CM", RomanNumerals.toRoman(900));
    }

    @Test
    void combinedNumerals() {
        Assertions.assertEquals("II", RomanNumerals.toRoman(2));
        Assertions.assertEquals("XIV", RomanNumerals.toRoman(14));
        Assertions.assertEquals("LVIII", RomanNumerals.toRoman(58));
        Assertions.assertEquals("MCMXCIV", RomanNumerals.toRoman(1994));
        Assertions.assertEquals("MMMCMXCIX", RomanNumerals.toRoman(RomanNumerals.MAX));
    }

    @Test
    void zeroAndNegative() {
        Assertions.assertEquals("0", RomanNumerals.toRoman(0));
        Assertions.assertEquals("-IV", RomanNumerals.toRoman(-4));
    }

    @Test
    void limited() {
        Assertions.assertEquals("MMMCMXCIX", RomanNumerals.toRomanLimited(RomanNumerals.MAX, RomanNumerals.MAX));
        Assertions.assertEquals("4000", RomanNumerals.toRomanLimited(4000, RomanNumerals.MAX));
        Assertions.assertEquals("-4000", RomanNumerals.toRomanLimited(-4000, RomanNumerals.MAX));
        Assertions.assertEquals("11", RomanNumerals.toRomanLimited(11, 10));
    }

    @Test
    void cachedResult() {
        Assertions.assertSame(RomanNumerals.toRoman(37), RomanNumerals.toRoman(37));
    }
}
