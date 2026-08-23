package system.urlshortener;

/**
 * @author Milan Rathod
 */
public class UrlShortenerImpl implements UrlShortener {

    private final ShortCodeGenerator shortCodeGenerator;
    private final UrlStore urlStore;

    public UrlShortenerImpl(ShortCodeGenerator shortCodeGenerator, UrlStore urlStore) {
        if (shortCodeGenerator == null) {
            throw new IllegalArgumentException("shortCodeGenerator must not be null");
        }
        if (urlStore == null) {
            throw new IllegalArgumentException("urlStore must not be null");
        }
        this.shortCodeGenerator = shortCodeGenerator;
        this.urlStore = urlStore;
    }

    /**
     * Shortening is idempotent: a url that has already been shortened gets its existing code back
     * rather than a second one. The lookup and the mint have to happen together, hence the lock,
     * otherwise two threads racing on the same url would burn two codes for it.
     */
    @Override
    public synchronized String shorten(String longUrl) {
        String normalizedUrl = normalize(longUrl);

        return urlStore.findShortCode(normalizedUrl).orElseGet(() -> {
            String shortCode = shortCodeGenerator.nextCode();
            urlStore.save(shortCode, normalizedUrl);
            return shortCode;
        });
    }

    @Override
    public String resolve(String shortCode) {
        if (shortCode == null || shortCode.isBlank()) {
            throw new IllegalArgumentException("shortCode must not be null or blank");
        }

        return urlStore.findLongUrl(shortCode)
                .orElseThrow(() -> new UrlNotFoundException("No long url mapped to short code: " + shortCode));
    }

    private String normalize(String longUrl) {
        if (longUrl == null || longUrl.isBlank()) {
            throw new IllegalArgumentException("longUrl must not be null or blank");
        }
        return longUrl.trim();
    }

}
