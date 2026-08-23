package system.urlshortener;

import system.snowflake.SnowflakeIdGenerator;
import system.snowflake.SnowflakeIdGeneratorFactory;

/**
 * {@link ShortCodeGenerator} that base62 encodes a Snowflake id. Nodes need no coordination at all
 * and codes sort by creation time, but a 64 bit id encodes to roughly eleven characters rather
 * than the seven a {@link SequentialShortCodeGenerator} produces.
 *
 * @author Milan Rathod
 */
public class SnowflakeShortCodeGenerator implements ShortCodeGenerator {

    private final SnowflakeIdGenerator idGenerator;

    public SnowflakeShortCodeGenerator(int datacenterId, int machineId) {
        this(SnowflakeIdGeneratorFactory.createSnowflakeIdGenerator(datacenterId, machineId));
    }

    public SnowflakeShortCodeGenerator(SnowflakeIdGenerator idGenerator) {
        if (idGenerator == null) {
            throw new IllegalArgumentException("idGenerator must not be null");
        }
        this.idGenerator = idGenerator;
    }

    @Override
    public String nextCode() {
        return Base62.encode(idGenerator.nextId());
    }

}
