package com.project_t48.t8.map;

/**
 * Where the controls laid on the map go (part 7, T9's map), without Android: the label of a touched point and the zoom.
 */
final class MapOverlayRules {

    /** A zoom this close to a bound counts as the bound (the camera stops a hair short of it). */
    static final double ZOOM_EPSILON = 0.01;

    private MapOverlayRules() {
    }

    /** The top left corner of a label, in the map's pixels. */
    record Place(float left, float top) {
    }

    /**
     * The label of a point: centred above its pin, {@code gap} above it, kept {@code margin} inside the map's width;
     * under the point when there is no room above {@code topLimit} (the system bar).
     *
     * @param pointX    where the point is on the map
     * @param pinHeight the height of the pin above the point
     */
    static Place label(float pointX, float pointY, float pinHeight, float gap, float width, float height,
                       float mapWidth, float margin, float topLimit) {
        final float right = mapWidth - width - margin;
        final float left = right < margin ? margin : Math.max(margin, Math.min(pointX - width / 2f, right));
        final float above = pointY - pinHeight - gap - height;
        return new Place(left, above >= topLimit ? above : pointY + gap);
    }

    /** May the map come closer: not at its largest zoom yet. */
    static boolean canZoomIn(double zoom, double maxZoom) {
        return zoom < maxZoom - ZOOM_EPSILON;
    }

    /** May the map go further: not at its smallest zoom yet. */
    static boolean canZoomOut(double zoom, double minZoom) {
        return zoom > minZoom + ZOOM_EPSILON;
    }
}
