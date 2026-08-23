package system.urlshortener;

import java.math.BigInteger;

/**
 * Fixed width {@link ShortCodeGenerator}: it draws blocks of consecutive ids from an
 * {@link IdRangeAllocator}, scrambles each id through a reversible affine map and base62 encodes
 * the result into exactly {@value #CODE_LENGTH} characters.
 *
 * <p>Scrambling matters. Base62 encoding a bare counter yields codes an attacker can walk one by
 * one to harvest every url in the system. The map used here, {@code (MULTIPLIER * id + OFFSET) mod
 * CODE_SPACE}, is a bijection because {@code MULTIPLIER} is coprime with {@code CODE_SPACE}, so
 * neighbouring ids land far apart while collisions remain impossible and decoding stays exact.
 *
 * @author Milan Rathod
 */
public class SequentialShortCodeGenerator implements ShortCodeGenerator {

    static final int CODE_LENGTH = 7;
    static final long CODE_SPACE = 3_521_614_606_208L; // 62^7

    // Odd and not a multiple of 31, therefore coprime with CODE_SPACE = 2^7 * 31^7 and invertible.
    private static final long MULTIPLIER = 1_580_030_173L;
    private static final long OFFSET = 8_675_309L;

    private static final BigInteger BIG_CODE_SPACE = BigInteger.valueOf(CODE_SPACE);
    private static final BigInteger BIG_MULTIPLIER = BigInteger.valueOf(MULTIPLIER);
    private static final BigInteger BIG_OFFSET = BigInteger.valueOf(OFFSET);
    private static final BigInteger BIG_MULTIPLIER_INVERSE = BIG_MULTIPLIER.modInverse(BIG_CODE_SPACE);

    private static final int DEFAULT_RANGE_SIZE = 1_000;

    private final IdRangeAllocator rangeAllocator;
    private final int rangeSize;

    private long nextId = 0L;
    private long rangeEnd = 0L; // exclusive

    public SequentialShortCodeGenerator(IdRangeAllocator rangeAllocator) {
        this(rangeAllocator, DEFAULT_RANGE_SIZE);
    }

    public SequentialShortCodeGenerator(IdRangeAllocator rangeAllocator, int rangeSize) {
        if (rangeAllocator == null) {
            throw new IllegalArgumentException("rangeAllocator must not be null");
        }
        if (rangeSize <= 0) {
            throw new IllegalArgumentException("rangeSize must be positive, got: " + rangeSize);
        }
        this.rangeAllocator = rangeAllocator;
        this.rangeSize = rangeSize;
    }

    @Override
    public synchronized String nextCode() {
        if (nextId >= rangeEnd) {
            nextId = rangeAllocator.allocate(rangeSize);
            rangeEnd = nextId + rangeSize;
        }

        long id = nextId++;
        if (id >= CODE_SPACE) {
            throw new IllegalStateException("Short code space of " + CODE_SPACE + " codes is exhausted");
        }
        return Base62.encode(scramble(id), CODE_LENGTH);
    }

    /**
     * Recovers the allocated id behind a code produced by this generator. Useful for
     * verification/tests; not part of the {@link ShortCodeGenerator} contract.
     */
    public static long decode(String code) {
        return unscramble(Base62.decode(code));
    }

    // BigInteger carries the multiplication because MULTIPLIER * id overflows 64 bits well before
    // the id space is used up.
    static long scramble(long id) {
        return BigInteger.valueOf(id)
                .multiply(BIG_MULTIPLIER)
                .add(BIG_OFFSET)
                .mod(BIG_CODE_SPACE)
                .longValueExact();
    }

    static long unscramble(long scrambled) {
        return BigInteger.valueOf(scrambled)
                .subtract(BIG_OFFSET)
                .multiply(BIG_MULTIPLIER_INVERSE)
                .mod(BIG_CODE_SPACE)
                .longValueExact();
    }

}
