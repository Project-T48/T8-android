package com.project_t48.t8.map;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** The map screen's decisions without the library (HiF APRES-TESTS.md §1). */
public class MapRulesTest {

    @Test
    public void aWiderRadiusZoomsOut() {
        double previous = Double.MAX_VALUE;
        for (int radius : new int[]{5, 20, 50, 100}) {
            final double zoom = MapRules.zoomFor(radius);
            assertTrue("radius " + radius, zoom < previous);
            previous = zoom;
        }
        assertTrue(MapRules.zoomFor(1000) > 0);
    }

    @Test
    public void theFeaturesAreLongitudeFirstWithTheirTexts() {
        final String json = MapRules.featureCollection(List.of(new MapPoint(48.85, 2.35, "Lecture", "12 km")));
        final JsonObject collection = JsonParser.parseString(json).getAsJsonObject();
        assertEquals("FeatureCollection", collection.get("type").getAsString());
        final JsonArray features = collection.getAsJsonArray("features");
        assertEquals(1, features.size());
        final JsonObject feature = features.get(0).getAsJsonObject();
        final JsonArray coordinates = feature.getAsJsonObject("geometry").getAsJsonArray("coordinates");
        assertEquals(2.35, coordinates.get(0).getAsDouble(), 0);
        assertEquals(48.85, coordinates.get(1).getAsDouble(), 0);
        assertEquals("Lecture", feature.getAsJsonObject("properties").get("title").getAsString());
        assertEquals("12 km", feature.getAsJsonObject("properties").get("detail").getAsString());
    }

    @Test
    public void pointsWithoutAPlaceAreLeftOut() {
        final List<MapPoint> points = new ArrayList<>(Arrays.asList(
                new MapPoint(0, 0, "nowhere", ""),
                new MapPoint(91, 2, "beyond the pole", ""),
                null,
                new MapPoint(-33.9, 151.2, "Sydney", "")));
        final JsonArray features = JsonParser.parseString(MapRules.featureCollection(points)).getAsJsonObject()
                .getAsJsonArray("features");
        assertEquals(1, features.size());
        assertEquals(0, JsonParser.parseString(MapRules.featureCollection(null)).getAsJsonObject()
                .getAsJsonArray("features").size());
    }

    @Test
    public void aMissingTextBecomesEmpty() {
        final MapPoint point = new MapPoint();
        point.latitude = 45;
        point.longitude = 5;
        point.title = null;
        point.detail = null;
        final JsonObject properties = JsonParser.parseString(MapRules.featureCollection(List.of(point))).getAsJsonObject()
                .getAsJsonArray("features").get(0).getAsJsonObject().getAsJsonObject("properties");
        assertEquals("", properties.get("title").getAsString());
        assertEquals("", properties.get("detail").getAsString());
    }

    @Test
    public void onlyRealPositionsAreOnEarth() {
        assertTrue(MapRules.onEarth(48.85, 2.35));
        assertTrue(MapRules.onEarth(0, 2));
        assertFalse(MapRules.onEarth(0, 0));
        assertFalse(MapRules.onEarth(90.1, 0));
        assertFalse(MapRules.onEarth(10, -180.5));
    }
}
