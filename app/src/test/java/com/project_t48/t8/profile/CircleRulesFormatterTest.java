package com.project_t48.t8.profile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.fonction.CircleRulesText.Rule;
import com.project_t48.t8.fonction.CircleRulesText.Tier;
import com.project_t48.t8.fonction.StringSource;
import com.project_t48.t8.profile.CircleRulesFormatter.Input;
import com.project_t48.t8.profile.CircleRulesFormatter.Summary;
import com.project_t48.t8.res.TestStrings;

import org.junit.BeforeClass;
import org.junit.Test;

/**
 * The texts of the « Cercle » screen: the name, the warning in the current column only, the two columns of benefits.
 * The sentences themselves are checked by {@code CircleRulesTextTest}; here what is written, and where, is checked.
 */
public class CircleRulesFormatterTest {

    private static final String WARNING = "Attention : vous êtes chez Les déchus, palier 2 sur 4. Vous lisez et écrivez partout, mais vos achats et les récompenses de votre cercle sont suspendus. Le dernier palier mène au 13ème cercle.\n";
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
        assertEquals("Cercle des anciens", format(new Input("Cercle des anciens", null, false, false, false, NONE)).circleName());
    }

    @Test
    public void unCercleSansNomEcritUnNomVide() {
        assertEquals("", format(new Input(null, null, false, false, false, NONE)).circleName());
    }

    @Test
    public void desReglesVidesNeMontrentRien() {
        final Summary summary = format(new Input("Cercle", null, true, true, true, NONE));
        assertEquals("", summary.current());
        assertFalse(summary.hasCurrent());
    }

    @Test
    public void lesDroitsSontEcrits() {
        final Summary summary = format(new Input("Cercle", null, true, false, false, new Rule(5, 0, 0, 0)));
        assertEquals(IMAGES_5, summary.current());
        assertTrue(summary.hasCurrent());
    }

    @Test
    public void lAvertissementPrecedeLesAvantages() {
        final Summary summary = format(new Input("Cercle", new Tier(2, 4), true, false, false, new Rule(5, 0, 0, 0)));
        assertEquals(WARNING + IMAGES_5, summary.current());
    }

    @Test
    public void lAvertissementSeulSuffitAMontrerLeBloc() {
        final Summary summary = format(new Input("Cercle", new Tier(2, 4), false, false, false, NONE));
        assertEquals(WARNING, summary.current());
        assertTrue(summary.hasCurrent());
    }

    @Test
    public void sansSanctionPasDAvertissement() {
        assertEquals(IMAGES_5, format(new Input("Cercle", null, true, false, false, new Rule(5, 0, 0, 0))).current());
    }
}
