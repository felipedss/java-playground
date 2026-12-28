package dev.felipedss.playground.ratelimiter;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Token bucket rate limiter. Each call takes one token, and tokens come back at a fixed rate.
 *
 * <p>Thread-safe. The methods are synchronized because a refill updates two fields together: the
 * token count and the time of the last refill. A single AtomicLong cannot hold both without extra
 * encoding, and the lock is only held for a few arithmetic operations.
 */
public final class TokenBucketRateLimiter {

    private static final double NANOS_PER_SECOND = 1_000_000_000.0;

    private final long capacity;
    private final double refillPerSecond;
    private final Clock clock;

    // A double, so that partial tokens are not lost between calls.
    private double tokens;
    private Instant lastRefill;

    /** Creates a full bucket that uses the system clock. */
    public TokenBucketRateLimiter(long capacity, double refillPerSecond) {
        this(capacity, refillPerSecond, Clock.systemUTC());
    }

    /**
     * Creates a full bucket.
     *
     * @param capacity        maximum number of tokens, which is also the largest burst allowed
     * @param refillPerSecond tokens added per second, which can be a fraction such as 0.5
     * @param clock           source of the current time
     */
    public TokenBucketRateLimiter(long capacity, double refillPerSecond, Clock clock) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity must be at least 1");
        }
        if (!Double.isFinite(refillPerSecond) || refillPerSecond <= 0) {
            throw new IllegalArgumentException("refillPerSecond must be positive and finite");
        }
        this.capacity = capacity;
        this.refillPerSecond = refillPerSecond;
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
        this.tokens = capacity;
        this.lastRefill = clock.instant();
    }

    /** Takes one token if available. Never waits. */
    public synchronized boolean tryAcquire() {
        refill();
        if (tokens < 1) {
            return false;
        }
        tokens--;
        return true;
    }

    /** Returns how many whole tokens are available now. */
    public synchronized long availableTokens() {
        refill();
        return (long) tokens;
    }

    // Lazy refill: adds the tokens earned since the last call, so no background thread is needed.
    private void refill() {
        Instant now = clock.instant();
        long elapsedNanos = Duration.between(lastRefill, now).toNanos();
        lastRefill = now;

        // The system clock can move backwards. In that case no tokens are added or removed.
        if (elapsedNanos > 0) {
            double earned = elapsedNanos / NANOS_PER_SECOND * refillPerSecond;
            tokens = Math.min(capacity, tokens + earned);
        }
    }
}
