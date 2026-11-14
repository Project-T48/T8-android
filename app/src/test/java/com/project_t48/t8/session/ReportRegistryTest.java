package com.project_t48.t8.session;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.model.modelReportedUser;

import org.junit.Test;

import java.util.Arrays;

/**
 * Les bannissements du 13ème cercle tels que HiF les a décidés : qui est banni, et jusqu'à quand. L'horloge est celle
 * du test.
 */
public class ReportRegistryTest {

    private static final long HOUR = 3_600_000L;

    private long now = 1_000_000 * HOUR;
    private final ReportRegistry registry = new ReportRegistry(() -> now);

    /** A report as HiF gives it: the level it reached at {@code since}, and the end it decided (24 h, 72 h, a week, for good). */
    private static modelReportedUser report(String idUser, int level, long since) {
        final modelReportedUser report = new modelReportedUser();
        report.setIdUserReported(idUser);
        report.setNumberReport(level);
        report.setLastDateReport(since);
        report.setBanLevel(level);
        report.setBannedSince(since);
        report.setBannedUntil(level >= 4 ? modelReportedUser.FOREVER : since + new long[]{0, 24, 72, 168}[level] * HOUR);
        return report;
    }

    @Test
    public void unUtilisateurSansSignalementN_estPasExpulse() {
        assertFalse(registry.isSuspended("alice"));
        assertNull(registry.find("alice"));
    }

    @Test
    public void unSignalementExpulsePendantVingtQuatreHeures() {
        registry.put(report("alice", 1, now - 23 * HOUR));
        assertTrue(registry.isSuspended("alice"));

        now += 2 * HOUR;
        assertFalse(registry.isSuspended("alice"));
    }

    @Test
    public void deuxSignalementsExpulsentPendantSoixanteDouzeHeures() {
        registry.put(report("alice", 2, now - 71 * HOUR));
        assertTrue(registry.isSuspended("alice"));

        now += 2 * HOUR;
        assertFalse(registry.isSuspended("alice"));
    }

    @Test
    public void troisSignalementsExpulsentPendantUneSemaine() {
        registry.put(report("alice", 3, now - 167 * HOUR));
        assertTrue(registry.isSuspended("alice"));

        now += 2 * HOUR;
        assertFalse(registry.isSuspended("alice"));
    }

    @Test
    public void auQuatriemeSignalementL_expulsionEstDefinitive() {
        registry.put(report("alice", 4, 0));
        assertTrue(registry.isSuspended("alice"));
    }

    @Test
    public void putRemplaceLeSignalementDuMemeUtilisateur() {
        registry.put(report("alice", 1, 0));
        final modelReportedUser latest = report("alice", 2, 0);
        registry.put(latest);
        registry.put(report("bob", 1, 0));

        assertSame(latest, registry.find("alice"));
        assertEquals(2f, registry.find("alice").getNumberReport(), 0f);
    }

    @Test
    public void replaceAllRemplaceLaListeAuLieuDeLAjouter() {
        registry.put(report("alice", 4, 0));
        registry.replaceAll(Arrays.asList(report("bob", 4, 0)));

        assertNull(registry.find("alice"));
        assertTrue(registry.isSuspended("bob"));
    }

    @Test
    public void replaceAllAvecUneListeNulleNeChangeRien() {
        registry.put(report("alice", 4, 0));
        registry.replaceAll(null);
        assertTrue(registry.isSuspended("alice"));
    }

    @Test
    public void unSignalementSansIdentifiantNeDesignePersonneEtNeFaitPasLever() {
        registry.put(report(null, 4, 0));
        registry.put(report("alice", 1, now));

        assertNull(registry.find(null));
        assertFalse(registry.isSuspended(null));
        assertTrue(registry.isSuspended("alice"));
    }

    @Test
    public void clearOublieTousLesSignalements() {
        registry.put(report("alice", 4, 0));
        registry.clear();
        assertFalse(registry.isSuspended("alice"));
    }
}
