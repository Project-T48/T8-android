package com.project_t48.t8.map;

import androidx.annotation.NonNull;

/**
 * A point the map shows: a group placed around the user, or an event of a group (HiF APRES-TESTS.md §1). Plain fields
 * so that a list of them travels in an intent as JSON.
 */
public final class MapPoint {

    public double latitude;
    public double longitude;
    public String title = "";
    /** A second line: the distance, the date. */
    public String detail = "";

    public MapPoint() {
    }

    public MapPoint(double latitude, double longitude, @NonNull String title, @NonNull String detail) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.title = title;
        this.detail = detail;
    }
}
