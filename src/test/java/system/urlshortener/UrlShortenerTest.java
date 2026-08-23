package system.urlshortener;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UrlShortenerTest {

    private static final String LONG_URL = "https://www.systeminterview.com/q=chatsystem&c=loggedin&v=v3&l=long";

    private UrlShortener urlShortener;

    @BeforeEach
    void setUp() {
        urlShortener = UrlShortenerFactory.createUrlShortener();
    }

    @AfterEach
    void tearDown() {
        urlShortener = null;
    }

    @Test
    void testConstructorRejectsNullShortCodeGenerator() {
        assertThrows(IllegalArgumentException.class, () -> new UrlShortenerImpl(null, new InMemoryUrlStore()));
    }

    @Test
    void testConstructorRejectsNullUrlStore() {
        assertThrows(IllegalArgumentException.class,
                () -> new UrlShortenerImpl(new SequentialShortCodeGenerator(new InMemoryIdRangeAllocator()), null));
    }

    @Test
    void testShortenProducesSevenCharacterCode() {
        assertEquals(SequentialShortCodeGenerator.CODE_LENGTH, urlShortener.shorten(LONG_URL).length());
    }

    @Test
    void testResolveReturnsOriginalUrl() {
        String shortCode = urlShortener.shorten(LONG_URL);
        assertEquals(LONG_URL, urlShortener.resolve(shortCode));
    }

    @Test
    void testShorteningIsIdempotentForSameUrl() {
        String first = urlShortener.shorten(LONG_URL);
        String second = urlShortener.shorten(LONG_URL);
        assertEquals(first, second);
    }

    @Test
    void testDistinctUrlsGetDistinctCodes() {
        String first = urlShortener.shorten(LONG_URL);
        String second = urlShortener.shorten("https://www.example.com");
        assertNotEquals(first, second);
    }

    @Test
    void testShortenTrimsSurroundingWhitespace() {
        String shortCode = urlShortener.shorten("  " + LONG_URL + "  ");
        assertEquals(LONG_URL, urlShortener.resolve(shortCode));
        assertEquals(shortCode, urlShortener.shorten(LONG_URL));
    }

    @Test
    void testShortenRejectsNullUrl() {
        assertThrows(IllegalArgumentException.class, () -> urlShortener.shorten(null));
    }

    @Test
    void testShortenRejectsBlankUrl() {
        assertThrows(IllegalArgumentException.class, () -> urlShortener.shorten("   "));
    }

    @Test
    void testResolveRejectsNullShortCode() {
        assertThrows(IllegalArgumentException.class, () -> urlShortener.resolve(null));
    }

    @Test
    void testResolveRejectsBlankShortCode() {
        assertThrows(IllegalArgumentException.class, () -> urlShortener.resolve("   "));
    }

    @Test
    void testResolveThrowsForUnknownShortCode() {
        assertThrows(UrlNotFoundException.class, () -> urlShortener.resolve("unknown"));
    }

    @Test
    void testCodesAreUniqueAcrossManyUrls() {
        int count = 50_000;
        Set<String> codes = new HashSet<>(count);
        for (int i = 0; i < count; i++) {
            assertTrue(codes.add(urlShortener.shorten("https://www.example.com/page/" + i)));
        }
        assertEquals(count, codes.size());
    }

    @Test
    void testEveryShortenedUrlResolvesBack() {
        List<String> shortCodes = new ArrayList<>();
        for (int i = 0; i < 1_000; i++) {
            shortCodes.add(urlShortener.shorten("https://www.example.com/page/" + i));
        }

        for (int i = 0; i < shortCodes.size(); i++) {
            assertEquals("https://www.example.com/page/" + i, urlShortener.resolve(shortCodes.get(i)));
        }
    }

    @Test
    void testConcurrentShorteningOfDistinctUrlsYieldsUniqueCodes() throws InterruptedException, ExecutionException {
        int threadCount = 20;
        int urlsPerThread = 1_000;
        ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
        Set<String> codes = ConcurrentHashMap.newKeySet();
        List<CompletableFuture<Void>> tasks = new ArrayList<>();

        try {
            for (int t = 0; t < threadCount; t++) {
                int threadIndex = t;
                tasks.add(CompletableFuture.runAsync(() -> {
                    for (int i = 0; i < urlsPerThread; i++) {
                        assertTrue(codes.add(
                                urlShortener.shorten("https://www.example.com/" + threadIndex + "/" + i)));
                    }
                }, executorService));
            }

            CompletableFuture.allOf(tasks.toArray(CompletableFuture[]::new)).get();
        } finally {
            executorService.shutdown();
        }

        assertEquals(threadCount * urlsPerThread, codes.size());
    }

    @Test
    void testConcurrentShorteningOfSameUrlMintsOneCode() throws InterruptedException, ExecutionException {
        int threadCount = 20;
        InMemoryUrlStore urlStore = new InMemoryUrlStore();
        UrlShortener shortener = UrlShortenerFactory.createUrlShortener(
                new SequentialShortCodeGenerator(new InMemoryIdRangeAllocator()), urlStore);
        ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
        Set<String> codes = ConcurrentHashMap.newKeySet();
        List<CompletableFuture<Void>> tasks = new ArrayList<>();

        try {
            for (int t = 0; t < threadCount; t++) {
                tasks.add(CompletableFuture.runAsync(() -> {
                    for (int i = 0; i < 500; i++) {
                        codes.add(shortener.shorten(LONG_URL));
                    }
                }, executorService));
            }

            CompletableFuture.allOf(tasks.toArray(CompletableFuture[]::new)).get();
        } finally {
            executorService.shutdown();
        }

        assertEquals(1, codes.size());
        assertEquals(1, urlStore.size());
    }

    @Test
    void testSnowflakeBackedShortenerRoundTrips() {
        UrlShortener snowflakeShortener = UrlShortenerFactory.createSnowflakeUrlShortener(1, 1);
        String shortCode = snowflakeShortener.shorten(LONG_URL);
        assertEquals(LONG_URL, snowflakeShortener.resolve(shortCode));
    }

    @Test
    void testSnowflakeBackedCodesAreLongerThanSequentialOnes() {
        UrlShortener snowflakeShortener = UrlShortenerFactory.createSnowflakeUrlShortener(1, 1);
        String snowflakeCode = snowflakeShortener.shorten(LONG_URL);
        String sequentialCode = urlShortener.shorten(LONG_URL);

        assertTrue(snowflakeCode.length() > sequentialCode.length(),
                "expected snowflake code " + snowflakeCode + " to be longer than " + sequentialCode);
    }

    @Test
    void testSnowflakeBackedCodesAreUnique() {
        UrlShortener snowflakeShortener = UrlShortenerFactory.createSnowflakeUrlShortener(1, 1);
        int count = 10_000;
        Set<String> codes = new HashSet<>(count);
        for (int i = 0; i < count; i++) {
            assertTrue(codes.add(snowflakeShortener.shorten("https://www.example.com/page/" + i)));
        }
        assertEquals(count, codes.size());
    }

}
