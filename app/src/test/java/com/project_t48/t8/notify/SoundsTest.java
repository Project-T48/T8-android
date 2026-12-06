package com.project_t48.t8.notify;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * « Un endroit, coupé par canal » (owner, 2026-12-06; HiF INTERFACE-V2-PARTIES.md §16): one place plays the sounds of
 * T8, each muted with the channel of its sort.
 */
public class SoundsTest {

    @Test
    public void chaqueSonSuitLeCanalDeSaSorte() {
        assertEquals(T8Channel.PRESENCE, T8Channel.of(Sounds.Sound.CONNECTED.kind()));
        assertEquals(T8Channel.PRESENCE, T8Channel.of(Sounds.Sound.LOST.kind()));
        assertEquals(T8Channel.MESSAGES, T8Channel.of(Sounds.Sound.SENT.kind()));
        assertEquals(T8Channel.MESSAGES, T8Channel.of(Sounds.Sound.RECEIVED.kind()));
        assertEquals(T8Channel.MESSAGES, T8Channel.of(Sounds.Sound.INSTANCE_RECEIVED.kind()));
    }

    @Test
    public void unCanalCoupeOuLeReglageSonCoupeFontTaireLeSon() {
        assertTrue(Sounds.plays(true, true));
        assertFalse("canal coupé dans Android", Sounds.plays(true, false));
        assertFalse("réglage « Son » de T8 coupé", Sounds.plays(false, true));
    }

    /** No other file plays one of the sounds of T8: they would not follow the channels. */
    @Test
    public void aucunAutreEndroitNeJoueLesSons() throws Exception {
        Path java = null;
        for (String candidate : new String[]{"src/main/java", "app/src/main/java"}) {
            if (new File(candidate).isDirectory()) java = new File(candidate).toPath();
        }
        final List<String> found = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(java)) {
            for (Path file : (Iterable<Path>) walk.filter(p -> p.toString().endsWith(".java"))::iterator) {
                if (file.getFileName().toString().equals("Sounds.java")) continue;
                final String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
                for (String sound : new String[]{"R.raw.connexion_ws", "R.raw.echec_ws", "R.raw.sendmessage",
                        "R.raw.reception_ws"}) {
                    if (text.contains(sound)) found.add(file.getFileName() + " " + sound);
                }
            }
        }
        assertTrue("sons joués hors de notify/Sounds : " + found, found.isEmpty());
    }
}
