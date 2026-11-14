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

    private static final String WARNING = "Attention : vous êtes au 13ème cercle (niveau 2 sur 4). Vous gardez votre connexion, mais vous ne lisez et n'écrivez plus qu'avec ses membres et ceux qui ont choisi de le voir.\n";
    private static final String IMAGES_5 = "intégrer des images de 5 mb dans les messages\n";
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
    }

    @Test
    public void leNomDuCercleEstRepris() {
        assertEquals("Cercle des anciens", format(new Input("Cercle des anciens", 0, false, false, false, NONE)).circleName());
    }

    @Test
    public void unCercleSansNomEcritUnNomVide() {
        assertEquals("", format(new Input(null, 0, false, false, false, NONE)).circleName());
    }

    @Test
    public void desReglesVidesNeMontrentRien() {
        final Summary summary = format(new Input("Cercle", 0, true, true, true, NONE));
        assertEquals("", summary.current());
        assertFalse(summary.hasCurrent());
    }

    @Test
    public void lesDroitsSontEcrits() {
        final Summary summary = format(new Input("Cercle", 0, true, false, false, new Rule(5, 0, 0, 0)));
        assertEquals(IMAGES_5, summary.current());
        assertTrue(summary.hasCurrent());
    }

    @Test
    public void lAvertissementPrecedeLesAvantages() {
        final Summary summary = format(new Input("Cercle", 2, true, false, false, new Rule(5, 0, 0, 0)));
        assertEquals(WARNING + IMAGES_5, summary.current());
    }

    @Test
    public void lAvertissementSeulSuffitAMontrerLeBloc() {
        final Summary summary = format(new Input("Cercle", 2, false, false, false, NONE));
        assertEquals(WARNING, summary.current());
        assertTrue(summary.hasCurrent());
    }

    @Test
    public void sansSanctionPasDAvertissement() {
        assertEquals(IMAGES_5, format(new Input("Cercle", 0, true, false, false, new Rule(5, 0, 0, 0))).current());
    }
}
