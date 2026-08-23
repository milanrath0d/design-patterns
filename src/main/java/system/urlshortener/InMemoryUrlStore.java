package system.urlshortener;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory {@link UrlStore} holding both lookup directions in concurrent maps. It stands in for
 * the relational table a real deployment would use, and pays for its reverse index the way that
 * deployment would pay for a unique index on the long url column.
 *
 * @author Milan Rathod
 */
public class InMemoryUrlStore implements UrlStore {

    private final Map<String, String> longUrlByShortCode = new ConcurrentHashMap<>();
    private final Map<String, String> shortCodeByLongUrl = new ConcurrentHashMap<>();

    @Override
    public void save(String shortCode, String longUrl) {
        if (shortCode == null || shortCode.isBlank()) {
            throw new IllegalArgumentException("shortCode must not be null or blank");
        }
        if (longUrl == null || longUrl.isBlank()) {
            throw new IllegalArgumentException("longUrl must not be null or blank");
        }
        longUrlByShortCode.put(shortCode, longUrl);
        shortCodeByLongUrl.put(longUrl, shortCode);
    }

    @Override
    public Optional<String> findLongUrl(String shortCode) {
        return Optional.ofNullable(longUrlByShortCode.get(shortCode));
    }

    @Override
    public Optional<String> findShortCode(String longUrl) {
        return Optional.ofNullable(shortCodeByLongUrl.get(longUrl));
    }

    public int size() {
        return longUrlByShortCode.size();
    }

}
