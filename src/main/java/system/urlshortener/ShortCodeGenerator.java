package system.urlshortener;

/**
 * Strategy for producing the short code half of a shortened url. Implementations decide the
 * trade-off between code length, predictability and how much coordination is needed between
 * nodes.
 *
 * @author Milan Rathod
 */
public interface ShortCodeGenerator {

    String nextCode();

}
