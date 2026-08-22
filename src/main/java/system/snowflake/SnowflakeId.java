package system.snowflake;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Decoded components of a Snowflake id, returned by {@link SnowflakeIdGeneratorImpl#decode(long)}.
 *
 * @author Milan Rathod
 */
@Getter
@AllArgsConstructor
public class SnowflakeId {

    private final long timestamp;
    private final int datacenterId;
    private final int machineId;
    private final long sequence;

}