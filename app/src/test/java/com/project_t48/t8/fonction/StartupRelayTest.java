package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * Bug of 2026-12-06: « effectuer des actions sur le splash screen coupe la suite des opérations ». The sequence lives
 * with the process; the screen shown gets its end, even one that comes back after it ended.
 */
public class StartupRelayTest {

    /** A screen that writes down what it was told. */
    private static final class Screen {
        final List<String> told = new ArrayList<>();
    }

    private final StartupRelay<Screen> relay = new StartupRelay<>(Runnable::run);

    @Test
    public void uneSeuleSequenceMemeSiLEcranEstRecree() {
        assertTrue(relay.begin());
        assertFalse("rotation : l'écran recréé suit la séquence en cours", relay.begin());
        relay.end(screen -> screen.told.add("prêt"));
        assertFalse("la fin attend un écran : pas de seconde séquence", relay.begin());
        relay.attach(new Screen());
        assertTrue("fin rendue : un nouvel essai lance une séquence", relay.begin());
    }

    @Test
    public void laFinAttendLEcranRevenuDeLArrierePlan() {
        final Screen screen = new Screen();
        relay.begin();
        relay.attach(screen);
        relay.progress(s -> s.told.add("versions"));
        relay.detach(screen);
        relay.progress(s -> s.told.add("groupes"));
        relay.end(s -> s.told.add("prêt"));
        assertEquals("rien n'est dit à un écran arrêté", List.of("versions"), screen.told);
        assertTrue(relay.waiting());
        relay.attach(screen);
        assertEquals(List.of("versions", "groupes", "prêt"), screen.told);
        assertFalse(relay.waiting());
    }

    @Test
    public void lEcranRecreeRecoitLaDerniereLigneEtLaFin() {
        final Screen old = new Screen();
        final Screen recreated = new Screen();
        relay.begin();
        relay.attach(old);
        relay.progress(s -> s.told.add("cercles"));
        relay.detach(old);
        relay.attach(recreated);
        relay.end(s -> s.told.add("échec"));
        assertEquals(List.of("cercles", "échec"), recreated.told);
        assertEquals(List.of("cercles"), old.told);
    }
}
