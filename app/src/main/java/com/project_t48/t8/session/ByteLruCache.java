package com.project_t48.t8.session;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.ToIntFunction;

/**
 * A table that keeps the most recently used values, within a budget of bytes.
 *
 * <p>When the total exceeds the budget, the values least recently read or written are forgotten one by one, until it
 * fits. A value larger than the budget on its own is not kept, and drives no other out; it nevertheless replaces the
 * previous one of its key, which is therefore forgotten.
 *
 * <h2>Concurrent access</h2>
 * All the methods are {@code synchronized} on the table: a read reorders the entries (this is what makes it « recent
 * »), so it can no longer be done without a lock as on a {@code ConcurrentHashMap}. The critical sections only do
 * table operations: the size of a value is computed before taking the lock, and nothing outside is called back under
 * it.
 *
 * <p>The size of an entry is measured once, on writing, and it is this value that is taken off the total when the
 * entry leaves: a value whose size changed afterwards does not distort the count.
 *
 * @param <V> the type of the values, measured by the function given at construction
 */
final class ByteLruCache<V> {

    private static final class Entry<V> {
        final V value;
        final int bytes;

        Entry(V value, int bytes) {
            this.value = value;
            this.bytes = bytes;
        }
    }

    private final long maxBytes;
    @NonNull
    private final ToIntFunction<V> sizeOf;
    /**
     * The access order: the first is the least recent. Accessed under its own lock.
     */
    @NonNull
    private final LinkedHashMap<String, Entry<V>> entries = new LinkedHashMap<>(16, 0.75f, true);
    private long totalBytes;

    /**
     * @param maxBytes the budget, in bytes; zero or less keeps nothing
     * @param sizeOf   the size of a value, in bytes (never negative: a negative size counts as zero)
     */
    ByteLruCache(long maxBytes, @NonNull ToIntFunction<V> sizeOf) {
        this.maxBytes = maxBytes;
        this.sizeOf = sizeOf;
    }

    /**
     * The key's value, which becomes the most recent, or {@code null} if it is not kept.
     */
    @Nullable
    V get(@Nullable String key) {
        if (key == null) return null;
        synchronized (entries) {
            final Entry<V> entry = entries.get(key);
            return entry != null ? entry.value : null;
        }
    }

    /**
     * Files the value, which replaces the previous one and becomes the most recent, then forgets the least recent
     * ones as long as the budget is exceeded. Without effect if the key or the value is missing.
     */
    void put(@Nullable String key, @Nullable V value) {
        if (key == null || value == null) return;
        final int bytes = Math.max(0, sizeOf.applyAsInt(value));
        synchronized (entries) {
            if (bytes > maxBytes) {
                final Entry<V> stale = entries.remove(key);
                if (stale != null) totalBytes -= stale.bytes;
                return;
            }
            final Entry<V> previous = entries.put(key, new Entry<>(value, bytes));
            if (previous != null) totalBytes -= previous.bytes;
            totalBytes += bytes;
            trim();
        }
    }

    void remove(@Nullable String key) {
        if (key == null) return;
        synchronized (entries) {
            final Entry<V> removed = entries.remove(key);
            if (removed != null) totalBytes -= removed.bytes;
        }
    }

    void clear() {
        synchronized (entries) {
            entries.clear();
            totalBytes = 0;
        }
    }

    /**
     * The total of the sizes kept, in bytes.
     */
    long bytes() {
        synchronized (entries) {
            return totalBytes;
        }
    }

    int count() {
        synchronized (entries) {
            return entries.size();
        }
    }

    /**
     * Forgets the least recent ones until it fits the budget. Called under the lock.
     */
    private void trim() {
        final Iterator<Map.Entry<String, Entry<V>>> oldestFirst = entries.entrySet().iterator();
        while (totalBytes > maxBytes && oldestFirst.hasNext()) {
            totalBytes -= oldestFirst.next().getValue().bytes;
            oldestFirst.remove();
        }
    }
}
