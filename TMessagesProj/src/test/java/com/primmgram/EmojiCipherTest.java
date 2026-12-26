/* PrimmGram, GPL v2 or later. */
package com.primmgram;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.nio.charset.StandardCharsets;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class EmojiCipherTest {
    @Test
    public void opensOnlyWithThePassword() throws Exception {
        for (String text : new String[]{"Встречаемся в 7", "手紙 и 👍🏽", "x"}) {
            final String locked = EmojiCipher.lock(text, "пароль");
            assertTrue(EmojiCipher.looks(locked));
            assertEquals(text, EmojiCipher.unlock(locked, "пароль"));
            assertNull(EmojiCipher.unlock(locked, "Пароль"));
        }
    }

    @Test
    public void damageIsNoticedAndExtraSignsAreIgnored() throws Exception {
        final String locked = EmojiCipher.lock("привет", "1234");
        final int cut = locked.offsetByCodePoints(0, 20);
        assertEquals("привет", EmojiCipher.unlock(locked.substring(0, cut) + "\uFE0F\n" + locked.substring(cut), "1234"));
        final int sign = locked.codePointAt(cut);
        final String broken = locked.substring(0, cut) + new String(Character.toChars(sign == 0x1F400 ? 0x1F401 : 0x1F400))
                + locked.substring(cut + Character.charCount(sign));
        assertNull(EmojiCipher.unlock(broken, "1234"));
    }

    @Test
    public void everyMessageIsDifferentAndFits() throws Exception {
        assertNotEquals(EmojiCipher.lock("да", "1234"), EmojiCipher.lock("да", "1234"));
        final StringBuilder longest = new StringBuilder();
        while (longest.length() < EmojiCipher.MAX_TEXT) longest.append('語');
        assertTrue(EmojiCipher.lock(longest.toString(), "1234").length() <= 4096);
    }

    @Test
    public void ordinaryTextIsNotACipher() {
        for (String text : new String[]{null, "", "🔐", "привет", "🔐 пароль", "😀😀😀😀", "🔐😀😀😀"}) assertFalse(EmojiCipher.looks(text));
    }

    @Test
    public void keyMatchesTheStandard() throws Exception {
        final byte[] salt = "salt and pepper!".getBytes(StandardCharsets.UTF_8);
        assertArrayEquals(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(new PBEKeySpec("password".toCharArray(), salt, 1000, 256)).getEncoded(), EmojiCipher.key("password", salt, 1000));
    }
}
