package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.res.TestStrings;
import com.projectt48.T6.model.modelReportedUser;

import org.junit.BeforeClass;
import org.junit.Test;

/**
 * What is told to an account in a tier: the sentence chosen according to the tier HiF gave, the time left made to
 * agree, and what the tier changes. The texts are those of {@code strings.xml} (see {@link TestStrings}).
 */
public class ReportedTextTest {

    private static StringSource texts;

    private static final long HOUR = 3_600_000L;
    private static final long NOW = 1_000_000 * HOUR;

    private static final String REASON = "Des membres de T8 vous ont signalé pour un possible manquement aux règles de bonne conduite.";
    private static final String SCOPE = "Vous vivez à part, avec les seuls comptes du 13ème cercle. Vous avez les avantages des Maîtres, sans achat ; personne n'y vote ni n'y signale, et vos points sont figés. À votre sortie, ce que vous aurez écrit ici sera effacé, vos achats seront perdus et vos points repartiront de L'origine.";

    private static final String TIER_SCOPE = "Vous lisez et écrivez partout, mais vos achats et les récompenses de votre "
            + "cercle sont suspendus. Personne ne peut vous signaler pendant ce palier.";

    private static modelReportedUser report(int tier, int count, long hoursLeft) {
        final modelReportedUser report = new modelReportedUser();
        report.setTier(tier);
        report.setTierCount(count);
        report.setTierUntil(NOW + hoursLeft * HOUR + 5);
        return report;
    }

    @BeforeClass
    public static void load() {
        texts = TestStrings.french();
    }

    @Test
    public void aTemporaryTierSaysTheFallenAndTheTimeLeft() {
        assertEquals(REASON + "\nVous êtes chez Les déchus, palier 1 sur 4.\n"
                        + "Pas de souci, une erreur peut arriver : vous retrouverez votre cercle dans 23 heures.\n" + TIER_SCOPE,
                ReportedText.tier(texts, report(1, 4, 23), NOW));
    }

    @Test
    public void theTierBeforeTheLastWarnsOfThe13thCircleWhateverTheirNumber() {
        final String warning = "\nAttention : à la prochaine chute, vous passerez au 13ème cercle.\n" + TIER_SCOPE;
        assertTrue(ReportedText.tier(texts, report(2, 3, 71), NOW).endsWith("dans 2 jours." + warning));
        assertTrue(ReportedText.tier(texts, report(4, 5, 719), NOW).endsWith(warning));
        assertFalse(ReportedText.tier(texts, report(2, 4, 71), NOW).contains("prochaine chute"));
    }

    @Test
    public void theLastTierIsThe13thCircleAndEnds() {
        assertEquals(REASON + "\nPalier 3 sur 3 : vous êtes au 13ème cercle. Vous en sortirez dans 180 jours.\n" + SCOPE,
                ReportedText.tier(texts, report(3, 3, 180 * 24), NOW));
    }

    @Test
    public void theShortLineSaysTheTier() {
        assertEquals("Vous tombez chez Les déchus (palier 2 sur 4) : les détails sont dans votre profil.",
                ReportedText.tierShort(texts, report(2, 4, 1)));
        assertEquals("Vous êtes placé au 13ème cercle (palier 4 sur 4) : les détails sont dans votre profil.",
                ReportedText.tierShort(texts, report(4, 4, 1)));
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
        final String text = ReportedText.tier(texts, report(1, 4, 0), NOW);
        assertTrue(text.contains("dans moins d'une heure"));
        assertFalse(text.contains("0 heure"));
    }
}
