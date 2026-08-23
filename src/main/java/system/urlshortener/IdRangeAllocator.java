package system.urlshortener;

/**
 * Hands out blocks of consecutive ids so that a node can generate many codes locally after a
 * single round trip. In a real deployment this is backed by a shared counter (a single database
 * row or an etcd key); the block size decides how often nodes have to talk to it.
 *
 * @author Milan Rathod
 */
public interface IdRangeAllocator {

    /**
     * Reserves {@code rangeSize} consecutive ids and returns the first id of the reserved block.
     * The caller owns every id in {@code [returned, returned + rangeSize)} exclusively, so no two
     * callers ever see the same id.
     */
    long allocate(int rangeSize);

}
