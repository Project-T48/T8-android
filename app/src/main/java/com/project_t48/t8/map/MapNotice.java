package com.project_t48.t8.map;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.model.modelMapZone;
import com.projectt48.T7.map.CityRules;

import java.util.List;

/**
 * What the big map says over itself (owner, 2026-12-06: « un système indiquant clairement que HiF ne couvre pas la zone
 * de demande au lieu d'induire en erreur l'user sur un possible bug »). A map opened where HiF serves no tiles stayed an
 * empty grey page, centred on the user's city, and looked like a map that failed to load. Now it says so, and it opens
 * on HiF's own zone instead. The coverage itself is T7's rule ({@link CityRules#coverage}, T7 1.17.0); this class only
 * picks the sentence. Pure: tested on the JVM.
 */
public final class MapNotice {

    /** The sentence over the map. */
    public enum Kind {
        /** HiF has no tiles at all: only the points. */
        NO_TILES,
        /** The place the map was opened on (an event, a location) is outside HiF's zones. */
        OUTSIDE_PLACE,
        /** Choosing a place while the user is outside HiF's zones: the map opens on them. */
        OUTSIDE_PICK,
        /** The user's city is outside HiF's zones: the map opens on them. */
        OUTSIDE_HERE,
        /** Choosing a place: how. */
        PICK_HELP,
        /** Nothing to say. */
        NONE
    }

    private MapNotice() {
    }

    /**
     * @param zone    what HiF said of its map, or {@code null} when it could not be read
     * @param asked   the places the map was opened on (its centre, or its points); empty: none
     * @param picking true while the user chooses a place
     */
    @NonNull
    public static Kind of(@Nullable modelMapZone zone, @NonNull List<double[]> asked, boolean picking) {
        if (zone != null && !zone.isTiles()) return Kind.NO_TILES;
        if (!asked.isEmpty() && allOutside(zone, asked)) return Kind.OUTSIDE_PLACE;
        if (asked.isEmpty() && CityRules.coverageHere(zone) == CityRules.Coverage.OUTSIDE) {
            return picking ? Kind.OUTSIDE_PICK : Kind.OUTSIDE_HERE;
        }
        return picking ? Kind.PICK_HELP : Kind.NONE;
    }

    /**
     * True when the map must not open on the user's city: HiF does not serve it, the map opens on HiF's own zone.
     */
    public static boolean awayFromHere(@Nullable modelMapZone zone) {
        return CityRules.coverageHere(zone) == CityRules.Coverage.OUTSIDE;
    }

    /** True when no place asked is in HiF's zones (one inside is enough: the map shows something). */
    static boolean allOutside(@Nullable modelMapZone zone, @NonNull List<double[]> asked) {
        for (double[] place : asked) {
            if (CityRules.coverage(zone, place[0], place[1]) != CityRules.Coverage.OUTSIDE) return false;
        }
        return true;
    }

    /** « Montréal (CA) », « Montréal », or {@code fallback} when HiF did not place the user. */
    @NonNull
    public static String here(@Nullable modelMapZone zone, @NonNull String fallback) {
        if (zone == null || !zone.isLocated() || zone.getCity() == null || zone.getCity().isBlank()) return fallback;
        final String country = zone.getCountry() == null ? "" : zone.getCountry().strip();
        return country.isEmpty() ? zone.getCity() : zone.getCity() + " (" + country + ")";
    }

    /** The names of HiF's zones (« Bretagne, Normandie »), or {@code fallback} when HiF gave none. */
    @NonNull
    public static String served(@Nullable modelMapZone zone, @NonNull String fallback) {
        if (zone == null || zone.getZoneName() == null || zone.getZoneName().isBlank()) return fallback;
        return zone.getZoneName().strip();
    }
}
