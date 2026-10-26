package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * La partie de {@link TimeFormat} qui ne dépend ni du contexte ni du réglage de l'appareil : le
 * choix du squelette, et l'écriture d'un instant selon un motif, une langue et un fuseau.
 */
public class TimeFormatTest {

    // mardi 14 novembre 2023, 22:13:20 UTC
    private static final long INSTANT = 1_700_000_000_000L;

    private static final TimeZone UTC = TimeZone.getTimeZone("UTC");

    @Test
    public void lesQuatreSquelettes() {
        assertEquals("Hm", TimeFormat.skeleton(true, false));
        assertEquals("Hms", TimeFormat.skeleton(true, true));
        assertEquals("hm", TimeFormat.skeleton(false, false));
        assertEquals("hms", TimeFormat.skeleton(false, true));
    }

    @Test
    public void ecritLInstantSelonLeMotif() {
        assertEquals("22:13:20", TimeFormat.format(INSTANT, "HH:mm:ss", Locale.ROOT, UTC));
        assertEquals("22:13", TimeFormat.format(INSTANT, "HH:mm", Locale.ROOT, UTC));
        assertEquals("00:00:00", TimeFormat.format(0L, "HH:mm:ss", Locale.ROOT, UTC));
    }

    @Test
    public void leFuseauEstCeluiDeLAppel() {
        assertEquals("23:13", TimeFormat.format(INSTANT, "HH:mm", Locale.ROOT, TimeZone.getTimeZone("Europe/Paris")));
        assertEquals("03:43", TimeFormat.format(INSTANT, "HH:mm", Locale.ROOT, TimeZone.getTimeZone("Asia/Kolkata")));
    }

    @Test
    public void leFormatGardeNeFigePasLeFuseau() {
        // le même motif, le même fil, deux fuseaux : le second appel ne reprend pas le fuseau du premier
        final String first = TimeFormat.format(INSTANT, "HH:mm", Locale.ROOT, UTC);
        final String second = TimeFormat.format(INSTANT, "HH:mm", Locale.ROOT, TimeZone.getTimeZone("Asia/Tokyo"));
        final String third = TimeFormat.format(INSTANT, "HH:mm", Locale.ROOT, UTC);
        assertEquals("22:13", first);
        assertEquals("07:13", second);
        assertEquals(first, third);
    }

    @Test
    public void ledemiMidiEtMinuit() {
        assertEquals("12:00 AM", TimeFormat.format(0L, "hh:mm a", Locale.US, UTC));
        assertEquals("12:00 PM", TimeFormat.format(12 * 3_600_000L, "hh:mm a", Locale.US, UTC));
    }

    @Test
    public void plusieursFilsEcriventSansSeMarcher() throws Exception {
        // SimpleDateFormat n'est pas sûr entre fils : chaque fil garde le sien
        final ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            final List<Future<Boolean>> results = new ArrayList<>();
            for (int t = 0; t < 8; t++) {
                results.add(pool.submit(() -> {
                    for (int i = 0; i < 2_000; i++) {
                        if (!"22:13:20".equals(TimeFormat.format(INSTANT, "HH:mm:ss", Locale.ROOT, UTC))) return false;
                    }
                    return true;
                }));
            }
            for (Future<Boolean> result : results) {
                assertTrue(result.get(30, TimeUnit.SECONDS));
            }
        } finally {
            pool.shutdownNow();
        }
    }
}
