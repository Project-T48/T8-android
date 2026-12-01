package com.project_t48.t8.bubble;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.enumClass.enumSetting;

import org.junit.After;
import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The one look of the bubble (bug of 2026-12-01, HiF BUGS-2026-12-01.md §2: « le thème ne suit que partiellement la
 * bulle, elle affiche parfois les 2 couleurs d'ambiance »). These tests say nothing of the look on a screen.
 */
public class BubbleThemeTest {

    private static final int COBALT = 0xFF1E5BD8;
    private static final int TURQUOISE = 0xFF2EC4B6;

    @After
    public void stopListening() {
        BubbleTheme.listen(null);
    }

    @Test
    public void uneBulleDessineeDansLeModeEtLAmbianceVoulusNEstPasARefaire() {
        assertFalse(BubbleTheme.stale(new BubbleTheme.Signature(true, TURQUOISE),
                new BubbleTheme.Signature(true, TURQUOISE)));
    }

    @Test
    public void unAutreModeOuUneAutreAmbianceRefontLaBulle() {
        final BubbleTheme.Signature drawn = new BubbleTheme.Signature(false, COBALT);
        assertTrue("le système passe en sombre", BubbleTheme.stale(drawn, new BubbleTheme.Signature(true, COBALT)));
        assertTrue("l'ambiance du mode change", BubbleTheme.stale(drawn, new BubbleTheme.Signature(false, TURQUOISE)));
    }

    @Test
    public void uneBulleJamaisDessineeNEstPasARefaire() {
        assertFalse(BubbleTheme.stale(null, new BubbleTheme.Signature(true, COBALT)));
    }

    @Test
    public void leJournalDitLeModeEtLAmbiance() {
        assertEquals("sombre, ambiance #2EC4B6", new BubbleTheme.Signature(true, TURQUOISE).describe());
        assertEquals("clair, ambiance #1E5BD8", new BubbleTheme.Signature(false, COBALT).describe());
    }

    @Test
    public void seulsLeThemeLAccentEtLesAmbiancesChangentLAspect() {
        assertTrue(BubbleTheme.changesLook(enumSetting.themeMode));
        assertTrue(BubbleTheme.changesLook(enumSetting.colorTheme));
        assertTrue(BubbleTheme.changesLook(enumSetting.ambianceLight));
        assertTrue(BubbleTheme.changesLook(enumSetting.ambianceDark));
        assertFalse(BubbleTheme.changesLook(enumSetting.son));
        assertFalse(BubbleTheme.changesLook(null));
    }

    @Test
    public void unReglageDeLAspectPrevientLaBulleQuiVit() {
        final AtomicInteger told = new AtomicInteger();
        BubbleTheme.listen(told::incrementAndGet);
        BubbleTheme.settingSaved(enumSetting.son);
        assertEquals("un réglage sans rapport ne dit rien", 0, told.get());
        BubbleTheme.settingSaved(enumSetting.ambianceDark);
        assertEquals(1, told.get());
        BubbleTheme.listen(null);
        BubbleTheme.settingSaved(enumSetting.themeMode);
        assertEquals("plus de bulle, plus personne à prévenir", 1, told.get());
    }

    @Test
    public void lesCompteursPassentALaBulleRedessinee() {
        final UnreadCounts former = new UnreadCounts();
        former.message("a");
        former.message("a");
        former.message("b");
        final UnreadCounts rebuilt = new UnreadCounts();
        rebuilt.message("b");
        final Map<String, Integer> snapshot = former.snapshot();
        rebuilt.restore(snapshot);
        assertEquals(2, rebuilt.count("a"));
        assertEquals("ceux comptés entre-temps s'ajoutent", 2, rebuilt.count("b"));
        final Map<String, Integer> odd = new HashMap<>();
        odd.put("c", 0);
        odd.put(null, 3);
        rebuilt.restore(odd);
        assertEquals(0, rebuilt.count("c"));
        assertEquals(4, rebuilt.total());
    }

    /** The bubble is drawn from one frozen context, never from the application context (whose mode is the system's). */
    @Test
    public void laBulleEstDessineeDansUnSeulContexte() throws IOException {
        final String service = java("service/serviceGroup.java");
        assertFalse(service.contains("new bubbleMainChat(T8Context.getAppContext()"));
        assertTrue(service.contains("NightMode.frozen(this, systemUiMode)"));
        assertTrue(service.contains("new bubbleMainChat(themed,"));
        assertTrue(service.contains("LayoutInflater.from(themed)"));
        final String bubble = java("bubble/bubbleMainChat.java");
        assertFalse("la bulle ne lit aucun aspect dans le contexte de l'application",
                bubble.contains("Look.of(T8Context") || bubble.contains("Look.of(com.project_t48.t8.T8Context"));
    }

    private static String java(String relative) throws IOException {
        for (String root : new String[]{"src/main/java/com/project_t48/t8/", "app/src/main/java/com/project_t48/t8/"}) {
            final Path path = new File(root + relative).toPath();
            if (Files.isRegularFile(path)) return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
        }
        throw new AssertionError(relative + " introuvable");
    }
}
