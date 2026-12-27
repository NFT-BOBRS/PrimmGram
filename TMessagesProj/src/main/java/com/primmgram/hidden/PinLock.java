/* PrimmGram, GPL v2 or later. */
package com.primmgram.hidden;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** A PIN as a slow salted hash, and how long to wait after wrong ones. The PIN itself is never kept. */
public final class PinLock {
    public static final int MIN = 4, MAX = 10;
    /** Wrong tries before the first wait. */
    public static final int FREE_TRIES = 5;
    private static final int ROUNDS = 60_000;
    private static final long LONGEST = 60 * 60_000L;

    private PinLock() {}

    public static boolean suits(String pin) {
        if (pin.length() < MIN || pin.length() > MAX) return false;
        for (int i = 0; i < pin.length(); i++) if (pin.charAt(i) < '0' || pin.charAt(i) > '9') return false;
        return true;
    }

    /** Takes a noticeable part of a second on purpose, so never on the main thread. */
    public static String lock(String pin) throws GeneralSecurityException {
        final byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return ROUNDS + ":" + hex(salt) + ":" + hex(hash(pin, salt, ROUNDS));
    }

    public static boolean opens(String lock, String pin) throws GeneralSecurityException {
        final String[] parts = lock.split(":");
        if (parts.length != 3) return false;
        return MessageDigest.isEqual(bytes(parts[2]), hash(pin, bytes(parts[1]), Integer.parseInt(parts[0])));
    }

    /** How long the next try has to wait: nothing at first, then 30 seconds, doubled each time, up to an hour. */
    public static long pause(int wrong) {
        if (wrong < FREE_TRIES) return 0;
        return Math.min(LONGEST, 30_000L << Math.min(10, wrong - FREE_TRIES));
    }

    private static byte[] hash(String pin, byte[] salt, int rounds) throws GeneralSecurityException {
        final PBEKeySpec spec = new PBEKeySpec(pin.toCharArray(), salt, rounds, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }

    private static String hex(byte[] bytes) {
        final StringBuilder text = new StringBuilder();
        for (byte b : bytes) text.append(Character.forDigit(b >> 4 & 15, 16)).append(Character.forDigit(b & 15, 16));
        return text.toString();
    }

    private static byte[] bytes(String hex) {
        final byte[] bytes = new byte[hex.length() / 2];
        for (int i = 0; i < bytes.length; i++) bytes[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        return bytes;
    }
}
