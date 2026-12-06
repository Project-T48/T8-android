package com.project_t48.t8.map;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.projectt48.T6.model.modelMapZone;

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

    /** The zoom of a mini-map: a city and its surroundings (T8's display; the rules of the city are T7's). */
    public static final double MINI_MAP_ZOOM = 10;

    /**
     * A position on Earth, and not the « 0, 0 » of a device that knows nothing: T7's rule
     * ({@link com.projectt48.T7.map.CityRules#onEarth}, T7 1.16.0).
     */
    public static boolean onEarth(double latitude, double longitude) {
        return com.projectt48.T7.map.CityRules.onEarth(latitude, longitude);
    }

    /**
     * Is this position inside the rectangle of the zones HiF serves (a first check before HiF's own, which knows each
     * zone)? A zone without a rectangle lets everything through: HiF decides.
     */
    public static boolean inside(@NonNull modelMapZone zone, double latitude, double longitude) {
        if (zone.getWest() == 0 && zone.getSouth() == 0 && zone.getEast() == 0 && zone.getNorth() == 0) return true;
        return latitude >= zone.getSouth() && latitude <= zone.getNorth() && longitude >= zone.getWest()
                && longitude <= zone.getEast();
    }
}
