package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.session.FakeUserDirectory;
import com.project_t48.t8.session.ReportRegistry;
import com.projectt48.T6.model.modelCircle;
import com.projectt48.T6.model.modelCirclePurchase;
import com.projectt48.T6.model.modelReportedUser;
import com.projectt48.T6.model.modelUserWs;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Les droits d'un utilisateur d'après ses achats de cercle et ses expulsions. L'annuaire est un faux :
 * la règle ne lit que le profil qu'il rend, et le demande s'il manque.
 */
public class CompilCircleRuleTest {

    private static final long HOUR = 3_600_000L;
    private static final String BANNED = "5tV79Qge";

    private final FakeUserDirectory users = new FakeUserDirectory();
    private final ReportRegistry reports = new ReportRegistry();

    private static modelCircle circle(String id, int lawLevel, long timeDisplays) {
        final modelCircle circle = new modelCircle();
        circle.setIdCircle(id);
        circle.setLawLevel(lawLevel);
        circle.setTimeDisplays(timeDisplays);
        return circle;
    }

    /**
     * Le premier cercle, celui de repli (le deuxième), un cercle payant, et celui des expulsés.
     */
    private static List<modelCircle> circles() {
        return Arrays.asList(
                circle("zero", 0, HOUR),
                circle("free", 1, 2 * HOUR),
                circle("gold", 3, 24 * HOUR),
                circle(BANNED, 0, HOUR / 2));
    }

    private static modelCirclePurchase purchaseOf(String idCircle) {
        final modelCirclePurchase purchase = new modelCirclePurchase();
        purchase.setIdCircle(idCircle);
        purchase.setCircle(true);
        purchase.setTimeDisplays(true);
        return purchase;
    }

    private modelUserWs userWithPurchase(String id, String idCircle) {
        final modelUserWs user = users.add(id, id);
        user.setModelCirclePurchases(new ArrayList<>(Collections.singletonList(purchaseOf(idCircle))));
        return user;
    }

    private fonctionCompilCircleRule rule(String idUser) {
        return new fonctionCompilCircleRule(users, idUser, reports, circles(), null);
    }

    private void report(String idUser, float count, long lastDate) {
        final modelReportedUser report = new modelReportedUser();
        report.setIdUserReported(idUser);
        report.setNumberReport(count);
        report.setLastDateReport(lastDate);
        reports.put(report);
    }

    @Test
    public void unProfilInconnuEstDemandeEtLesReglesRetombentSurLeCercleDeRepli() {
        final fonctionCompilCircleRule rule = rule("alice");

        assertEquals(Collections.singletonList("alice"), users.requested);
        assertFalse(rule.isResolved());
        assertEquals("free", rule.getActualCircle().getIdCircle());
        assertEquals(2 * HOUR, rule.getTimeDisplayMessageRule());
    }

    @Test
    public void unProfilConnuNeSeDemandePas() {
        users.add("alice", "Alice");
        final fonctionCompilCircleRule rule = rule("alice");

        assertTrue(users.requested.isEmpty());
        assertTrue(rule.isResolved());
    }

    @Test
    public void unCercleAcheteDevientLeCercleActuelEtDonneSesDroits() {
        userWithPurchase("alice", "gold");
        final fonctionCompilCircleRule rule = rule("alice");

        assertEquals("gold", rule.getActualCircle().getIdCircle());
        assertEquals(3, rule.getLawnLevel());
        assertEquals(24 * HOUR, rule.getTimeDisplayMessageRule());
    }

    @Test
    public void unUtilisateurExpulseN_aQueLesDroitsDuCercleDesExpulses() {
        userWithPurchase("alice", "gold");
        report("alice", 4, 0);
        final fonctionCompilCircleRule rule = rule("alice");

        assertEquals(BANNED, rule.getActualCircle().getIdCircle());
        assertEquals(0, rule.getLawnLevel());
        assertEquals(HOUR / 2, rule.getTimeDisplayMessageRule());
    }

    @Test
    public void uneExpulsionPasseeRendLesDroitsDuCercleAchete() {
        userWithPurchase("alice", "gold");
        // un signalement vieux de dix jours : 24 h d'expulsion, depuis longtemps finies
        report("alice", 1, System.currentTimeMillis() - 240 * HOUR);
        final fonctionCompilCircleRule rule = rule("alice");

        assertEquals("gold", rule.getActualCircle().getIdCircle());
    }

    @Test
    public void l_expulsionDUnAutreNeChangeRienPourSoi() {
        userWithPurchase("alice", "gold");
        report("bob", 4, 0);

        assertEquals("gold", rule("alice").getActualCircle().getIdCircle());
    }

    @Test
    public void sansListeDeCerclesIlN_yAPasDeCercleEtLesValeursParDefautServent() {
        users.add("alice", "Alice");
        final fonctionCompilCircleRule rule =
                new fonctionCompilCircleRule(users, "alice", reports, null, null);

        assertNull(rule.getActualCircle());
        assertFalse(rule.isResolved());
        assertEquals(2, rule.getSizeRule());
        assertEquals(0, rule.getLawnLevel());
    }
}
