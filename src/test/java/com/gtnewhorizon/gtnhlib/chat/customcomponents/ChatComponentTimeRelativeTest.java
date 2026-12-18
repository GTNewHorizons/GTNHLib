package com.gtnewhorizon.gtnhlib.chat.customcomponents;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ChatComponentTimeRelativeTest {

    private static final long NOW = 1_800_000_000_000L;

    private static ChatComponentTimeRelative.Ago agoSeconds(double seconds) {
        return ChatComponentTimeRelative.ago(NOW - (long) (seconds * 1000), NOW);
    }

    @Test
    void underASecondIsNow() {
        assertEquals(ChatComponentTimeRelative.NOW_KEY, agoSeconds(0.5).key);
    }

    @Test
    void futureTimesAreNow() {
        assertEquals(ChatComponentTimeRelative.NOW_KEY, ChatComponentTimeRelative.ago(NOW + 5000, NOW).key);
    }

    @Test
    void picksTheLargestUnitThatFits() {
        assertEquals("gtnhlib.chat.time.ago.seconds", agoSeconds(59).key);
        assertEquals("gtnhlib.chat.time.ago.minutes", agoSeconds(60).key);
        assertEquals("gtnhlib.chat.time.ago.hours", agoSeconds(3 * 3600).key);
        assertEquals("gtnhlib.chat.time.ago.days", agoSeconds(2 * 86_400).key);
        assertEquals("gtnhlib.chat.time.ago.weeks", agoSeconds(8 * 86_400).key);
        assertEquals("gtnhlib.chat.time.ago.months", agoSeconds(40 * 86_400).key);
        assertEquals("gtnhlib.chat.time.ago.years", agoSeconds(400 * 86_400).key);
    }

    @Test
    void amountIsInThatUnit() {
        assertEquals(1.5, agoSeconds(90).amount, 1e-9);
        assertEquals(3.5, agoSeconds(3.5 * 3600).amount, 1e-9);
    }
}
