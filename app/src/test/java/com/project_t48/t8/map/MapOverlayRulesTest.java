package com.project_t48.t8.map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The controls of the map as T9's (part 7, owner 2026-12-01: « comme la carte du web »): label, zoom, pin. */
public class MapOverlayRulesTest {

    @Test
    public void theLabelStandsCentredAboveThePin() {
        final MapOverlayRules.Place place = MapOverlayRules.label(500, 800, 66, 12, 200, 60, 1080, 16, 100);
        assertEquals(400, place.left(), 0);
        // above the pin and its gap: 800 - 66 - 12 - 60
        assertEquals(662, place.top(), 0);
    }

    @Test
    public void theLabelStaysInsideTheMap() {
        assertEquals("at the start", 16, MapOverlayRules.label(20, 800, 66, 12, 200, 60, 1080, 16, 100).left(), 0);
        assertEquals("at the end", 1080 - 200 - 16,
                MapOverlayRules.label(1070, 800, 66, 12, 200, 60, 1080, 16, 100).left(), 0);
        assertEquals("wider than the map", 16, MapOverlayRules.label(500, 800, 66, 12, 2000, 60, 1080, 16, 100).left(), 0);
    }

    @Test
    public void withoutRoomAboveTheLabelGoesUnderThePoint() {
        final MapOverlayRules.Place place = MapOverlayRules.label(500, 150, 66, 12, 200, 60, 1080, 16, 100);
        assertEquals(162, place.top(), 0);
    }

    @Test
    public void theZoomFadesAtItsBounds() {
        assertTrue(MapOverlayRules.canZoomIn(12, 22));
        assertFalse(MapOverlayRules.canZoomIn(22, 22));
        assertFalse("a hair short of the bound", MapOverlayRules.canZoomIn(21.995, 22));
        assertTrue(MapOverlayRules.canZoomOut(3, 0));
        assertFalse(MapOverlayRules.canZoomOut(0, 0));
    }

    @Test
    public void thePinIsTheDropOfT9() {
        // the corner of a 24 px square turned by 45°, below the centre of its circle
        assertEquals(16.97, MapPin.tipBelowCentre(12), 0.01);
        // the 32 px of T9's marker, with the room of the shadow above
        assertEquals(32.97, MapPin.heightDp(), 0.01);
        assertEquals(0x59, MapPin.SHADOW_COLOR >>> 24);
    }
}
