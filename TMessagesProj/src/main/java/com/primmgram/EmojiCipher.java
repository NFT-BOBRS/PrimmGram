/* PrimmGram, GPL v2 or later. */
package com.primmgram;

import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * A text locked with a password (AES-256-GCM) and written in emoji, one for each byte.
 * Bytes: version, 12 of salt, then the encrypted body, whose first byte names the encoding of the text.
 * Published messages depend on ALPHABET, ROUNDS and this layout; a change needs a new VERSION.
 */
public final class EmojiCipher {
    public static final int MAX_TEXT = 500, MIN_PASSWORD = 4;
    private static final int VERSION = 1, SALT = 12, TAG = 16, ROUNDS = 60_000;
    private static final int LOCK = 0x1F510;
    private static final int[] ALPHABET = alphabet();
    private static final Charset SHORT = Charset.forName("windows-1251");

    private EmojiCipher() {}

    /** Only emoji that are coloured on their own and never join their neighbours. */
    private static int[] alphabet() {
        final int[][] ranges = {{0x1F400, 0x1F43E}, {0x1F600, 0x1F64F}, {0x1F337, 0x1F37C}, {0x1F3A0, 0x1F3CA}};
        final int[] signs = new int[256];
        int n = 0;
        for (int[] range : ranges) {
            for (int sign = range[0]; sign <= range[1] && n < 256; sign++) signs[n++] = sign;
        }
        if (n != 256) throw new IllegalStateException();
        return signs;
    }

    /** Slow on purpose: call it off the main thread. */
    public static String lock(String text, String password) throws GeneralSecurityException {
        final byte[] salt = new byte[SALT];
        new SecureRandom().nextBytes(salt);
        // Cyrillic takes one byte here and two in UTF-8, which halves the message.
        final byte[] brief = text.getBytes(SHORT);
        final boolean fits = text.equals(new String(brief, SHORT));
        final byte[] body = fits ? brief : text.getBytes(StandardCharsets.UTF_8);
        final byte[] plain = new byte[body.length + 1];
        plain[0] = (byte) (fits ? 1 : 0);
        System.arraycopy(body, 0, plain, 1, body.length);
        final byte[] sealed = cipher(Cipher.ENCRYPT_MODE, password, salt).doFinal(plain);
        final StringBuilder out = new StringBuilder().appendCodePoint(LOCK);
        for (byte b : ByteBuffer.allocate(1 + SALT + sealed.length).put((byte) VERSION).put(salt).put(sealed).array()) {
            out.appendCodePoint(ALPHABET[b & 255]);
        }
        return out.toString();
    }

    /** Null when the password is wrong or the text is damaged. Slow on purpose, too. */
    public static String unlock(String emoji, String password) {
        final byte[] bytes = bytes(emoji);
        if (bytes == null) return null;
        try {
            final byte[] plain = cipher(Cipher.DECRYPT_MODE, password, Arrays.copyOfRange(bytes, 1, 1 + SALT))
                    .doFinal(bytes, 1 + SALT, bytes.length - 1 - SALT);
            return new String(plain, 1, plain.length - 1, plain[0] == 1 ? SHORT : StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) {
            return null;
        }
    }

    public static boolean looks(String text) {
        return bytes(text) != null;
    }

    private static byte[] bytes(String text) {
        if (text == null || text.isEmpty() || text.codePointAt(0) != LOCK) return null;
        final ByteBuffer bytes = ByteBuffer.allocate(text.length());
        for (int i = 2; i < text.length(); ) {
            final int sign = text.codePointAt(i);
            i += Character.charCount(sign);
            if (sign == 0xFE0F || Character.isWhitespace(sign)) continue;
            int at = 0;
            while (at < 256 && ALPHABET[at] != sign) at++;
            if (at == 256) return null;
            bytes.put((byte) at);
        }
        final byte[] found = Arrays.copyOf(bytes.array(), bytes.position());
        return found.length >= 1 + SALT + TAG + 2 && found[0] == VERSION ? found : null;
    }

    /** The key is new for every salt, so the salt can also be the nonce. */
    private static Cipher cipher(int mode, String password, byte[] salt) throws GeneralSecurityException {
        final Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(mode, new SecretKeySpec(key(password, salt, ROUNDS), "AES"), new GCMParameterSpec(TAG * 8, salt));
        return cipher;
    }

    /** PBKDF2 with HMAC-SHA256, one block. Android offers it only since version 8. */
    static byte[] key(String password, byte[] salt, int rounds) throws GeneralSecurityException {
        final Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(password.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        mac.update(salt);
        byte[] link = mac.doFinal(new byte[]{0, 0, 0, 1});
        final byte[] key = link.clone();
        for (int round = 1; round < rounds; round++) {
            link = mac.doFinal(link);
            for (int i = 0; i < key.length; i++) key[i] ^= link[i];
        }
        return key;
    }
}
