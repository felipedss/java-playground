package com.felipedss.playground.ratelimiter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class TokenBucketRateLimiterTest {

    private static final int CAPACITY = 5;

    private final FakeClock clock = new FakeClock();
    private final TokenBucketRateLimiter limiter =
            new TokenBucketRateLimiter(CAPACITY, 2, clock);

    @Test
    void bucketStartsFull() {
        assertEquals(CAPACITY, limiter.availableTokens());
    }

    @Test
    void eachCallConsumesOneToken() {
        assertTrue(limiter.tryAcquire());
        assertTrue(limiter.tryAcquire());

        assertEquals(CAPACITY - 2, limiter.availableTokens());
    }

    @Test
    void rejectsWhenEmpty() {
        drain();

        assertFalse(limiter.tryAcquire());
        assertEquals(0, limiter.availableTokens());
    }

    @Test
    void refillsOverTime() {
        drain();

        // At 2 tokens per second, one token takes 500 ms. Partial tokens add up between calls.
        clock.advance(Duration.ofMillis(250));
        assertFalse(limiter.tryAcquire());
        clock.advance(Duration.ofMillis(250));
        assertTrue(limiter.tryAcquire());
        assertFalse(limiter.tryAcquire());

        clock.advance(Duration.ofSeconds(2));
        assertEquals(4, limiter.availableTokens());
    }

    @Test
    void refillNeverExceedsCapacity() {
        limiter.tryAcquire();
        clock.advance(Duration.ofHours(1));

        assertEquals(CAPACITY, limiter.availableTokens());
    }

    @Test
    void clockMovingBackwardsDoesNotChangeTokens() {
        limiter.tryAcquire();
        clock.advance(Duration.ofHours(-1));
        assertEquals(CAPACITY - 1, limiter.availableTokens());

        // Refill continues from the new time.
        clock.advance(Duration.ofMillis(500));
        assertEquals(CAPACITY, limiter.availableTokens());
    }

    @Test
    void concurrentCallsNeverTakeMoreThanCapacity() {
        TokenBucketRateLimiter shared = new TokenBucketRateLimiter(1_000, 1, clock);

        long acquired = IntStream.range(0, 100_000)
                .parallel()
                .filter(i -> shared.tryAcquire())
                .count();

        assertEquals(1_000, acquired);
    }

    @Test
    void invalidArgumentsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new TokenBucketRateLimiter(0, 1));
        assertThrows(IllegalArgumentException.class, () -> new TokenBucketRateLimiter(1, 0));
        assertThrows(IllegalArgumentException.class, () -> new TokenBucketRateLimiter(1, Double.NaN));
    }

    private void drain() {
        for (int i = 0; i < CAPACITY; i++) {
            assertTrue(limiter.tryAcquire());
        }
    }

    /** A clock that only moves when the test tells it to. */
    private static final class FakeClock extends Clock {
        private Instant now = Instant.EPOCH;

        private void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            throw new UnsupportedOperationException();
        }
    }
}
