package com.project_t48.t8.map;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.model.modelCity;
import com.projectt48.T6.model.modelMessageLocation;
import com.projectt48.T7.api.maps;

/**
 * What a location sent in a group shows (HiF CARTE.md §4.1): always the city HiF read from the sender's IP, and the
 * precise position when the sender added it — the mini-map is then centred on it, closer, with a pin.
 */
public final class MessageLocationRules {

    /** The extension of the media of a location: what tells it from a file (HiF {@code MessageLocations}). */
    public static final String EXTENSION = "complexMap";

    /** The waits before asking again a location not recorded yet (the sender announces the message first). */
    static final long[] RETRIES_MS = {1_000, 2_000, 4_000};

    /** The zoom of a precise position: a few streets. */
    public static final double FINE_ZOOM = 15;

    private MessageLocationRules() {
    }

    /**
     * The words under the mini-map: « Lyon (FR) », « Lyon (FR) · position précise », or the precise position alone when
     * the IP said nothing.
     *
     * @param fineSuffix the words added for a precise position (« position précise »)
     */
    @NonNull
    public static String label(@Nullable modelMessageLocation location, @NonNull String fineSuffix) {
        if (location == null) return "";
        final String city = location.isLocated()
                ? location.getCity() + (location.getCountry().isEmpty() ? "" : " (" + location.getCountry() + ")") : "";
        if (!location.isFine()) return city;
        return city.isEmpty() ? fineSuffix : city + " · " + fineSuffix;
    }

    /** Is there anything to show? */
    public static boolean shows(@Nullable modelMessageLocation location) {
        return location != null && (location.isLocated() || location.isFine());
    }

    /**
     * The location as the mini-map draws a city: its words, its centre (the precise position when there is one), and
     * whether HiF serves the zone.
     */
    @NonNull
    public static modelCity asCity(@NonNull modelMessageLocation location, @NonNull String fineSuffix) {
        final modelCity city = new modelCity();
        city.setShared(true);
        city.setCity(label(location, fineSuffix));
        city.setCountry("");
        city.setLatitude(location.centreLatitude());
        city.setLongitude(location.centreLongitude());
        city.setKnown(location.isKnown());
        city.setSeenAt(location.getSentAt());
        return city;
    }

    /** Is this answer worth asking again: a location not recorded yet, with tries left? */
    static boolean retries(@Nullable String reason, int attempt) {
        return maps.REASON_NONE.equals(reason) && attempt < RETRIES_MS.length;
    }

    /** The zoom of the mini-map of this location. */
    public static double zoomOf(@NonNull modelMessageLocation location) {
        return location.isFine() ? FINE_ZOOM : CityRules.MINI_MAP_ZOOM;
    }
}
