package system.urlshortener;

import java.util.Arrays;

/**
 * Base62 codec over the alphabet {@code [0-9a-zA-Z]}, used to render numeric ids as short,
 * URL-safe codes. Sixty two characters is the largest alphabet that survives a URL without
 * escaping, which is why seven characters ({@code 62^7}) is enough to address ~3.5 trillion urls.
 *
 * @author Milan Rathod
 */
public class Base62 {

    private static final char[] ALPHABET =
            "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ".toCharArray();

    private static final int BASE = ALPHABET.length;

    private static final int[] DIGIT_BY_CHARACTER = new int[128];

    static {
        Arrays.fill(DIGIT_BY_CHARACTER, -1);
        for (int digit = 0; digit < ALPHABET.length; digit++) {
            DIGIT_BY_CHARACTER[ALPHABET[digit]] = digit;
        }
    }

    public static String encode(long value) {
        if (value < 0) {
            throw new IllegalArgumentException("value must be non-negative, got: " + value);
        }
        if (value == 0) {
            return String.valueOf(ALPHABET[0]);
        }

        StringBuilder encoded = new StringBuilder();
        long remaining = value;
        while (remaining > 0) {
            encoded.append(ALPHABET[(int) (remaining % BASE)]);
            remaining /= BASE;
        }
        return encoded.reverse().toString();
    }

    /**
     * Encodes {@code value} and left pads it with the zero character so that the result is at
     * least {@code minLength} characters long. Padding keeps codes a fixed width without changing
     * the value they decode back to.
     */
    public static String encode(long value, int minLength) {
        if (minLength < 0) {
            throw new IllegalArgumentException("minLength must be non-negative, got: " + minLength);
        }

        String encoded = encode(value);
        if (encoded.length() >= minLength) {
            return encoded;
        }
        return String.valueOf(ALPHABET[0]).repeat(minLength - encoded.length()) + encoded;
    }

    public static long decode(String code) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("code must not be null or blank");
        }

        long value = 0L;
        for (int i = 0; i < code.length(); i++) {
            char character = code.charAt(i);
            int digit = character < DIGIT_BY_CHARACTER.length ? DIGIT_BY_CHARACTER[character] : -1;
            if (digit < 0) {
                throw new IllegalArgumentException("Illegal base62 character '" + character + "' in code: " + code);
            }
            try {
                value = Math.addExact(Math.multiplyExact(value, BASE), digit);
            } catch (ArithmeticException e) {
                throw new IllegalArgumentException("code exceeds the 64-bit range: " + code, e);
            }
        }
        return value;
    }

}
