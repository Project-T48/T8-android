package com.project_t48.t8.session;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;

/**
 * Le cache borné en octets. Les valeurs sont des textes dont la taille est la longueur : la logique
 * d'éviction ne dépend pas des images.
 */
public class ByteLruCacheTest {

    private static ByteLruCache<String> cache(long maxBytes) {
        return new ByteLruCache<>(maxBytes, String::length);
    }

    @Test
    public void rienNEstOublieTantQueLeBudgetTient() {
        final ByteLruCache<String> cache = cache(10);
        cache.put("a", "1234");
        cache.put("b", "1234");

        assertEquals("1234", cache.get("a"));
        assertEquals("1234", cache.get("b"));
        assertEquals(8, cache.bytes());
        assertEquals(2, cache.count());
    }

    @Test
    public void leMoinsRecemmentUtiliEstOublieLePremier() {
        final ByteLruCache<String> cache = cache(10);
        cache.put("a", "1234");
        cache.put("b", "1234");
        cache.put("c", "1234");

        assertNull(cache.get("a"));
        assertEquals("1234", cache.get("b"));
        assertEquals("1234", cache.get("c"));
        assertEquals(8, cache.bytes());
    }

    @Test
    public void uneLectureRendLaValeurRecente() {
        final ByteLruCache<String> cache = cache(10);
        cache.put("a", "1234");
        cache.put("b", "1234");
        cache.get("a");
        cache.put("c", "1234");

        assertEquals("1234", cache.get("a"));
        assertNull(cache.get("b"));
    }

    @Test
    public void remplacerUneValeurRecompteSaTaille() {
        final ByteLruCache<String> cache = cache(10);
        cache.put("a", "1234");
        cache.put("a", "12");

        assertEquals("12", cache.get("a"));
        assertEquals(2, cache.bytes());
        assertEquals(1, cache.count());
    }

    @Test
    public void unRemplacementPlusGrosOublieLesPlusAnciens() {
        final ByteLruCache<String> cache = cache(10);
        cache.put("a", "1234");
        cache.put("b", "1234");
        cache.put("b", "123456789");

        assertNull(cache.get("a"));
        assertEquals("123456789", cache.get("b"));
        assertEquals(9, cache.bytes());
    }

    @Test
    public void uneValeurPlusGrosseQueLeBudgetNEstPasGardeeEtNEnChasseAucuneAutre() {
        final ByteLruCache<String> cache = cache(5);
        cache.put("small", "12");
        cache.put("huge", "123456789");

        assertNull(cache.get("huge"));
        assertEquals("12", cache.get("small"));
        assertEquals(2, cache.bytes());
    }

    @Test
    public void uneValeurTropGrosseOublieQuandMemeLaPrecedenteDeSaCle() {
        final ByteLruCache<String> cache = cache(5);
        cache.put("a", "12");
        cache.put("a", "123456789");

        assertNull(cache.get("a"));
        assertEquals(0, cache.bytes());
        assertEquals(0, cache.count());
    }

    @Test
    public void unBudgetNulOuNegatifNeGardeRien() {
        final ByteLruCache<String> none = cache(0);
        none.put("a", "1");
        assertNull(none.get("a"));

        final ByteLruCache<String> negative = cache(-5);
        negative.put("a", "1");
        assertNull(negative.get("a"));
    }

    @Test
    public void removeEtClearRetirentLesOctets() {
        final ByteLruCache<String> cache = cache(100);
        cache.put("a", "1234");
        cache.put("b", "12");
        cache.remove("a");
        assertEquals(2, cache.bytes());

        cache.remove("absent");
        assertEquals(2, cache.bytes());

        cache.clear();
        assertEquals(0, cache.bytes());
        assertEquals(0, cache.count());
        assertNull(cache.get("b"));
    }

    @Test
    public void uneCleOuUneValeurNulleNeFaitRien() {
        final ByteLruCache<String> cache = cache(10);
        cache.put(null, "1");
        cache.put("a", null);
        cache.remove(null);

        assertNull(cache.get(null));
        assertNull(cache.get("a"));
        assertEquals(0, cache.count());
    }

    @Test
    public void uneTailleNegativeCompteZero() {
        final ByteLruCache<String> cache = new ByteLruCache<>(10, value -> -3);
        cache.put("a", "x");
        cache.put("b", "y");

        assertEquals("x", cache.get("a"));
        assertEquals(0, cache.bytes());
    }

    @Test
    public void desEcrituresEtLecturesSimultaneesRespectentToujoursLeBudget() throws Exception {
        final long max = 200;
        final ByteLruCache<String> cache = cache(max);
        final int threads = 6;
        final CountDownLatch start = new CountDownLatch(1);
        final List<Thread> workers = new ArrayList<>();
        final List<Throwable> failures = java.util.Collections.synchronizedList(new ArrayList<>());

        for (int t = 0; t < threads; t++) {
            final int seed = t;
            final Thread worker = new Thread(() -> {
                try {
                    start.await();
                    for (int i = 0; i < 2000; i++) {
                        final String key = "k" + ((i * 7 + seed) % 40);
                        if (i % 3 == 0) cache.remove(key);
                        else if (i % 3 == 1) cache.put(key, "0123456789".substring(0, 1 + (i % 10)));
                        else cache.get(key);
                        assertTrue(cache.bytes() <= max);
                    }
                } catch (Throwable e) {
                    failures.add(e);
                }
            });
            workers.add(worker);
            worker.start();
        }
        start.countDown();
        for (Thread worker : workers) worker.join();

        assertTrue(failures.toString(), failures.isEmpty());
        assertTrue(cache.bytes() <= max);
        // le total tient le compte de ce qui est gardé : tout retirer le ramène à zéro
        cache.clear();
        assertEquals(0, cache.bytes());
    }
}
