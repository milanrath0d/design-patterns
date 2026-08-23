package system.urlshortener;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequentialShortCodeGeneratorTest {

    private ShortCodeGenerator generator;

    @BeforeEach
    void setUp() {
        generator = new SequentialShortCodeGenerator(new InMemoryIdRangeAllocator());
    }

    @AfterEach
    void tearDown() {
        generator = null;
    }

    @Test
    void testConstructorRejectsNullAllocator() {
        assertThrows(IllegalArgumentException.class, () -> new SequentialShortCodeGenerator(null));
    }

    @Test
    void testConstructorRejectsZeroRangeSize() {
        assertThrows(IllegalArgumentException.class,
                () -> new SequentialShortCodeGenerator(new InMemoryIdRangeAllocator(), 0));
    }

    @Test
    void testConstructorRejectsNegativeRangeSize() {
        assertThrows(IllegalArgumentException.class,
                () -> new SequentialShortCodeGenerator(new InMemoryIdRangeAllocator(), -1));
    }

    @Test
    void testCodeSpaceConstantMatchesSevenBase62Characters() {
        assertEquals(BigInteger.valueOf(62).pow(SequentialShortCodeGenerator.CODE_LENGTH),
                BigInteger.valueOf(SequentialShortCodeGenerator.CODE_SPACE));
    }

    @Test
    void testCodeLengthIsFixed() {
        for (int i = 0; i < 10_000; i++) {
            assertEquals(SequentialShortCodeGenerator.CODE_LENGTH, generator.nextCode().length());
        }
    }

    @Test
    void testScrambleRoundTripsAcrossWideRange() {
        for (long id = 0; id < 100_000; id++) {
            assertEquals(id, SequentialShortCodeGenerator.unscramble(SequentialShortCodeGenerator.scramble(id)));
        }
    }

    @Test
    void testScrambleStaysWithinCodeSpace() {
        for (long id = 0; id < 100_000; id++) {
            long scrambled = SequentialShortCodeGenerator.scramble(id);
            assertTrue(scrambled >= 0 && scrambled < SequentialShortCodeGenerator.CODE_SPACE);
        }
    }

    @Test
    void testScrambleRoundTripsNearTopOfCodeSpace() {
        long highestId = SequentialShortCodeGenerator.CODE_SPACE - 1;
        for (long id = highestId; id > highestId - 1_000; id--) {
            assertEquals(id, SequentialShortCodeGenerator.unscramble(SequentialShortCodeGenerator.scramble(id)));
        }
    }

    @Test
    void testDecodeRecoversSequentialIds() {
        for (long expectedId = 0; expectedId < 10_000; expectedId++) {
            assertEquals(expectedId, SequentialShortCodeGenerator.decode(generator.nextCode()));
        }
    }

    @Test
    void testConsecutiveCodesAreNotAdjacentValues() {
        long first = Base62.decode(generator.nextCode());
        long second = Base62.decode(generator.nextCode());
        assertNotEquals(first + 1, second);
        assertTrue(Math.abs(second - first) > 1_000_000);
    }

    @Test
    void testUniquenessSingleThreadBulk() {
        int count = 100_000;
        Set<String> codes = new HashSet<>(count);
        for (int i = 0; i < count; i++) {
            assertTrue(codes.add(generator.nextCode()));
        }
        assertEquals(count, codes.size());
    }

    @Test
    void testUniquenessUnderConcurrentLoad() throws InterruptedException, ExecutionException {
        int threadCount = 20;
        int codesPerThread = 5_000;
        ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
        Set<String> codes = ConcurrentHashMap.newKeySet();
        List<CompletableFuture<Void>> tasks = new ArrayList<>();

        try {
            for (int t = 0; t < threadCount; t++) {
                tasks.add(CompletableFuture.runAsync(() -> {
                    for (int i = 0; i < codesPerThread; i++) {
                        assertTrue(codes.add(generator.nextCode()));
                    }
                }, executorService));
            }

            CompletableFuture.allOf(tasks.toArray(CompletableFuture[]::new)).get();
        } finally {
            executorService.shutdown();
        }

        assertEquals(threadCount * codesPerThread, codes.size());
    }

    @Test
    void testAllocatorIsCalledOncePerRange() {
        AtomicInteger allocationCount = new AtomicInteger();
        IdRangeAllocator countingAllocator = rangeSize -> {
            allocationCount.incrementAndGet();
            return (long) (allocationCount.get() - 1) * rangeSize;
        };
        ShortCodeGenerator rangedGenerator = new SequentialShortCodeGenerator(countingAllocator, 10);

        for (int i = 0; i < 25; i++) {
            rangedGenerator.nextCode();
        }

        assertEquals(3, allocationCount.get());
    }

    @Test
    void testCodesRemainUniqueAcrossGeneratorsSharingAnAllocator() {
        IdRangeAllocator sharedAllocator = new InMemoryIdRangeAllocator();
        ShortCodeGenerator first = new SequentialShortCodeGenerator(sharedAllocator, 100);
        ShortCodeGenerator second = new SequentialShortCodeGenerator(sharedAllocator, 100);
        Set<String> codes = new HashSet<>();

        for (int i = 0; i < 1_000; i++) {
            assertTrue(codes.add(first.nextCode()));
            assertTrue(codes.add(second.nextCode()));
        }

        assertEquals(2_000, codes.size());
    }

    @Test
    void testCodeSpaceExhaustionIsRejected() {
        IdRangeAllocator exhaustedAllocator = rangeSize -> SequentialShortCodeGenerator.CODE_SPACE;
        ShortCodeGenerator exhaustedGenerator = new SequentialShortCodeGenerator(exhaustedAllocator, 10);

        assertThrows(IllegalStateException.class, exhaustedGenerator::nextCode);
    }

}
