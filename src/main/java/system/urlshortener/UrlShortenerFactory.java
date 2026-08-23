package system.urlshortener;

/**
 * @author Milan Rathod
 */
public class UrlShortenerFactory {

    /**
     * Creates a shortener that mints fixed width seven character codes from a locally cached block
     * of ids.
     */
    public static UrlShortener createUrlShortener() {
        return new UrlShortenerImpl(
                new SequentialShortCodeGenerator(new InMemoryIdRangeAllocator()), new InMemoryUrlStore());
    }

    /**
     * Creates a shortener that needs no coordination between nodes, at the cost of longer codes.
     */
    public static UrlShortener createSnowflakeUrlShortener(int datacenterId, int machineId) {
        return new UrlShortenerImpl(
                new SnowflakeShortCodeGenerator(datacenterId, machineId), new InMemoryUrlStore());
    }

    public static UrlShortener createUrlShortener(ShortCodeGenerator shortCodeGenerator, UrlStore urlStore) {
        return new UrlShortenerImpl(shortCodeGenerator, urlStore);
    }

}
