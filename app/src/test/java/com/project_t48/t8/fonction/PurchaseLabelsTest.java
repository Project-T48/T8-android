package com.project_t48.t8.fonction;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.enumClass.enumParamCircle;
import com.project_t48.t8.res.TestStrings;
import com.projectt48.T6.enums.enumRefCircleCommon;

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
    public void unCercleAnnonceAuPlusLesQuatreArticlesQueLApplicationNomme() {
        assertArrayEquals(new enumRefCircleCommon[0], PurchaseLabels.items(0));
        assertArrayEquals(new enumRefCircleCommon[0], PurchaseLabels.items(-3));
        assertArrayEquals(new enumRefCircleCommon[]{enumRefCircleCommon.sizeExtraUser, enumRefCircleCommon.numberExtraUser},
                PurchaseLabels.items(2));
        assertEquals(4, PurchaseLabels.items(4).length);
        // un serveur qui annonce davantage d'articles que l'application n'en connaît
        assertEquals(4, PurchaseLabels.items(99).length);
    }

    @Test
    public void lesArticlesSontDansLOrdreDeLEcran() {
        assertArrayEquals(new enumRefCircleCommon[]{
                        enumRefCircleCommon.sizeExtraUser, enumRefCircleCommon.numberExtraUser,
                        enumRefCircleCommon.numberUserConvers, enumRefCircleCommon.timeDisplay},
                PurchaseLabels.items(4));
    }

    @Test
    public void chaqueArticleADesLibelleQuiLuiEstPropre() {
        assertEquals("Taille d'envoi lié a ce cercle", texts.string(PurchaseLabels.item(enumRefCircleCommon.sizeExtraUser)));
        assertEquals("Nombre de médias lié par ce cercle", texts.string(PurchaseLabels.item(enumRefCircleCommon.numberExtraUser)));
        assertEquals("Nombre d'utilisateurs par forum private lié à ce cercle",
                texts.string(PurchaseLabels.item(enumRefCircleCommon.numberUserConvers)));
        assertEquals("Temps de d'affichage lié à ce cercle", texts.string(PurchaseLabels.item(enumRefCircleCommon.timeDisplay)));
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
}
