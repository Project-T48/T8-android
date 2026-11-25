package com.project_t48.t8.fonction;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.enumClass.enumParamCircle;
import com.project_t48.t8.res.TestStrings;
import com.projectt48.T6.enums.enumRefCircleCommon;
import com.projectt48.T6.model.modelCirclePurchase;

import org.junit.BeforeClass;
import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

/**
 * Les libellés de la boutique de cercles se lisent par le nom d'une valeur d'énumération, plus par
 * sa position dans un tableau de ressources (RS-40) : ajouter une valeur à l'une des énumérations
 * sans écrire son libellé fait échouer ce test, au lieu d'afficher le texte d'un autre article.
 */
public class PurchaseLabelsTest {

    private static StringSource texts;

    @BeforeClass
    public static void load() {
        texts = TestStrings.french();
    }

    @Test
    public void unCercleAnnonceAuPlusLesCinqArticlesQueLApplicationNomme() {
        assertArrayEquals(new enumRefCircleCommon[0], PurchaseLabels.items(0));
        assertArrayEquals(new enumRefCircleCommon[0], PurchaseLabels.items(-3));
        assertArrayEquals(new enumRefCircleCommon[]{enumRefCircleCommon.sizeExtraUser, enumRefCircleCommon.numberExtraUser},
                PurchaseLabels.items(2));
        assertEquals(4, PurchaseLabels.items(4).length);
        // the real-time connections, fifth item (HiF beta-59)
        assertEquals(5, PurchaseLabels.items(5).length);
        // un serveur qui annonce davantage d'articles que l'application n'en connaît
        assertEquals(5, PurchaseLabels.items(99).length);
    }

    @Test
    public void lesArticlesSontDansLOrdreDeLEcran() {
        assertArrayEquals(new enumRefCircleCommon[]{
                        enumRefCircleCommon.sizeExtraUser, enumRefCircleCommon.numberExtraUser,
                        enumRefCircleCommon.numberUserConvers, enumRefCircleCommon.timeDisplay,
                        enumRefCircleCommon.liveConnections},
                PurchaseLabels.items(5));
    }

    @Test
    public void chaqueArticleADesLibelleQuiLuiEstPropre() {
        assertEquals("Taille d'envoi lié a ce cercle", texts.string(PurchaseLabels.item(enumRefCircleCommon.sizeExtraUser)));
        assertEquals("Nombre de médias lié par ce cercle", texts.string(PurchaseLabels.item(enumRefCircleCommon.numberExtraUser)));
        assertEquals("Nombre d'utilisateurs par forum private lié à ce cercle",
                texts.string(PurchaseLabels.item(enumRefCircleCommon.numberUserConvers)));
        assertEquals("Temps de d'affichage lié à ce cercle", texts.string(PurchaseLabels.item(enumRefCircleCommon.timeDisplay)));
        assertEquals("Connexions en temps réel (instances favorites) liées à ce cercle",
                texts.string(PurchaseLabels.item(enumRefCircleCommon.liveConnections)));
    }

    @Test
    public void toutesLesReferencesSaufLeCercleSontNommees() {
        final Set<Integer> seen = new HashSet<>();
        for (enumRefCircleCommon reference : enumRefCircleCommon.values()) {
            final int label = PurchaseLabels.item(reference);
            if (reference == enumRefCircleCommon.circle) {
                // le cercle n'est pas un article : il porte le nom du cercle, pas un libellé
                assertEquals(0, label);
            } else {
                assertNotEquals("libellé manquant pour " + reference, 0, label);
                assertTrue("libellé partagé par deux articles : " + reference, seen.add(label));
            }
        }
        assertEquals(0, PurchaseLabels.item(null));
    }

