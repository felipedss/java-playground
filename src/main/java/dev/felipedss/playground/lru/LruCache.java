package dev.felipedss.playground.lru;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Fixed-capacity cache that evicts the least recently used entry. Not thread-safe.
 *
 * @param <K> the key type
 * @param <V> the value type
 */
public final class LruCache<K, V> {

    private final int capacity;
    private final Map<K, Node<K, V>> nodes = new HashMap<>();

    // Sentinels: head.next is the most recently used node, tail.prev the least recently used.
    // They are always present, so linking and unlinking need no null checks.
    private final Node<K, V> head = new Node<>(null, null);
    private final Node<K, V> tail = new Node<>(null, null);

    public LruCache(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity must be at least 1");
        }
        this.capacity = capacity;
        head.next = tail;
        tail.prev = head;
    }

    /** Returns the value and marks the key as most recently used, or returns null if absent. */
    public V get(K key) {
        Objects.requireNonNull(key, "key must not be null");

        Node<K, V> node = nodes.get(key);
        if (node == null) {
            return null;
        }
        moveToFront(node);
        return node.value;
    }

    /** Stores the value as most recently used, evicting the least recently used entry if full. */
    public void put(K key, V value) {
        Objects.requireNonNull(key, "key must not be null");
        Objects.requireNonNull(value, "value must not be null");

        Node<K, V> existing = nodes.get(key);
        if (existing != null) {
            existing.value = value;
            moveToFront(existing);
            return;
        }

        if (nodes.size() == capacity) {
            evictLeastRecentlyUsed();
        }
        Node<K, V> node = new Node<>(key, value);
        nodes.put(key, node);
        linkFirst(node);
    }

    public int size() {
        return nodes.size();
    }

    private void evictLeastRecentlyUsed() {
        Node<K, V> eldest = tail.prev;
        unlink(eldest);
        nodes.remove(eldest.key);
    }

    private void moveToFront(Node<K, V> node) {
        unlink(node);
        linkFirst(node);
    }

    // Before: prev <-> node <-> next. After: prev <-> next.
    private void unlink(Node<K, V> node) {
        node.prev.next = node.next;
        node.next.prev = node.prev;
    }

    // Before: head <-> first. After: head <-> node <-> first.
    private void linkFirst(Node<K, V> node) {
        node.prev = head;
        node.next = head.next;
        head.next.prev = node; // Must run before head.next is overwritten.
        head.next = node;
    }

    private static final class Node<K, V> {
        private final K key; // Needed to remove the map entry on eviction.
        private V value;
        private Node<K, V> prev;
        private Node<K, V> next;

        private Node(K key, V value) {
            this.key = key;
            this.value = value;
        }
    }
}
