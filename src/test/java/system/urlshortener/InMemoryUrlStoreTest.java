package system.urlshortener;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryUrlStoreTest {

    private static final String LONG_URL = "https://www.systeminterview.com/q=chatsystem&c=loggedin&v=v3&l=long";

    private InMemoryUrlStore urlStore;

    @BeforeEach
    void setUp() {
        urlStore = new InMemoryUrlStore();
    }

    @AfterEach
    void tearDown() {
        urlStore = null;
    }

    @Test
    void testStoreStartsEmpty() {
        assertEquals(0, urlStore.size());
        assertTrue(urlStore.findLongUrl("abc1234").isEmpty());
        assertTrue(urlStore.findShortCode(LONG_URL).isEmpty());
    }

    @Test
    void testSaveIsVisibleInBothDirections() {
        urlStore.save("abc1234", LONG_URL);

        assertEquals(LONG_URL, urlStore.findLongUrl("abc1234").orElseThrow());
        assertEquals("abc1234", urlStore.findShortCode(LONG_URL).orElseThrow());
        assertEquals(1, urlStore.size());
    }

    @Test
    void testSaveRejectsNullShortCode() {
        assertThrows(IllegalArgumentException.class, () -> urlStore.save(null, LONG_URL));
    }

    @Test
    void testSaveRejectsBlankShortCode() {
        assertThrows(IllegalArgumentException.class, () -> urlStore.save(" ", LONG_URL));
    }

    @Test
    void testSaveRejectsNullLongUrl() {
        assertThrows(IllegalArgumentException.class, () -> urlStore.save("abc1234", null));
    }

    @Test
    void testSaveRejectsBlankLongUrl() {
        assertThrows(IllegalArgumentException.class, () -> urlStore.save("abc1234", " "));
    }

    @Test
    void testDistinctUrlsAreStoredIndependently() {
        urlStore.save("abc1234", LONG_URL);
        urlStore.save("xyz7890", "https://www.example.com");

        assertEquals(2, urlStore.size());
        assertEquals(LONG_URL, urlStore.findLongUrl("abc1234").orElseThrow());
        assertEquals("https://www.example.com", urlStore.findLongUrl("xyz7890").orElseThrow());
    }

    @Test
    void testFindLongUrlIsEmptyForUnknownShortCode() {
        urlStore.save("abc1234", LONG_URL);
        assertTrue(urlStore.findLongUrl("unknown").isEmpty());
    }

}