    @Test
    public void chaqueDroitADeblocageALaLigneQuiLuiEstPropre() {
        assertEquals("-la modification de vos messages", texts.string(PurchaseLabels.reward("modifMessage")));
        assertEquals("-l'envoi d'image dans les group", texts.string(PurchaseLabels.reward("imageMedia")));
        assertEquals("-l'envoi de son dans les group", texts.string(PurchaseLabels.reward("sonMedia")));
        assertEquals("-l'envoi de video dans les group", texts.string(PurchaseLabels.reward("videoMedia")));
        assertEquals("-la creation de group protected", texts.string(PurchaseLabels.reward("createProtectedGroup")));
        assertEquals("-la creation de group private", texts.string(PurchaseLabels.reward("createPrivateGroup")));
        // the reward went away with HiF beta-24 (the complex-content purchase): no label any more
        assertEquals(0, PurchaseLabels.reward("createSurvey"));
    }

    @Test
    public void tousLesDroitsDeLEnumerationSontNommes() {
        final Set<Integer> seen = new HashSet<>();
        for (enumParamCircle param : enumParamCircle.values()) {
            final int label = PurchaseLabels.reward(param.name());
            assertNotEquals("ligne manquante pour " + param, 0, label);
            assertTrue("ligne partagée par deux droits : " + param, seen.add(label));
        }
    }

    @Test
    public void unDroitInconnuNAjouteRien() {
        // un serveur plus récent que l'application envoie un droit qu'elle ne connaît pas
        assertEquals(0, PurchaseLabels.reward("teleportation"));
        assertEquals(0, PurchaseLabels.reward(null));
        assertEquals(0, PurchaseLabels.reward(""));
    }

    @Test
    public void unArticleEstAcheteSelonLeDrapeauDeSonCercle() {
        final modelCirclePurchase circle = new modelCirclePurchase();
        circle.setTimeDisplays(true);
        assertTrue(PurchaseLabels.owned(circle, enumRefCircleCommon.timeDisplay));
        assertFalse(PurchaseLabels.owned(circle, enumRefCircleCommon.sizeExtraUser));
        assertFalse("le cercle n'est pas un article", PurchaseLabels.owned(circle, enumRefCircleCommon.circle));
        assertFalse(PurchaseLabels.owned(null, enumRefCircleCommon.timeDisplay));
    }

    @Test
    public void chaqueRefusDuServeurASonMessage() {
        assertEquals("Pas assez de points dépensables", texts.string(PurchaseLabels.refusal("points")));
        assertEquals("Cet article est déjà acheté dans ce cercle", texts.string(PurchaseLabels.refusal("owned")));
        assertEquals("Ce cercle est au-dessus du vôtre", texts.string(PurchaseLabels.refusal("above")));
        assertEquals("Pas d'achat pendant un bannissement au 13ème cercle", texts.string(PurchaseLabels.refusal("circle13")));
        final Set<Integer> seen = new HashSet<>();
        for (String code : new String[]{"status", "circle", "above", "owned", "points"}) {
            assertTrue("message partagé : " + code, seen.add(PurchaseLabels.refusal(code)));
        }
        assertEquals("un code inconnu, le réseau ou la base", PurchaseLabels.refusal("sql"), PurchaseLabels.refusal(null));
        assertEquals(PurchaseLabels.refusal("sql"), PurchaseLabels.refusal("var"));
    }

    /** Defect D21 of the tests of 2026-11-25: two refusals of HiF fell on the generic message or a wrong one. */
    @Test
    public void lIdentiteVenueDUnAutreMaitreEtLeDroitDejaAcquisOntLeurMessage() {
        assertEquals("Les achats se font sur votre serveur maître, pas sur celui-ci",
                texts.string(PurchaseLabels.refusal("notMaster")));
        assertTrue(PurchaseLabels.refusal("notMaster") != PurchaseLabels.refusal("sql"));
        assertEquals("Vous avez déjà le droit « contenus complexes »",
                texts.string(PurchaseLabels.complexRefusal("owned")));
        assertEquals(PurchaseLabels.refusal("points"), PurchaseLabels.complexRefusal("points"));
        assertEquals(PurchaseLabels.refusal("notMaster"), PurchaseLabels.complexRefusal("notMaster"));
        assertEquals(PurchaseLabels.refusal(null), PurchaseLabels.complexRefusal(null));
    }
}
