package com.gtnewhorizon.gtnhlib.test.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagByte;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagDouble;
import net.minecraft.nbt.NBTTagFloat;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagLong;
import net.minecraft.nbt.NBTTagShort;
import net.minecraft.nbt.NBTTagString;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.gtnewhorizon.gtnhlib.util.NBTJson;

class NBTJsonTest {

    private static NBTTagCompound parse(String json) {
        return (NBTTagCompound) NBTJson.toNbt((JsonObject) new JsonParser().parse(json));
    }

    private static NBTBase roundTrip(NBTBase value) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("value", value);
        return parse(NBTJson.toJson(tag)).getTag("value");
    }

    @ParameterizedTest
    @ValueSource(
            strings = { "0", "5", "-5", "2147483647", "2147483648", "3000000000", "-3000000000", "999999999999",
                    "1000000000000", "123456789012345678901234567890", "1.5", "300B", "99999S", "Bob's Team", "" })
    void stringsStayStrings(String value) {
        assertEquals(new NBTTagString(value), roundTrip(new NBTTagString(value)));
    }

    @Test
    void numbersKeepTheirType() {
        assertEquals(new NBTTagInt(5), roundTrip(new NBTTagInt(5)));
        assertEquals(new NBTTagInt(Integer.MIN_VALUE), roundTrip(new NBTTagInt(Integer.MIN_VALUE)));
        assertEquals(new NBTTagByte((byte) -5), roundTrip(new NBTTagByte((byte) -5)));
        assertEquals(new NBTTagShort((short) 300), roundTrip(new NBTTagShort((short) 300)));
        assertEquals(new NBTTagLong(Long.MAX_VALUE), roundTrip(new NBTTagLong(Long.MAX_VALUE)));
        assertEquals(new NBTTagFloat(1.5F), roundTrip(new NBTTagFloat(1.5F)));
        assertEquals(new NBTTagDouble(1.5E10), roundTrip(new NBTTagDouble(1.5E10)));
    }

    @Test
    void listsOfNumericStringsStayStringLists() {
        NBTTagList list = new NBTTagList();
        list.appendTag(new NBTTagString("1"));
        list.appendTag(new NBTTagString("3000000000"));
        assertEquals(list, roundTrip(list));
    }

    @Test
    void bareNumbersTooBigForAnIntBecomeStrings() {
        assertEquals(new NBTTagInt(5), parse("{\"value\": 5}").getTag("value"));
        assertEquals(new NBTTagDouble(1.5), parse("{\"value\": 1.5}").getTag("value"));
        assertEquals(new NBTTagString("3000000000"), parse("{\"value\": 3000000000}").getTag("value"));
    }
}
