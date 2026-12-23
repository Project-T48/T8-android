package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;

import com.project_t48.t8.fonction.CircleRulesText.Rule;
import com.project_t48.t8.res.TestStrings;

import org.junit.BeforeClass;
import org.junit.Test;

/**
 * The sentences of the « Cercle » screen: which lines are written, in what order, with which agreements. The texts
 * are those of {@code strings.xml} (see {@link TestStrings}), so a placeholder or agreement mistake in the file makes
 * this test fail.
 */
public class CircleRulesTextTest {

    private static StringSource texts;

    private static final long HOUR = 3_600_000L;
    private static final long MINUTE = 60_000L;

    @BeforeClass
    public static void load() {
        texts = TestStrings.french();
    }

    private static String advantages(boolean images, boolean videos, boolean sounds, Rule rule) {
        return CircleRulesText.advantages(texts, images, videos, sounds, rule);
    }

    @Test
    public void uneRegleVideNEcritRien() {
        assertEquals("", advantages(true, true, true, new Rule(0, 0, 0, 0)));
    }

    @Test
    public void lesImagesDisentLeurTaille() {
        assertEquals("intégrer des images de 5 mb dans les messages\n", advantages(true, false, false, new Rule(5, 0, 0, 0)));
    }

    @Test
    public void sansLeDroitOnNeDitRienDesMedias() {
        // the size of an image is only told if the circle allows images
        assertEquals("", advantages(false, false, false, new Rule(5, 0, 0, 0)));
    }

    @Test
    public void laDureeDUnMediaEstEnMinutes() {
        // 90 seconds count as one whole minute; 0 minutes is never wrongly announced « 0 minutes »: the line says « 1
        // minute », in the singular
        assertEquals("intégrer des vidéos de 1 minute dans les messages\nAfficher des messages de : 0 heure\n",
                advantages(false, true, false, new Rule(0, 90_000L, 0, 0)));
        assertEquals("intégrer des sons de 5 minutes dans les messages\nAfficher des messages de : 0 heure\n",
                advantages(false, false, true, new Rule(0, 5 * MINUTE, 0, 0)));
    }

    @Test
    public void laDureeDAffichageEstEnHeures() {
        assertEquals("Afficher des messages de : 24 heures\n", advantages(false, false, false, new Rule(0, 24 * HOUR, 0, 0)));
        assertEquals("Afficher des messages de : 1 heure\n", advantages(false, false, false, new Rule(0, HOUR, 0, 0)));
    }

    @Test
    public void lesNomsQuiSuiventUnNombreSAccordent() {
        assertEquals("Le nombre de médias par message peut-être de 1 média\n", advantages(false, false, false, new Rule(0, 0, 1, 0)));
        assertEquals("Le nombre de médias par message peut-être de 3 médias\n", advantages(false, false, false, new Rule(0, 0, 3, 0)));
        assertEquals("créer des groupes privés de : 1 personne\n", advantages(false, false, false, new Rule(0, 0, 0, 1)));
        assertEquals("créer des groupes privés de : 10 personnes\n", advantages(false, false, false, new Rule(0, 0, 0, 10)));
    }

    @Test
    public void toutesLesLignesSontDansLOrdreDeLEcran() {
        assertEquals(
                "intégrer des images de 5 mb dans les messages\n"
                        + "intégrer des vidéos de 120 minutes dans les messages\n"
                        + "intégrer des sons de 120 minutes dans les messages\n"
                        + "Le nombre de médias par message peut-être de 3 médias\n"
                        + "créer des groupes privés de : 10 personnes\n"
                        + "Afficher des messages de : 2 heures\n",
                advantages(true, true, true, new Rule(5, 2 * HOUR, 3, 10)));
    }

    @Test
    public void theWarningSaysTheTierAndOnlyTheLastOneIsThe13thCircle() {
        assertEquals("Attention : vous êtes au 13ème cercle (palier 4 sur 4). Vous vivez à part, avec les seuls comptes du 13ème cercle : tous les avantages des Maîtres, sans achat, sans vote ni signalement, et vos points sont figés jusqu'à votre sortie.\n",
                CircleRulesText.warning(texts, new CircleRulesText.Tier(4, 4)));
        assertEquals("Attention : vous êtes chez Les déchus, palier 4 sur 5. Vous lisez et écrivez partout, mais vos achats et les récompenses de votre cercle sont suspendus. Le dernier palier mène au 13ème cercle.\n",
                CircleRulesText.warning(texts, new CircleRulesText.Tier(4, 5)));
    }

    @Test
    public void uneDureeAbsurdeNeDebordePasEnNegatif() {
        // Long.MAX_VALUE milliseconds make more hours than an integer can hold
        final String text = advantages(false, false, false, new Rule(0, Long.MAX_VALUE, 0, 0));
        assertEquals("Afficher des messages de : 2147483647 heures\n", text);
    }
}
