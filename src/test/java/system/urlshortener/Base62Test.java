package system.urlshortener;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Base62Test {

    @Test
    void testEncodeZero() {
        assertEquals("0", Base62.encode(0L));
    }

    @Test
    void testEncodeSingleDigitBoundaries() {
        assertEquals("9", Base62.encode(9L));
        assertEquals("a", Base62.encode(10L));
        assertEquals("z", Base62.encode(35L));
        assertEquals("A", Base62.encode(36L));
        assertEquals("Z", Base62.encode(61L));
    }

    @Test
    void testEncodeRollsOverToTwoDigits() {
        assertEquals("10", Base62.encode(62L));
        assertEquals("11", Base62.encode(63L));
    }

    @Test
    void testEncodeRejectsNegativeValue() {
        assertThrows(IllegalArgumentException.class, () -> Base62.encode(-1L));
    }

    @Test
    void testRoundTripAcrossWideRange() {
        for (long value = 0; value < 100_000; value++) {
            assertEquals(value, Base62.decode(Base62.encode(value)));
        }
    }

    @Test
    void testRoundTripAtMaxLong() {
        assertEquals(Long.MAX_VALUE, Base62.decode(Base62.encode(Long.MAX_VALUE)));
    }

    @Test
    void testEncodeIsInjective() {
        int count = 50_000;
        Set<String> codes = new HashSet<>(count);
        for (long value = 0; value < count; value++) {
            assertTrue(codes.add(Base62.encode(value)));
        }
        assertEquals(count, codes.size());
    }

    @Test
    void testEncodePadsToMinLength() {
        assertEquals("0000005", Base62.encode(5L, 7));
        assertEquals("0000010", Base62.encode(62L, 7));
    }

    @Test
    void testEncodeLeavesLongerValuesUnpadded() {
        String encoded = Base62.encode(Long.MAX_VALUE, 7);
        assertEquals(Base62.encode(Long.MAX_VALUE), encoded);
        assertTrue(encoded.length() > 7);
    }

    @Test
    void testEncodeRejectsNegativeMinLength() {
        assertThrows(IllegalArgumentException.class, () -> Base62.encode(1L, -1));
    }

    @Test
    void testPaddedCodeDecodesToOriginalValue() {
        assertEquals(5L, Base62.decode(Base62.encode(5L, 7)));
    }

    @Test
    void testDecodeRejectsNullCode() {
        assertThrows(IllegalArgumentException.class, () -> Base62.decode(null));
    }

    @Test
    void testDecodeRejectsBlankCode() {
        assertThrows(IllegalArgumentException.class, () -> Base62.decode("  "));
    }

    @Test
    void testDecodeRejectsIllegalCharacter() {
        assertThrows(IllegalArgumentException.class, () -> Base62.decode("ab-de"));
    }

    @Test
    void testDecodeRejectsNonAsciiCharacter() {
        assertThrows(IllegalArgumentException.class, () -> Base62.decode("abéde"));
    }

    @Test
    void testDecodeRejectsCodeBeyondLongRange() {
        assertThrows(IllegalArgumentException.class, () -> Base62.decode("ZZZZZZZZZZZZ"));
    }

}
