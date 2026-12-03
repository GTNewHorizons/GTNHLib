package com.gtnewhorizon.gtnhlib.chat.customcomponents;

import net.minecraft.util.StatCollector;

import com.gtnewhorizon.gtnhlib.chat.AbstractChatComponentCustom;
import com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil;
import com.gtnewhorizon.gtnhlib.util.numberformatting.options.FormatOptions;

/**
 * How long ago a time was, sent as epoch millis and shown like {@code 3.5h ago} in the reader's language and number
 * format, by the reader's clock.
 * <p>
 * Chat turns a line into plain text when it arrives, so there it keeps saying how long ago it was then. In a hover it's
 * worked out each time it's drawn, so it stays right.
 */
public class ChatComponentTimeRelative extends AbstractChatComponentNumber {

    private static final FormatOptions ONE_DP = new FormatOptions().setDecimalPlaces(1);

    // Smallest first, ago() takes the largest that fits. A month is 30 days and a year 365.25.
    private static final long[] UNIT_SECONDS = { 1, 60, 3_600, 86_400, 604_800, 2_592_000, 31_557_600 };
    private static final String[] UNIT_KEYS = { "gtnhlib.chat.time.ago.seconds", "gtnhlib.chat.time.ago.minutes",
            "gtnhlib.chat.time.ago.hours", "gtnhlib.chat.time.ago.days", "gtnhlib.chat.time.ago.weeks",
            "gtnhlib.chat.time.ago.months", "gtnhlib.chat.time.ago.years" };
    static final String NOW_KEY = "gtnhlib.chat.time.ago.now";

    public ChatComponentTimeRelative() {}

    public ChatComponentTimeRelative(Number epochMillis) {
        super(epochMillis);
    }

    @Override
    protected String formatNumber(Number value) {
        final Ago ago = ago(value.longValue(), System.currentTimeMillis());
        if (ago.key.equals(NOW_KEY)) return StatCollector.translateToLocal(NOW_KEY);
        return StatCollector.translateToLocalFormatted(ago.key, NumberFormatUtil.formatNumber(ago.amount, ONE_DP));
    }

    /** The largest unit that fits the time between {@code thenMillis} and {@code nowMillis}, and how many of it. */
    static Ago ago(long thenMillis, long nowMillis) {
        final double elapsedSeconds = (nowMillis - thenMillis) / 1000.0;
        if (elapsedSeconds < 1) return new Ago(0, NOW_KEY);
        int unit = 0;
        for (int i = 0; i < UNIT_SECONDS.length; i++) {
            if (elapsedSeconds >= UNIT_SECONDS[i]) unit = i;
        }
        return new Ago(elapsedSeconds / UNIT_SECONDS[unit], UNIT_KEYS[unit]);
    }

    static final class Ago {

        final double amount;
        final String key;

        Ago(double amount, String key) {
            this.amount = amount;
            this.key = key;
        }
    }

    @Override
    public String getID() {
        return "gtnhlib:ChatComponentTimeRelative";
    }

    @Override
    protected AbstractChatComponentCustom copySelf() {
        return new ChatComponentTimeRelative(number);
    }
}
