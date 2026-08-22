package system.snowflake;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SnowflakeIdGeneratorTest {

    private SnowflakeIdGenerator generator;

    @BeforeEach
    void setUp() {
        generator = SnowflakeIdGeneratorFactory.createSnowflakeIdGenerator(1, 1);
    }

    @AfterEach
    void tearDown() {
        generator = null;
    }

    @Test
    void testConstructorRejectsNegativeDatacenterId() {
        assertThrows(IllegalArgumentException.class, () -> new SnowflakeIdGeneratorImpl(-1, 0));
    }

    @Test
    void testConstructorRejectsDatacenterIdAboveMax() {
        assertThrows(IllegalArgumentException.class, () -> new SnowflakeIdGeneratorImpl(32, 0));
    }

    @Test
    void testConstructorRejectsNegativeMachineId() {
        assertThrows(IllegalArgumentException.class, () -> new SnowflakeIdGeneratorImpl(0, -1));
    }

    @Test
    void testConstructorRejectsMachineIdAboveMax() {
        assertThrows(IllegalArgumentException.class, () -> new SnowflakeIdGeneratorImpl(0, 32));
    }

    @Test
    void testConstructorAcceptsBoundaryValues() {
        new SnowflakeIdGeneratorImpl(0, 0);
        new SnowflakeIdGeneratorImpl(31, 31);
    }

    @Test
    void testIdIsPositive() {
        for (int i = 0; i < 1_000; i++) {
            assertTrue(generator.nextId() >= 0);
        }
    }

    @Test
    void testUniquenessSingleThreadBulk() {
        int count = 100_000;
        Set<Long> ids = new HashSet<>(count);
        for (int i = 0; i < count; i++) {
            assertTrue(ids.add(generator.nextId()));
        }
        assertEquals(count, ids.size());
    }

    @Test
    void testMonotonicallyIncreasingSingleThread() {
        long previous = generator.nextId();
        for (int i = 0; i < 10_000; i++) {
            long current = generator.nextId();
            assertTrue(current > previous);
            previous = current;
        }
    }

    @Test
    void testUniquenessUnderConcurrentLoad() throws InterruptedException, ExecutionException {
        int threadCount = 20;
        int idsPerThread = 5_000;
        ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
        Set<Long> ids = ConcurrentHashMap.newKeySet();
        List<CompletableFuture<Void>> tasks = new ArrayList<>();

        try {
            for (int t = 0; t < threadCount; t++) {
                tasks.add(CompletableFuture.runAsync(() -> {
                    for (int i = 0; i < idsPerThread; i++) {
                        assertTrue(ids.add(generator.nextId()));
                    }
                }, executorService));
            }

            CompletableFuture.allOf(tasks.toArray(CompletableFuture[]::new)).get();
        } finally {
            executorService.shutdown();
        }

        assertEquals(threadCount * idsPerThread, ids.size());
    }

    @Test
    void testDecodeRoundTripsDatacenterAndMachineId() {
        long id = generator.nextId();
        SnowflakeId decoded = SnowflakeIdGeneratorImpl.decode(id);
        assertEquals(1, decoded.getDatacenterId());
        assertEquals(1, decoded.getMachineId());
    }

    @Test
    void testDecodeSequenceIncrementsWithinSameMillisecond() {
        long first = generator.nextId();
        long second = generator.nextId();
        SnowflakeId d1 = SnowflakeIdGeneratorImpl.decode(first);
        SnowflakeId d2 = SnowflakeIdGeneratorImpl.decode(second);
        if (d1.getTimestamp() == d2.getTimestamp()) {
            assertEquals(d1.getSequence() + 1, d2.getSequence());
        } else {
            assertEquals(0L, d2.getSequence());
        }
    }

    @Test
    void testSequenceRolloverWithinSameMillisecondAtScale() {
        Set<Long> sequencesSeen = new HashSet<>();
        long previous = -1;
        for (int i = 0; i < 10_000; i++) {
            long id = generator.nextId();
            assertTrue(id > previous);
            previous = id;
            sequencesSeen.add(SnowflakeIdGeneratorImpl.decode(id).getSequence());
        }
        assertTrue(sequencesSeen.contains(0L));
    }

}