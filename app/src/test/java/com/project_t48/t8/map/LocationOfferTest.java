package com.project_t48.t8.map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.enums.enumGroupContent;
import com.projectt48.T6.model.modelCircleRights;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T7.api.maps;

import org.junit.After;
import org.junit.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;

/**
 * T8 offers a location only where HiF would take it (BUGS-2026-12-01.md §2, HiF CARTE.md §2 and §4.1): the map of the
 * group's server, the group's restriction, the purchase « contenus complexes », the city read from the address.
 */
public class LocationOfferTest {

    @After
    public void forget() {
        LocationOffer.forget();
    }

    private static modelGroup group(enumGroupContent... forbidden) {
        final modelGroup group = new modelGroup();
        group.setIdGroup("g1");
        group.setForbiddenContent(forbidden.length == 0 ? EnumSet.noneOf(enumGroupContent.class)
                : EnumSet.of(forbidden[0], forbidden));
        return group;
    }

    private static modelCircleRights rights(boolean complexContent, boolean fallen) {
        return new modelCircleRights("c1", 1, false, fallen, 0, 0, 0, 0, List.of(), Map.of(), complexContent);
    }

    private static final LocationOffer.ComplexRight HELD = LocationOffer.ComplexRight.HELD;

    @Test
    public void offeredWhereTheMapIsOfferedTheGroupAllowsItAndThePurchaseIsHeld() {
        assertEquals(LocationOffer.Verdict.OFFERED, LocationOffer.of(group(), true, HELD));
        assertTrue(LocationOffer.of(group(enumGroupContent.image), true, HELD).offered());
    }

    @Test
    public void notOfferedWhenTheServerSwitchedItsMapOff() {
        assertEquals(LocationOffer.Verdict.MAP_OFF, LocationOffer.of(group(), false, HELD));
        assertFalse(LocationOffer.of(group(), false, HELD).offered());
    }

    @Test
    public void notOfferedWhenTheGroupForbidsLocations() {
        // HiF adds what it switched off to every group's restriction: a group of a favourite carries its switch
        assertEquals(LocationOffer.Verdict.GROUP_FORBIDS,
                LocationOffer.of(group(enumGroupContent.location), true, HELD));
    }

    @Test
    public void notOfferedWithoutThePurchase() {
        // owner, 2026-12-06: « Oui, la masquer »; rights not read yet do not say HiF would take it either
        for (LocationOffer.ComplexRight right : new LocationOffer.ComplexRight[]{LocationOffer.ComplexRight.FOR_SALE,
                LocationOffer.ComplexRight.CLOSED, LocationOffer.ComplexRight.NOT_READ}) {
            assertEquals(right.name(), LocationOffer.Verdict.NOT_BOUGHT, LocationOffer.of(group(), true, right));
        }
    }

    @Test
    public void theConditionsAreCheckedInHiFsOrder() {
        // insertMessageLocation: the map, then the group's restriction, then the purchase
        assertEquals(LocationOffer.Verdict.MAP_OFF, LocationOffer.of(group(enumGroupContent.location), false,
                LocationOffer.ComplexRight.FOR_SALE));
        assertEquals(LocationOffer.Verdict.GROUP_FORBIDS, LocationOffer.of(group(enumGroupContent.location), true,
                LocationOffer.ComplexRight.FOR_SALE));
    }

    @Test
    public void nothingIsOfferedWithoutAGroup() {
        assertEquals(LocationOffer.Verdict.NO_GROUP, LocationOffer.of(null, true, HELD));
        assertEquals(LocationOffer.Verdict.NO_GROUP, LocationOffer.of(new modelGroup(), true, HELD));
    }

    @Test
    public void everyVerdictHasItsWordsForTheLog() {
        for (LocationOffer.Verdict verdict : LocationOffer.Verdict.values()) {
            assertFalse(LocationOffer.describe(verdict).isBlank());
        }
    }

    @Test
    public void thePurchaseOfComplexContents() {
        assertEquals(LocationOffer.ComplexRight.NOT_READ, LocationOffer.complexRight(null));
        assertEquals(LocationOffer.ComplexRight.HELD, LocationOffer.complexRight(rights(true, false)));
        assertEquals(LocationOffer.ComplexRight.FOR_SALE, LocationOffer.complexRight(rights(false, false)));
    }

    @Test
    public void aFallenAccountHasNothingToBuy() {
        assertEquals(LocationOffer.ComplexRight.CLOSED, LocationOffer.complexRight(rights(false, true)));
        // bought before falling: still held
        assertEquals(LocationOffer.ComplexRight.HELD, LocationOffer.complexRight(rights(true, true)));
    }

    @Test
    public void aServerThatFoundNoCityGetsThePrecisePositionFirst() {
        assertFalse(LocationOffer.preciseFirst(""));
        assertTrue(LocationOffer.heard("", false, maps.REASON_LOCATED));
        assertTrue(LocationOffer.preciseFirst(""));
        // heard once is enough
        assertFalse(LocationOffer.heard("", false, maps.REASON_LOCATED));
    }

    @Test
    public void eachServerIsKeptApart() {
        LocationOffer.heard("https://other.example", false, maps.REASON_LOCATED);
        assertTrue(LocationOffer.preciseFirst("https://other.example"));
        assertFalse(LocationOffer.preciseFirst(""));
        assertFalse(LocationOffer.preciseFirst(null));
    }

    @Test
    public void aCityFoundAgainUnticksThePrecisePosition() {
        LocationOffer.heard("", false, maps.REASON_LOCATED);
        // a precise position recorded says nothing of the city
        assertFalse(LocationOffer.heard("", true, null));
        assertTrue(LocationOffer.preciseFirst(""));
        assertTrue(LocationOffer.heard("", false, null));
        assertFalse(LocationOffer.preciseFirst(""));
    }

    @Test
    public void otherRefusalsChangeNothing() {
        assertFalse(LocationOffer.heard("", false, maps.REASON_COMPLEX));
        assertFalse(LocationOffer.heard("", false, maps.REASON_DISABLED));
        assertFalse(LocationOffer.preciseFirst(""));
    }
}
