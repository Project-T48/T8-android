package com.project_t48.t8.session;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.ToIntFunction;

/**
 * Une table qui garde les valeurs les plus récemment utilisées, dans un budget d'octets.
 *
 * <p>Quand le total dépasse le budget, les valeurs les moins récemment lues ou écrites sont oubliées une
 * à une, jusqu'à rentrer. Une valeur plus grosse que le budget à elle seule n'est pas gardée, et n'en
 * chasse aucune autre ; elle remplace tout de même la précédente de sa clé, qui est donc oubliée.
 *
 * <h2>Accès concurrents</h2>
 * Toutes les méthodes sont {@code synchronized} sur la table : une lecture réordonne les entrées (c'est ce
 * qui la rend « récente »), elle ne peut donc plus se faire sans verrou comme sur une
 * {@code ConcurrentHashMap}. Les sections critiques ne font que des opérations de table : le calcul de la
 * taille d'une valeur se fait avant de prendre le verrou, et rien n'est rappelé de l'extérieur dessous.
 *
 * <p>La taille d'une entrée est mesurée une fois, à l'écriture, et c'est cette valeur qui est retirée du
 * total à la sortie de l'entrée : une valeur dont la taille changerait ensuite ne fausse pas le compte.
 *
 * @param <V> le type des valeurs, mesurées par la fonction donnée à la construction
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
     * L'ordre d'accès : le premier est le moins récent. Accédée sous son propre verrou.
     */
    @NonNull
    private final LinkedHashMap<String, Entry<V>> entries = new LinkedHashMap<>(16, 0.75f, true);
    private long totalBytes;

    /**
     * @param maxBytes le budget, en octets ; zéro ou moins ne garde rien
     * @param sizeOf   la taille d'une valeur, en octets (jamais négative : une taille négative compte zéro)
     */
    ByteLruCache(long maxBytes, @NonNull ToIntFunction<V> sizeOf) {
        this.maxBytes = maxBytes;
        this.sizeOf = sizeOf;
    }

    /**
     * La valeur de la clé, qui devient la plus récente, ou {@code null} si elle n'est pas gardée.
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
     * Range la valeur, qui remplace la précédente et devient la plus récente, puis oublie les moins
     * récentes tant que le budget est dépassé. Sans effet si la clé ou la valeur manque.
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
     * Le total des tailles gardées, en octets.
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
     * Oublie les moins récents jusqu'à rentrer dans le budget. Appelée sous le verrou.
     */
    private void trim() {
        final Iterator<Map.Entry<String, Entry<V>>> oldestFirst = entries.entrySet().iterator();
        while (totalBytes > maxBytes && oldestFirst.hasNext()) {
            totalBytes -= oldestFirst.next().getValue().bytes;
            oldestFirst.remove();
        }
    }
}
