package com.project_t48.t8.report;

import org.junit.Test;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** The problem report (owner, 2026-11-16): what a bug needs, secrets masked, the end of the log kept. */
public class BugReportTest {

    private static final BugReport.Facts FACTS = new BugReport.Facts("0.4.2-beta54", 70, "Google Pixel 6", 36,
            "1080×2400 à 420 dpi", "fr-FR", "https://hif-alpha.project-t48.com", true, "aOtVm-VvV9");
    private static final ZonedDateTime AT = ZonedDateTime.of(2026, 11, 16, 11, 42, 7, 0, ZoneId.of("Europe/Paris"));

    @Test
    public void theReportSaysWhatABugNeeds() {
        final String text = BugReport.text(FACTS, AT, "  La liste ne bouge plus.  ", List.of("ligne 1"), true);

        assertTrue(text, text.startsWith("Rapport de problème T8\n"));
        assertTrue(text, text.contains("Heure : 2026-11-16 11:42:07 +01:00 (Europe/Paris)\n"));
        assertTrue(text, text.contains("Version : 0.4.2-beta54 (70)\n"));
        assertTrue(text, text.contains("Appareil : Google Pixel 6, Android API 36, 1080×2400 à 420 dpi, langue fr-FR\n"));
        assertTrue(text, text.contains("Serveur : https://hif-alpha.project-t48.com\n"));
        assertTrue(text, text.contains("Flux : ouvert\n"));
        assertTrue(text, text.contains("Compte : aOtVm-VvV9\n"));
        assertTrue(text, text.contains("Capture d'écran : jointe\n"));
        assertTrue(text, text.contains("Ce qui s'est passé :\nLa liste ne bouge plus.\n"));
        assertTrue(text, text.endsWith("Journal (1 dernières lignes, secrets masqués) :\nligne 1\n"));
        assertEquals("Rapport T8 0.4.2-beta54 (70)", BugReport.subject(FACTS));
    }

    @Test
    public void nothingWrittenNoAccountNoLog() {
        final BugReport.Facts signedOut = new BugReport.Facts("0.4.2-beta54", 70, "x", 29, "s", "en", "https://h",
                false, "");
        final String text = BugReport.text(signedOut, AT, null, null, false);

        assertTrue(text, text.contains("Flux : fermé\n"));
        assertTrue(text, text.contains("Compte : aucun\n"));
        assertTrue(text, text.contains("Capture d'écran : non jointe\n"));
        assertTrue(text, text.contains("(rien d'écrit)"));
        assertTrue(text, text.endsWith("Journal : non joint\n"));
        assertFalse("the summary never holds the log", BugReport.summary(FACTS, AT, "x", true).contains("Journal"));
    }

    @Test
    public void onlyTheEndOfALongLogIsKept() {
        final List<String> log = new ArrayList<>();
        for (int i = 0; i < BugReport.MAX_LOG_LINES + 50; i++) log.add("ligne " + i);
        final String text = BugReport.text(FACTS, AT, "", log, false);

        assertFalse(text.contains("ligne 49\n"));
        assertTrue(text.contains("ligne 50\n"));
        assertTrue(text.contains("ligne " + (BugReport.MAX_LOG_LINES + 49) + "\n"));
        assertTrue(text.contains("Journal (" + BugReport.MAX_LOG_LINES + " dernières lignes"));
    }

    @Test
    public void theLogIsScrubbed() {
        final String text = BugReport.text(FACTS, AT, "", List.of("renew t10r_AbC-123.x ok"), false);
        assertTrue(text, text.contains("renew " + LogScrubber.MASK + " ok"));
        assertFalse(text.contains("t10r_"));
    }
}
