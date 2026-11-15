package com.project_t48.t8.map;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.model.modelCity;

/**
 * What the localisation shows of a city (HiF CARTE.md §3), kept apart from the views so that it can be tested: the
 * name, and whether a mini-map may be drawn.
 */
public final class CityRules {

    /** The zoom of a mini-map: a city and its surroundings. */
    public static final double MINI_MAP_ZOOM = 10;

    private CityRules() {
    }

    /** « Lyon (FR) », « Lyon », or an empty text for a city not known. */
    @NonNull
    public static String label(@Nullable modelCity city) {
        if (city == null || !city.isLocated()) return "";
        final String country = city.getCountry().strip();
        return country.isEmpty() ? city.getCity() : city.getCity() + " (" + country + ")";
    }

    /** Is there a city to show at all (shared, and known)? */
    public static boolean shows(@Nullable modelCity city) {
        return city != null && city.isShared() && city.isLocated();
    }

    /**
     * May a mini-map be drawn? HiF serves the zone of the city (CARTE.md, condition 2) and the map is offered (condition
     * 1); otherwise only the name is shown.
     */
    public static boolean drawsMap(@Nullable modelCity city, boolean mapOffered) {
        return mapOffered && shows(city) && city.isKnown() && MapRules.onEarth(city.getLatitude(), city.getLongitude());
    }
}
