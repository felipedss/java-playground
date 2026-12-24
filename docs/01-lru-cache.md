# 01. LRU cache

## The problem

Memory is limited, so a cache needs a rule for what to drop when it is full. LRU (least recently used) drops the entry that has gone unused the longest, betting that recently used data will be used again soon.

## How it works

Two structures share the same nodes:

- A **HashMap** maps each key to its node, for lookup.
- A **doubly linked list** keeps nodes in recency order, most recent first.

```text
head <-> [most recent] <-> ... <-> [least recent] <-> tail
```

- `get` finds the node in the map and moves it to the front.
- `put` on an existing key updates the value and moves the node to the front.
- `put` on a new key first evicts the node before `tail` if the cache is full, then adds the new node at the front.

`head` and `tail` are sentinel nodes that hold no data. Every real node always has two neighbors, so there are no special cases for an empty list or for its ends.

Code: [LruCache.java](../src/main/java/dev/felipedss/playground/lru/LruCache.java), tests: [LruCacheTest.java](../src/test/java/dev/felipedss/playground/lru/LruCacheTest.java).

## Why O(1)

- Map lookup, insert, and remove are O(1) on average, assuming a reasonable `hashCode`.
- Unlinking a node and linking it at the front change a fixed number of pointers.
- The eviction candidate is always `tail.prev`, so there is no search.

## When to use it

- Recent data is likely to be requested again, such as sessions, user profiles, or configuration.
- You need a simple, predictable bound on the number of entries.

## When not to use it

- **Concurrency:** this class is not thread-safe. Even `get` changes the list, so a read-write lock with `get` under the read lock is not safe either.
- **TTL:** entries never expire by age, so stale values can stay as long as they keep being used.
- **Size-based eviction:** capacity counts entries, not bytes. One huge value costs the same as a tiny one.
- **Large scans:** reading many keys once can push out the entries that are really popular.

In production, prefer a library such as Caffeine, which handles these cases.

## The interview angle

The usual question is "design a cache with O(1) `get` and `put`". Points worth explaining:

- **Why both structures?** The map alone has no recency order. The list alone needs O(n) lookup.
- **Why doubly linked?** Removing a node from the middle in O(1) requires its previous node.
- **Why store the key in the node?** Eviction starts from the list and needs the key to remove the map entry.
- **Why not `LinkedHashMap`?** With access order enabled and `removeEldestEntry` overridden, it does the same job in a few lines. Mention it, then build it by hand, since that is what the question tests.
- **Common follow-ups:** thread safety, TTL, and LFU.
