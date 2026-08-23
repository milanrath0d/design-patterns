package system.urlshortener;

/**
 * @author Milan Rathod
 */
public interface UrlShortener {

    String shorten(String longUrl);

    String resolve(String shortCode);

}
