package system.urlshortener;

/**
 * The url shortener throws this exception when a short code maps to no known long url
 *
 * @author Milan Rathod
 */
public class UrlNotFoundException extends RuntimeException {

    public UrlNotFoundException(String message) {
        super(message);
    }
}
