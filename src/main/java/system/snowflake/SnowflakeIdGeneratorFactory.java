package system.snowflake;

/**
 * @author Milan Rathod
 */
public class SnowflakeIdGeneratorFactory {

    public static SnowflakeIdGenerator createSnowflakeIdGenerator(int datacenterId, int machineId) {
        return new SnowflakeIdGeneratorImpl(datacenterId, machineId);
    }

}