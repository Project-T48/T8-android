package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;

import com.project_t48.t8.fonction.CircleRulesText.Rule;
import com.project_t48.t8.res.TestStrings;

import org.junit.BeforeClass;
import org.junit.Test;

/**
 * Les phrases de l'écran Cercle : quelles lignes s'écrivent, dans quel ordre, avec quels accords. Les
 * textes sont ceux de {@code strings.xml} (voir {@link TestStrings}), donc une faute de placeholder
 * ou d'accord dans le fichier fait échouer ce test.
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
        // la taille d'une image n'est dite que si le cercle permet les images
        assertEquals("", advantages(false, false, false, new Rule(5, 0, 0, 0)));
    }

    @Test
    public void laDureeDUnMediaEstEnMinutes() {
        // 90 secondes valent une minute entière ; 0 minute n'est jamais annoncé « 0 minutes » à tort : la ligne
        // dit « 1 minute », au singulier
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
    public void lAvertissementDitLeNiveauQueHiFADonne() {
        assertEquals("Attention : vous êtes au 13ème cercle (niveau 4 sur 4). Vous gardez votre connexion, mais vous ne lisez et n'écrivez plus qu'avec ses membres et ceux qui ont choisi de le voir.\n", CircleRulesText.warning(texts, 4));
        assertEquals("Attention : vous êtes au 13ème cercle (niveau 1 sur 4). Vous gardez votre connexion, mais vous ne lisez et n'écrivez plus qu'avec ses membres et ceux qui ont choisi de le voir.\n", CircleRulesText.warning(texts, 1));
    }

    @Test
    public void uneDureeAbsurdeNeDebordePasEnNegatif() {
        // Long.MAX_VALUE millisecondes font plus d'heures que n'en tient un entier
        final String text = advantages(false, false, false, new Rule(0, Long.MAX_VALUE, 0, 0));
        assertEquals("Afficher des messages de : 2147483647 heures\n", text);
    }
}
