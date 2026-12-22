package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.R;
import com.project_t48.t8.session.FakeUserDirectory;
import com.projectt48.T6.model.modelCircle;
import com.projectt48.T6.model.modelCircleRights;
import com.projectt48.T6.model.modelCirclePurchase;
import com.projectt48.T6.model.modelUserWs;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * A user's circle rights are those HiF computed (decision of 2026-11-09): the application reads them, it no longer
 * deduces them from their purchases. The directory is a fake.
 */
public class CompilCircleRuleTest {

    private static final long HOUR = 3_600_000L;

    private final FakeUserDirectory users = new FakeUserDirectory();

    private static modelCircle circle(String id, int lawLevel, long timeDisplays) {
        final modelCircle circle = new modelCircle();
        circle.setIdCircle(id);
        circle.setLawLevel(lawLevel);
        circle.setTimeDisplays(timeDisplays);
        return circle;
    }

    private static List<modelCircle> circles() {
        return Arrays.asList(circle("zero", 0, HOUR), circle("free", 1, 2 * HOUR), circle("gold", 3, 24 * HOUR));
    }

    /** Ada's rights according to HiF: she holds « free » and has bought the display time of « gold ». */
    private static modelCircleRights ada() {
        return new modelCircleRights("free", 1, false, false, 4 * HOUR, 2, 1, 5, List.of("imageMedia"));
    }

    private fonctionCompilCircleRule rule(String idUser, modelCircleRights rights) {
        return new fonctionCompilCircleRule(users, idUser, circles(), rights);
    }

    @Test
    public void lesDroitsDuCompteSontCeuxDeHiF() {
        users.add("ada", "Ada");
        final fonctionCompilCircleRule rule = rule("ada", ada());

        assertTrue(rule.isResolved());
        assertEquals("free", rule.getActualCircle().getIdCircle());
        assertEquals(1, rule.getLawnLevel());
        assertEquals("pas la valeur du cercle : celle que HiF a calculée", 4 * HOUR, rule.getTimeDisplayMessageRule());
        assertEquals(2, rule.getSizeRule());
        assertEquals(2L * 1024 * 1024, rule.getSizeRuleBytes());
        assertEquals(1, rule.getNumberRule());
        assertEquals(5, rule.getNumberUserConversRule());
        assertTrue(rule.infoCircleWs(R.integer.IMAGE, false));
        assertFalse(rule.infoCircleWs(R.integer.VIDEO, true));
    }

    @Test
    public void lesAchatsDuProfilNeComptentPlus() {
        final modelUserWs ada = users.add("ada", "Ada");
        final modelCirclePurchase gold = new modelCirclePurchase();
        gold.setIdCircle("gold");
        gold.setCircle(true);
        gold.setTimeDisplays(true);
        ada.setModelCirclePurchases(new ArrayList<>(Collections.singletonList(gold)));

        // without rights returned by HiF or a circle held in the profile, nothing is deduced from the flags
        final fonctionCompilCircleRule rule = rule("ada", null);
        assertFalse(rule.isResolved());
        assertNull(rule.getActualCircle());
        assertEquals(0, rule.getTimeDisplayMessageRule());
        assertEquals(0, rule.getLawnLevel());
    }

    @Test
    public void unAutreUtilisateurAPourCercleEtDureeCeQueDitSonProfil() {
        final modelUserWs bob = users.add("bob", "Bob");
        bob.setIdCircle("gold");
        bob.setTimeDisplay(24 * HOUR);
        final fonctionCompilCircleRule rule = rule("bob", null);

        assertTrue(rule.isResolved());
        assertEquals("gold", rule.getActualCircle().getIdCircle());
        assertEquals(3, rule.getLawnLevel());
        assertEquals(24 * HOUR, rule.getTimeDisplayMessageRule());
        assertEquals("les droits d'envoi ne regardent que le compte connecté", 0, rule.getSizeRule());
    }

    @Test
    public void unProfilInconnuEstDemandeEtRienNEstInvente() {
        final fonctionCompilCircleRule rule = rule("alice", null);

        assertEquals(Collections.singletonList("alice"), users.requested);
        assertFalse(rule.isResolved());
        assertNull(rule.getActualCircle());
        assertEquals(0, rule.getTimeDisplayMessageRule());
        assertTrue("la valeur par défaut de l'appelant", rule.infoCircleWs(R.integer.IMAGE, true));
    }

    @Test
    public void unCercleQueLeCatalogueNeConnaitPasNEstPasResolu() {
        users.add("ada", "Ada");
        final fonctionCompilCircleRule rule = new fonctionCompilCircleRule(users, "ada", null, ada());

        assertNull(rule.getActualCircle());
        assertFalse(rule.isResolved());
        assertEquals("les droits restent ceux de HiF", 4 * HOUR, rule.getTimeDisplayMessageRule());
    }
}
