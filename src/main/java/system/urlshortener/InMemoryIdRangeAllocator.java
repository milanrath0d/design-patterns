package system.urlshortener;

import java.util.concurrent.atomic.AtomicLong;

/**
 * In-memory {@link IdRangeAllocator} standing in for the shared counter a real deployment would
 * keep in a database. Because the whole allocator is a single atomic add, it stays a bottleneck
 * only in name: one round trip covers an entire block of ids.
 *
 * @author Milan Rathod
 */
public class InMemoryIdRangeAllocator implements IdRangeAllocator {

    private final AtomicLong nextId;

    public InMemoryIdRangeAllocator() {
        this(0L);
    }

    public InMemoryIdRangeAllocator(long startId) {
        if (startId < 0) {
            throw new IllegalArgumentException("startId must be non-negative, got: " + startId);
        }
        this.nextId = new AtomicLong(startId);
    }

    @Override
    public long allocate(int rangeSize) {
        if (rangeSize <= 0) {
            throw new IllegalArgumentException("rangeSize must be positive, got: " + rangeSize);
        }
        return nextId.getAndAdd(rangeSize);
    }

}
