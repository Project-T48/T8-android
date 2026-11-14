package com.project_t48.t8.position;

import com.project_t48.t8.map.MapPoint;
import com.projectt48.T6.model.modelSharedPosition;
import com.projectt48.T7.api.positions;

import org.junit.After;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** The positions shared in a group, as the phone keeps and shows them (HiF APRES-TESTS.md §1). */
public class PositionRulesTest {

    private static final long NOW = 1_763_100_000_000L;

    private static modelSharedPosition at(String idUser, double latitude, long until, boolean stopped) {
        return new modelSharedPosition("g1", idUser, latitude, 2.35, 10f, NOW, until, "once", stopped);
    }

    @After
    public void tearDown() {
        SharedPositionsCache.clear();
    }

    @Test
    public void onlyARefusalForGoodEndsAFollow() {
        assertTrue(PositionRules.endsTheSharing(positions.REASON_DISABLED));
        assertTrue(PositionRules.endsTheSharing(positions.REASON_FORBIDDEN));
        assertTrue(PositionRules.endsTheSharing(positions.REASON_ACCESS));
        assertFalse(PositionRules.endsTheSharing("connexion"));
        assertFalse(PositionRules.endsTheSharing(null));
    }

    @Test
    public void thePointsCarryTheNameAndTheEnd() {
        // bob's phone knew nothing: « 0, 0 » is left out
        final modelSharedPosition nowhere = new modelSharedPosition("g1", "bob", 0, 0, 0f, NOW, NOW + 1000, "once", false);
        final List<MapPoint> points = PositionRules.points(List.of(at("ana", 48.85, NOW + 1000, false), nowhere),
                String::toUpperCase, until -> "until " + until);
        assertEquals(1, points.size());
        assertEquals("ANA", points.get(0).title);
        assertEquals("until " + (NOW + 1000), points.get(0).detail);
    }

    @Test
    public void theCacheFollowsTheAlertsAndForgetsTheEnded() {
        final List<String> told = new ArrayList<>();
        final SharedPositionsCache.Listener listener = told::add;
        SharedPositionsCache.listen(listener);
        try {
            SharedPositionsCache.apply(at("ana", 48.85, NOW + 60_000, false));
            SharedPositionsCache.apply(at("bob", 48.80, NOW + 1_000, false));
            assertEquals(2, SharedPositionsCache.of("g1", NOW).size());
            // bob's sharing ended, then ana stopped
            assertEquals(1, SharedPositionsCache.of("g1", NOW + 2_000).size());
            SharedPositionsCache.apply(at("ana", 48.85, NOW, true));
            assertTrue(SharedPositionsCache.of("g1", NOW + 2_000).isEmpty());
            assertEquals(List.of("g1", "g1", "g1"), told);
        } finally {
            SharedPositionsCache.forget(listener);
        }
    }

    @Test
    public void whatHiFGivesReplacesWhatWasKnown() {
        SharedPositionsCache.apply(at("ana", 48.85, NOW + 60_000, false));
        SharedPositionsCache.replace("g1", List.of(at("cleo", 45.0, NOW + 60_000, false), at("dan", 45.0, NOW, true)));
        final List<modelSharedPosition> shown = SharedPositionsCache.of("g1", NOW);
        assertEquals(1, shown.size());
        assertEquals("cleo", shown.get(0).idUser());
        SharedPositionsCache.apply(null);
        assertTrue(SharedPositionsCache.of("g9", NOW).isEmpty());
    }
}
