package com.gtnewhorizon.gtnhlib.chat.customcomponents;

import net.minecraft.util.StatCollector;

import com.gtnewhorizon.gtnhlib.chat.AbstractChatComponentCustom;
import com.gtnewhorizon.gtnhlib.chat.ILiveChatComponent;
import com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil;
import com.gtnewhorizon.gtnhlib.util.numberformatting.options.FormatOptions;

/**
 * How long ago a time was, sent as epoch millis and shown like {@code 3.5h ago} in the reader's language and number
 * format, by the reader's clock. Keeps counting in chat and in a hover.
 */
public class ChatComponentTimeRelative extends AbstractChatComponentNumber implements ILiveChatComponent {

    private static final FormatOptions ONE_DP = new FormatOptions().setDecimalPlaces(1);

    // Smallest first, ago() takes the largest that fits. A month is 30 days and a year 365.25.
    private static final long[] UNIT_MILLIS = { 1_000, 60_000, 3_600_000, 86_400_000, 604_800_000, 2_592_000_000L,
            31_557_600_000L };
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

    @Override
    public long millisUntilChange() {
        return millisUntilChange(number.longValue(), System.currentTimeMillis());
    }

    static long millisUntilChange(long thenMillis, long nowMillis) {
        final long elapsed = nowMillis - thenMillis;
        if (elapsed < UNIT_MILLIS[0]) return UNIT_MILLIS[0] - elapsed;
        final int unit = unit(elapsed);
        final long step = step(unit);
        final long nextStep = step - elapsed % step;
        // A month isn't a whole number of tenths of a week, so the next unit can come first.
        return unit == UNIT_MILLIS.length - 1 ? nextStep : Math.min(nextStep, UNIT_MILLIS[unit + 1] - elapsed);
    }

    /**
     * The largest unit that fits the time between {@code thenMillis} and {@code nowMillis}, and how many of it. Rounded
     * down, so it never shows 60s or 24h.
     */
    static Ago ago(long thenMillis, long nowMillis) {
        final long elapsed = nowMillis - thenMillis;
        if (elapsed < UNIT_MILLIS[0]) return new Ago(0, NOW_KEY);
        final int unit = unit(elapsed);
        final long steps = elapsed / step(unit);
        return new Ago(unit == 0 ? steps : steps / 10.0, UNIT_KEYS[unit]);
    }

    private static int unit(long elapsed) {
        int unit = 0;
        while (unit < UNIT_MILLIS.length - 1 && elapsed >= UNIT_MILLIS[unit + 1]) unit++;
        return unit;
    }

    /** Whole seconds, tenths of anything longer. */
    private static long step(int unit) {
        return unit == 0 ? UNIT_MILLIS[0] : UNIT_MILLIS[unit] / 10;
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
