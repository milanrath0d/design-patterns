package system.urlshortener;

import java.util.Optional;

/**
 * Persistence seam for the {@code shortCode -> longUrl} mapping. Both lookup directions are on the
 * interface: the forward one serves redirects, the reverse one lets the shortener hand back an
 * existing code instead of minting a second one for a url it has already seen.
 *
 * @author Milan Rathod
 */
public interface UrlStore {

    void save(String shortCode, String longUrl);

    Optional<String> findLongUrl(String shortCode);

    Optional<String> findShortCode(String longUrl);

}
