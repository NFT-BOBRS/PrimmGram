/* PrimmGram, GPL v2 or later. */
package com.primmgram;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class UnsupportedMessagesTest {
    @Test
    public void linkNamesTheChat() {
        assertEquals("tg://openmessage?user_id=42&message_id=7", UnsupportedMessages.link(42, 7));
        assertEquals("tg://openmessage?chat_id=1234567890&message_id=7", UnsupportedMessages.link(-1234567890L, 7));
    }

    @Test
    public void onlyServerMessagesAreRequested() {
        assertTrue(UnsupportedMessages.canAsk(7, 42, false));
        assertTrue(UnsupportedMessages.canAsk(7, -1234567890L, false));
        assertFalse(UnsupportedMessages.canAsk(-7, 42, false));
        assertFalse(UnsupportedMessages.canAsk(7, 42, true));
        assertFalse(UnsupportedMessages.canAsk(7, 0x4000000000000001L, false));
    }
}
