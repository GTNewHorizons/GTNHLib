package com.gtnewhorizon.gtnhlib.chat.customcomponents;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import com.gtnewhorizon.gtnhlib.chat.AbstractChatComponentCustom;

/**
 * A time, sent as epoch millis and shown in the reader's time zone, like {@code 2026-12-01 17:02:01 GMT}.
 */
public class ChatComponentTimeAbsolute extends AbstractChatComponentNumber {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z");

    public ChatComponentTimeAbsolute() {}

    public ChatComponentTimeAbsolute(Number epochMillis) {
        super(epochMillis);
    }

    @Override
    protected String formatNumber(Number value) {
        return Instant.ofEpochMilli(value.longValue()).atZone(ZoneId.systemDefault()).format(FORMAT);
    }

    @Override
    public String getID() {
        return "gtnhlib:ChatComponentTimeAbsolute";
    }

    @Override
    protected AbstractChatComponentCustom copySelf() {
        return new ChatComponentTimeAbsolute(number);
    }
}
