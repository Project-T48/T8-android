package com.project_t48.t8.alerts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** The errors of T8 kept with the alerts: one line per error told again, newest first, counted until seen. */
public class AppErrorsTest {

    @Test
    public void uneErreurRediteNeFaitQuUneLigne() {
        final AppErrors errors = new AppErrorsHarness().errors;
        errors.add("Titre", "Serveur injoignable", 1_000);
        errors.markRead();
        errors.add("Titre", "Serveur injoignable", 2_000);
        final List<AppErrors.Entry> all = errors.all();
        assertEquals(1, all.size());
        assertEquals(2, all.get(0).times());
        assertEquals(2_000, all.get(0).at());
        assertEquals("redite, elle redevient non lue", 1, errors.unread());
    }

    @Test
    public void lesPlusRecentesDabordEtAuPlusMax() {
        final AppErrors errors = new AppErrorsHarness().errors;
        for (int i = 0; i < AppErrors.MAX + 5; i++) errors.add("Titre", "erreur " + i, i);
        final List<AppErrors.Entry> all = errors.all();
        assertEquals(AppErrors.MAX, all.size());
        assertEquals("erreur " + (AppErrors.MAX + 4), all.get(0).message());
        assertEquals(AppErrors.MAX, errors.unread());
    }

    @Test
    public void luesPuisVidees() {
        final AppErrorsHarness harness = new AppErrorsHarness();
        final AppErrors errors = harness.errors;
        errors.add("Titre", "a", 1);
        errors.add("Titre", "b", 2);
        assertEquals(2, errors.unread());
        errors.markRead();
        assertEquals(0, errors.unread());
        errors.clear();
        assertTrue(errors.all().isEmpty());
        assertEquals("ajout, ajout, lecture, vidage", 4, harness.changes.get());
        errors.markRead();
        errors.clear();
        assertEquals("rien à lire ni à vider : personne n'est prévenu", 4, harness.changes.get());
    }

    /** A fresh list, with a listener counting the changes. */
    private static final class AppErrorsHarness {
        final AppErrors errors = new AppErrors();
        final AtomicInteger changes = new AtomicInteger();

        AppErrorsHarness() {
            errors.addListener(changes::incrementAndGet);
        }
    }
}
