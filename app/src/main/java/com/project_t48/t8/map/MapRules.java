package com.project_t48.t8.map;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.List;

/** What the map screen decides without the library (HiF APRES-TESTS.md §1). */
public final class MapRules {

    /** The zoom of the whole zone when there is nothing better (a country). */
    static final double ZONE_ZOOM = 5;

    private MapRules() {
    }

    /** The zoom that shows a circle of this radius around its centre on a phone. */
    public static double zoomFor(int radiusKm) {
        if (radiusKm <= 5) return 11.5;
        if (radiusKm <= 20) return 9.5;
        if (radiusKm <= 50) return 8.3;
        return 7.3;
    }

    /** The points as a GeoJSON feature collection, each with its {@code title} and {@code detail}. */
    @NonNull
    public static String featureCollection(@Nullable List<MapPoint> points) {
        final JsonArray features = new JsonArray();
        if (points != null) {
            for (MapPoint point : points) {
                if (point == null || !onEarth(point.latitude, point.longitude)) continue;
                final JsonObject geometry = new JsonObject();
                geometry.addProperty("type", "Point");
                final JsonArray coordinates = new JsonArray();
                // GeoJSON is longitude first
                coordinates.add(point.longitude);
                coordinates.add(point.latitude);
                geometry.add("coordinates", coordinates);
                final JsonObject properties = new JsonObject();
                properties.addProperty("title", point.title == null ? "" : point.title);
                properties.addProperty("detail", point.detail == null ? "" : point.detail);
                final JsonObject feature = new JsonObject();
                feature.addProperty("type", "Feature");
                feature.add("geometry", geometry);
                feature.add("properties", properties);
                features.add(feature);
            }
        }
        final JsonObject collection = new JsonObject();
        collection.addProperty("type", "FeatureCollection");
        collection.add("features", features);
        return collection.toString();
    }

    /** A position on Earth, and not the « 0, 0 » of a device that knows nothing. */
    public static boolean onEarth(double latitude, double longitude) {
        return latitude >= -90 && latitude <= 90 && longitude >= -180 && longitude <= 180
                && !(latitude == 0 && longitude == 0);
    }
}
