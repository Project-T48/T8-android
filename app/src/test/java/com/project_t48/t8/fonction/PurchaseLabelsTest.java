package com.project_t48.t8.fonction;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.R;
import com.project_t48.t8.enumClass.enumParamCircle;
import com.project_t48.t8.res.TestStrings;
import com.projectt48.T6.enums.enumRefCircleCommon;
import com.projectt48.T6.model.modelCircleRights;

import org.junit.BeforeClass;
import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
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
        assertEquals("Taille d’un média", texts.string(PurchaseLabels.item(enumRefCircleCommon.sizeExtraUser)));
        assertEquals("Médias par message", texts.string(PurchaseLabels.item(enumRefCircleCommon.numberExtraUser)));
        assertEquals("Membres d’un groupe privé", texts.string(PurchaseLabels.item(enumRefCircleCommon.numberUserConvers)));
        assertEquals("Durée d’affichage des messages", texts.string(PurchaseLabels.item(enumRefCircleCommon.timeDisplay)));
        assertEquals("Connexions en temps réel", texts.string(PurchaseLabels.item(enumRefCircleCommon.liveConnections)));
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
        assertEquals("• Modifier vos messages", texts.string(PurchaseLabels.reward("modifMessage")));
        assertEquals("• Envoyer des images dans les groupes", texts.string(PurchaseLabels.reward("imageMedia")));
        assertEquals("• Envoyer des sons dans les groupes", texts.string(PurchaseLabels.reward("sonMedia")));
        assertEquals("• Envoyer des vidéos dans les groupes", texts.string(PurchaseLabels.reward("videoMedia")));
        assertEquals("• Créer des groupes protégés", texts.string(PurchaseLabels.reward("createProtectedGroup")));
        assertEquals("• Créer des groupes privés", texts.string(PurchaseLabels.reward("createPrivateGroup")));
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
    public void laDureeSeLitEnHeures() {
        assertEquals("2 h", PurchaseLabels.hours(7_200_000L));
        assertEquals("48 h", PurchaseLabels.hours(172_800_000L));
        assertEquals("1 h 30", PurchaseLabels.hours(5_400_000L));
        assertEquals("1 h 05", PurchaseLabels.hours(3_900_000L));
        assertEquals("45 min", PurchaseLabels.hours(2_700_000L));
        assertEquals("0 min", PurchaseLabels.hours(-5));
    }

    /** « Maître ou déchu » only when the rights say so (T7 ItemOffer.blockedByStatus): HiF refuses others too. */
    @Test
    public void unRefusDeStatutNeDitMaitreOuDechuQueSiCEstLeCas() {
        assertEquals(PurchaseLabels.refusal("status"), PurchaseLabels.blocked(rights(true, false)));
        assertEquals(PurchaseLabels.refusal("status"), PurchaseLabels.blocked(rights(false, true)));
        assertEquals(R.string.purchase_spendable_blocked, PurchaseLabels.blocked(rights(false, false)));
        assertEquals(R.string.purchase_spendable_blocked, PurchaseLabels.blocked(null));
    }

    private static modelCircleRights rights(boolean master, boolean fallen) {
        return new modelCircleRights("c", 1, master, fallen, 0, 0, 0, 0, List.of(), Map.of(), false, 0);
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
