package system.snowflake;

/**
 * @author Milan Rathod
 */
public class SnowflakeIdGeneratorImpl implements SnowflakeIdGenerator {

    private static final long CUSTOM_EPOCH = 1735689600000L; // 2025-01-01T00:00:00Z

    private static final int DATACENTER_ID_BITS = 5;
    private static final int MACHINE_ID_BITS = 5;
    private static final int SEQUENCE_BITS = 12;

    private static final int MAX_DATACENTER_ID = (1 << DATACENTER_ID_BITS) - 1;
    private static final int MAX_MACHINE_ID = (1 << MACHINE_ID_BITS) - 1;
    private static final int MAX_SEQUENCE = (1 << SEQUENCE_BITS) - 1;

    private static final int MACHINE_ID_SHIFT = SEQUENCE_BITS;
    private static final int DATACENTER_ID_SHIFT = SEQUENCE_BITS + MACHINE_ID_BITS;
    private static final int TIMESTAMP_SHIFT = SEQUENCE_BITS + MACHINE_ID_BITS + DATACENTER_ID_BITS;

    private final int datacenterId;
    private final int machineId;

    private long lastTimestamp = -1L;
    private long sequence = 0L;

    public SnowflakeIdGeneratorImpl(int datacenterId, int machineId) {
        if (datacenterId < 0 || datacenterId > MAX_DATACENTER_ID) {
            throw new IllegalArgumentException(
                    "datacenterId must be between 0 and " + MAX_DATACENTER_ID + ", got: " + datacenterId);
        }
        if (machineId < 0 || machineId > MAX_MACHINE_ID) {
            throw new IllegalArgumentException(
                    "machineId must be between 0 and " + MAX_MACHINE_ID + ", got: " + machineId);
        }
        this.datacenterId = datacenterId;
        this.machineId = machineId;
    }

    @Override
    public synchronized long nextId() {
        long timestamp = System.currentTimeMillis();

        if (timestamp < lastTimestamp) {
            throw new IllegalStateException(
                    "Clock moved backwards. Refusing to generate id for " + (lastTimestamp - timestamp) + "ms");
        }

        if (timestamp == lastTimestamp) {
            sequence = (sequence + 1) & MAX_SEQUENCE;
            if (sequence == 0) {
                timestamp = waitNextMillis(lastTimestamp);
            }
        } else {
            sequence = 0L;
        }

        lastTimestamp = timestamp;

        return ((timestamp - CUSTOM_EPOCH) << TIMESTAMP_SHIFT)
                | ((long) datacenterId << DATACENTER_ID_SHIFT)
                | ((long) machineId << MACHINE_ID_SHIFT)
                | sequence;
    }

    /**
     * Decodes a previously generated id back into its component parts. Useful for
     * verification/tests; not part of the {@link SnowflakeIdGenerator} contract.
     */
    public static SnowflakeId decode(long id) {
        long sequence = id & MAX_SEQUENCE;
        long machineId = (id >> MACHINE_ID_SHIFT) & MAX_MACHINE_ID;
        long datacenterId = (id >> DATACENTER_ID_SHIFT) & MAX_DATACENTER_ID;
        long timestamp = (id >> TIMESTAMP_SHIFT) + CUSTOM_EPOCH;
        return new SnowflakeId(timestamp, (int) datacenterId, (int) machineId, sequence);
    }

    private long waitNextMillis(long currentTimestamp) {
        long timestamp = System.currentTimeMillis();
        while (timestamp <= currentTimestamp) {
            timestamp = System.currentTimeMillis();
        }
        return timestamp;
    }

}