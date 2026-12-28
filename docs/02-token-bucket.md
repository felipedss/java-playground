# 02. Token bucket rate limiter

## What it is

A bucket holds up to `capacity` tokens and starts full. Each request takes one token. When the bucket is empty, requests are rejected. Tokens come back at a fixed rate, and the bucket never holds more than its capacity.

The two settings control different things:

- **Capacity:** the largest burst allowed at once.
- **Refill rate:** the average rate allowed over time.

```java
// Bursts of up to 10 requests, and 5 requests per second on average.
TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(10, 5);

if (!limiter.tryAcquire()) {
    return tooManyRequests(); // HTTP 429
}
```

## How it works

There is no background thread. Each call checks how much time has passed since the last one and adds the tokens earned in between. This takes O(1) time and memory.

Code: [TokenBucketRateLimiter.java](../src/main/java/com/felipedss/playground/ratelimiter/TokenBucketRateLimiter.java), tests: [TokenBucketRateLimiterTest.java](../src/test/java/com/felipedss/playground/ratelimiter/TokenBucketRateLimiterTest.java).

## Where it is used in production

- **API gateways:** Amazon API Gateway throttles requests with a token bucket.
- **Public APIs:** one bucket per client or API key, so one client cannot use all the capacity.
- **Outgoing calls:** staying under the rate limit of a third-party API.
- **Networking:** traffic shaping, such as the `tbf` queue in Linux.

This class limits a single process. With several instances, each one has its own bucket, so the total limit is multiplied. A shared limit usually keeps the bucket in Redis and updates it atomically with a Lua script. In Java, Bucket4j is a ready-made option.

## How to run the tests

Requires Java 21 and Maven.

```bash
mvn test -Dtest=TokenBucketRateLimiterTest
```

The tests use a fake clock, so they never sleep.

## The interview angle

- **Why not a fixed window counter?** A client can use the full limit at the end of one window and again at the start of the next, which doubles the rate for a moment.
- **Token bucket or leaky bucket?** A token bucket allows bursts. A leaky bucket used as a queue smooths them into a constant rate.
- **Why refill lazily?** A timer per bucket does not scale to one bucket per client. Lazy refill costs nothing while a client is idle.
