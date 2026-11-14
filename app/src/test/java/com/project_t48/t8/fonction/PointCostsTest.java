package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;

import com.projectt48.T6.enums.enumRefReport;
import com.projectt48.T6.model.modelCircleRights;

import org.junit.Test;

import java.util.List;
import java.util.Map;

/** What an action costs the current account, as HiF sends it (APRES-TESTS.md §10). */
public class PointCostsTest {

    private static modelCircleRights rights(Map<String, Double> costs) {
        return new modelCircleRights("c", 1, false, false, 1, 1, 1, 1, List.of(), costs);
    }

    @Test
    public void theCostsAreReadFromTheRights() {
        final modelCircleRights origin = rights(Map.of("vote", 5.0, "place", 5.0, "report_user", 50.0));
        assertEquals(5.0, PointCosts.of(origin, PointCosts.VOTE), 1e-9);
        assertEquals(50.0, PointCosts.of(origin, PointCosts.report(enumRefReport.user)), 1e-9);
        assertEquals(50.0, PointCosts.places(origin, 10), 1e-9);
    }

    @Test
    public void anUnknownCostIsMinusOne() {
        assertEquals(-1, PointCosts.of(null, PointCosts.VOTE), 1e-9);
        assertEquals(-1, PointCosts.of(rights(Map.of()), PointCosts.VOTE), 1e-9);
        // rights from an older HiF, read without costs
        assertEquals(-1, PointCosts.of(new modelCircleRights("c", 1, false, false, 1, 1, 1, 1, List.of()), "vote"), 1e-9);
        assertEquals(-1, PointCosts.of(rights(null), "vote"), 1e-9);
        assertEquals(-1, PointCosts.places(null, 3), 1e-9);
    }
}
