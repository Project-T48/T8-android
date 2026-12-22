package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.res.TestStrings;
import com.projectt48.T6.model.modelReportedUser;

import org.junit.BeforeClass;
import org.junit.Test;

/**
 * What is told to an account placed in the 13th circle: the sentence chosen according to the level HiF gave, the time
 * left made to agree, and what the circle changes. The texts are those of {@code strings.xml} (see {@link
 * TestStrings}).
 */
public class ReportedTextTest {

    private static StringSource texts;

    private static final long HOUR = 3_600_000L;
    private static final long NOW = 1_000_000 * HOUR;

    private static final String REASON = "Des membres de T8 vous ont signalé pour un possible manquement aux règles de bonne conduite.";
    private static final String SCOPE = "Vous gardez votre connexion, mais vous ne lisez et n'écrivez plus qu'avec les membres du "
            + "13ème cercle et ceux qui ont choisi de le voir.";

    @BeforeClass
    public static void load() {
        texts = TestStrings.french();
    }

    @Test
    public void lesNiveauxUnEtDeuxDisentCombienDHeuresIlResteAAttendre() {
        assertEquals(REASON + "\nVous êtes au 13ème cercle, niveau 1 sur 4.\n"
                        + "Pas de souci, une erreur peut arriver : vous retrouverez tous vos échanges dans 23 heures.\n" + SCOPE,
                ReportedText.banned(texts, 1, NOW + 23 * HOUR + 5, NOW));
        assertEquals(REASON + "\nVous êtes au 13ème cercle, niveau 2 sur 4.\n"
                        + "Pas de souci, une erreur peut arriver : vous retrouverez tous vos échanges dans 71 heures.\n" + SCOPE,
                ReportedText.banned(texts, 2, NOW + 71 * HOUR + 5, NOW));
    }

    @Test
    public void leNiveauTroisRappelleQueLeQuatriemeEstDefinitif() {
        assertEquals(REASON + "\nVous êtes au 13ème cercle, niveau 3 sur 4.\n"
                        + "Attention : le niveau 4 est définitif. Vous retrouverez tous vos échanges dans 167 heures.\n" + SCOPE,
                ReportedText.banned(texts, 3, NOW + 167 * HOUR + 5, NOW));
    }

    @Test
    public void leNiveauQuatreEstDefinitif() {
        final String expected = REASON + "\nNiveau 4 : vous appartenez désormais au 13ème cercle, définitivement.\n" + SCOPE;
        assertEquals(expected, ReportedText.banned(texts, 4, modelReportedUser.FOREVER, NOW));
        // HiF's « for good » wins, whatever the level says
        assertEquals(expected, ReportedText.banned(texts, 2, modelReportedUser.FOREVER, NOW));
    }

    @Test
    public void laLigneCourteDitLeNiveau() {
        assertEquals("Vous êtes placé au 13ème cercle (niveau 2 sur 4) : les détails sont dans votre profil.",
                ReportedText.bannedShort(texts, 2));
    }

    @Test
    public void leTempsRestantEstAccorde() {
        assertEquals("moins d'une heure", ReportedText.hoursLeft(texts, 0));
        assertEquals("1 heure", ReportedText.hoursLeft(texts, 1));
        assertEquals("2 heures", ReportedText.hoursLeft(texts, 2));
        assertEquals("168 heures", ReportedText.hoursLeft(texts, 168));
    }

    @Test
    public void uneDureeNegativeOuAbsurdeNePlantePas() {
        assertEquals("moins d'une heure", ReportedText.hoursLeft(texts, -5));
        assertEquals("2147483647 heures", ReportedText.hoursLeft(texts, Long.MAX_VALUE));
    }

    @Test
    public void ilFautMoinsDuneHeureDansLeMessage() {
        final String text = ReportedText.banned(texts, 1, NOW + HOUR / 2, NOW);
        assertTrue(text.contains("dans moins d'une heure"));
        assertFalse(text.contains("0 heure"));
    }
}
