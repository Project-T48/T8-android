package com.project_t48.t8.profile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.fonction.CircleRulesText.Rule;
import com.project_t48.t8.fonction.StringSource;
import com.project_t48.t8.profile.CircleRulesFormatter.Input;
import com.project_t48.t8.profile.CircleRulesFormatter.Summary;
import com.project_t48.t8.res.TestStrings;

import org.junit.BeforeClass;
import org.junit.Test;

/**
 * Les textes de l'écran Cercle : le nom, l'avertissement dans la seule colonne courante, les deux
 * colonnes d'avantages. Les phrases elles-mêmes sont vérifiées par {@code CircleRulesTextTest} ; ici on
 * vérifie ce qu'on écrit, et où.
 */
public class CircleRulesFormatterTest {

    private static final String WARNING = "attention vous avez 2 signalements pour cela vous avez été placé dans le 13ème cercle , "
            + "vos droits son restrain\n";
    private static final String IMAGES_5 = "intégrer des images de 5 mb dans les messages\n";
    private static final String IMAGES_9 = "intégrer des images de 9 mb dans les messages\n";
    private static final Rule NONE = new Rule(0, 0, 0, 0);

    private static StringSource texts;

    @BeforeClass
    public static void load() {
        texts = TestStrings.french();
    }

    private static Summary format(Input input) {
        return CircleRulesFormatter.format(texts, input);
    }

    @Test
    public void sansDonneesIlNYARienADecrire() {
        assertSame(Summary.EMPTY, format(null));
        assertEquals("", Summary.EMPTY.circleName());
        assertFalse(Summary.EMPTY.hasCurrent());
        assertFalse(Summary.EMPTY.hasLegacy());
    }

    @Test
    public void leNomDuCercleEstRepris() {
        assertEquals("Cercle des anciens", format(new Input("Cercle des anciens", 0, false, false, false, NONE, NONE)).circleName());
    }

    @Test
    public void unCercleSansNomEcritUnNomVide() {
        assertEquals("", format(new Input(null, 0, false, false, false, NONE, NONE)).circleName());
    }

    @Test
    public void desReglesVidesNeMontrentAucuneColonne() {
        final Summary summary = format(new Input("Cercle", 0, true, true, true, NONE, NONE));
        assertEquals("", summary.current());
        assertEquals("", summary.legacy());
        assertFalse(summary.hasCurrent());
        assertFalse(summary.hasLegacy());
    }

    @Test
    public void chaqueColonneEcritSesPropresValeurs() {
        final Summary summary = format(new Input("Cercle", 0, true, false, false, new Rule(5, 0, 0, 0), new Rule(9, 0, 0, 0)));
        assertEquals(IMAGES_5, summary.current());
        assertEquals(IMAGES_9, summary.legacy());
        assertTrue(summary.hasCurrent());
        assertTrue(summary.hasLegacy());
    }

    @Test
    public void lesDroitsDEnvoiSontCeuxDuCercleCourantPourLesDeuxColonnes() {
        // l'ancien cercle a une taille d'image mais le courant n'autorise pas les images : rien n'est écrit
        final Summary summary = format(new Input("Cercle", 0, false, false, false, NONE, new Rule(9, 0, 0, 0)));
        assertEquals("", summary.legacy());
    }

    @Test
    public void lAvertissementPrecedeLesAvantagesDeLaColonneCouranteSeulement() {
        final Summary summary = format(new Input("Cercle", 2, true, false, false, new Rule(5, 0, 0, 0), new Rule(9, 0, 0, 0)));
        assertEquals(WARNING + IMAGES_5, summary.current());
        assertEquals(IMAGES_9, summary.legacy());
    }

    @Test
    public void lAvertissementSeuleSuffitAMontrerLaColonneCourante() {
        final Summary summary = format(new Input("Cercle", 2, false, false, false, NONE, NONE));
        assertEquals(WARNING, summary.current());
        assertTrue(summary.hasCurrent());
        assertFalse(summary.hasLegacy());
    }

    @Test
    public void sansSanctionPasDAvertissement() {
        assertEquals(IMAGES_5, format(new Input("Cercle", 0, true, false, false, new Rule(5, 0, 0, 0), NONE)).current());
    }
}
