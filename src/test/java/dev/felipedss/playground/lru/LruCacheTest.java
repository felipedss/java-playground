package dev.felipedss.playground.lru;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class LruCacheTest {

    private final LruCache<String, Integer> cache = new LruCache<>(2);

    @Test
    void getReturnsStoredValue() {
        cache.put("a", 1);

        assertEquals(1, cache.get("a"));
        assertEquals(1, cache.size());
    }

    @Test
    void getReturnsNullForMissingKey() {
        assertNull(cache.get("missing"));
        assertEquals(0, cache.size());
    }

    @Test
    void exceedingCapacityEvictsLeastRecentlyUsedEntry() {
        cache.put("a", 1);
        cache.put("b", 2);
        cache.put("c", 3);

        assertNull(cache.get("a"));
        assertEquals(2, cache.get("b"));
        assertEquals(3, cache.get("c"));
        assertEquals(2, cache.size());
    }

    @Test
    void getRefreshesRecency() {
        cache.put("a", 1);
        cache.put("b", 2);
        cache.get("a");
        cache.put("c", 3);

        assertEquals(1, cache.get("a"));
        assertNull(cache.get("b"));
        assertEquals(3, cache.get("c"));
    }

    @Test
    void putOnExistingKeyUpdatesValueAndRefreshesRecency() {
        cache.put("a", 1);
        cache.put("b", 2);
        cache.put("a", 10);
        assertEquals(2, cache.size());

        cache.put("c", 3);

        assertEquals(10, cache.get("a"));
        assertNull(cache.get("b"));
        assertEquals(3, cache.get("c"));
    }

    @Test
    void capacityOneKeepsOnlyTheLatestEntry() {
        LruCache<String, Integer> single = new LruCache<>(1);

        single.put("a", 1);
        single.put("a", 2);
        assertEquals(2, single.get("a"));

        single.put("b", 3);
        assertNull(single.get("a"));
        assertEquals(3, single.get("b"));
        assertEquals(1, single.size());
    }

    @Test
    void nullKeysAndValuesAreRejected() {
        assertThrows(NullPointerException.class, () -> cache.get(null));
        assertThrows(NullPointerException.class, () -> cache.put(null, 1));
        assertThrows(NullPointerException.class, () -> cache.put("a", null));
        assertEquals(0, cache.size());
    }

    @Test
    void capacityBelowOneIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new LruCache<String, Integer>(0));
        assertThrows(IllegalArgumentException.class, () -> new LruCache<String, Integer>(-1));
    }
}
