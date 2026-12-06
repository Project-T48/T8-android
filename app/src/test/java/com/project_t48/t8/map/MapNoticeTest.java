package com.project_t48.t8.map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.model.modelMapZone;

import org.junit.Test;

import java.util.List;

/** The big map says when HiF does not cover the place (owner, 2026-12-06), instead of looking broken. */
public class MapNoticeTest {

    private static final double[] LYON = {45.76, 4.84};
    private static final double[] MONTREAL = {45.50, -73.57};

    /** HiF serves France; the caller is in Lyon or in Montréal. */
    private static modelMapZone france(boolean tiles, double[] here) {
        final modelMapZone zone = new modelMapZone();
        zone.setWest(-4);
        zone.setEast(9);
        zone.setSouth(41);
        zone.setNorth(51);
        zone.setTiles(tiles);
        zone.setZoneName("France");
        if (here != null) {
            zone.setLocated(true);
            zone.setLatitude(here[0]);
            zone.setLongitude(here[1]);
            zone.setCity(here == LYON ? "Lyon" : "Montréal");
            zone.setCountry(here == LYON ? "FR" : "CA");
        }
        return zone;
    }

    @Test
    public void aCallerOutsideHifsZoneIsToldSoAndTheMapOpensOnTheZone() {
        final modelMapZone zone = france(true, MONTREAL);
        assertEquals(MapNotice.Kind.OUTSIDE_HERE, MapNotice.of(zone, List.of(), false));
        assertEquals(MapNotice.Kind.OUTSIDE_PICK, MapNotice.of(zone, List.of(), true));
        assertTrue(MapNotice.awayFromHere(zone));
        assertEquals("Montréal (CA)", MapNotice.here(zone, "votre ville"));
        assertEquals("France", MapNotice.served(zone, "ses propres zones"));
    }

    @Test
    public void aCallerInsideSeesNothingButTheHelpWhenChoosing() {
        final modelMapZone zone = france(true, LYON);
        assertEquals(MapNotice.Kind.NONE, MapNotice.of(zone, List.of(), false));
        assertEquals(MapNotice.Kind.PICK_HELP, MapNotice.of(zone, List.of(), true));
        assertFalse(MapNotice.awayFromHere(zone));
    }

    @Test
    public void aPlaceAskedOutsideIsToldEvenForACallerInside() {
        final modelMapZone zone = france(true, LYON);
        assertEquals(MapNotice.Kind.OUTSIDE_PLACE, MapNotice.of(zone, List.of(MONTREAL), false));
        assertEquals("one inside is enough", MapNotice.Kind.NONE, MapNotice.of(zone, List.of(MONTREAL, LYON), false));
        assertEquals("a place asked wins over the caller's city", MapNotice.Kind.NONE,
                MapNotice.of(france(true, MONTREAL), List.of(LYON), false));
    }

    @Test
    public void noTilesAtAllComesFirstAndNothingKnownSaysNothing() {
        assertEquals(MapNotice.Kind.NO_TILES, MapNotice.of(france(false, MONTREAL), List.of(MONTREAL), false));
        assertEquals("HiF not read: HiF decides", MapNotice.Kind.NONE, MapNotice.of(null, List.of(MONTREAL), false));
        assertEquals("not placed by its IP", MapNotice.Kind.NONE, MapNotice.of(france(true, null), List.of(), false));
        assertEquals("votre ville", MapNotice.here(france(true, null), "votre ville"));
        assertEquals("ses propres zones", MapNotice.served(new modelMapZone(), "ses propres zones"));
    }
}
