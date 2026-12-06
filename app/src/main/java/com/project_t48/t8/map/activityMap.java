package com.project_t48.t8.map;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.PointF;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.widget.AppCompatButton;
import androidx.core.widget.TextViewCompat;

import com.google.android.material.snackbar.Snackbar;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.design.ActionButton;
import com.project_t48.t8.design.Ambiance;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.StateBanner;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.InstanceContents;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.shell.SystemBars;
import com.projectt48.T6.model.modelMapZone;
import com.projectt48.T7.records.result;

import org.maplibre.android.MapLibre;
import org.maplibre.android.camera.CameraUpdateFactory;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.geometry.LatLngBounds;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.MapView;
import org.maplibre.android.maps.Style;
import org.maplibre.android.maps.UiSettings;
import org.maplibre.android.module.http.HttpRequestUtil;
import org.maplibre.android.style.layers.Property;
import org.maplibre.android.style.layers.PropertyFactory;
import org.maplibre.android.style.layers.SymbolLayer;
import org.maplibre.android.style.sources.GeoJsonSource;
import org.maplibre.geojson.Feature;
import org.maplibre.geojson.Point;


import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


/**
 * The map (HiF APRES-TESTS.md §1): MapLibre draws the vector tiles, the style and the labels HiF serves itself — T8
 * calls no outside service — with the points it is given (the events of a group, a rendezvous). The attributions HiF
 * gives are always shown. A tap on a point says what it is.
 *
 * <p>Opened with {@link #pick}, it places one point instead (the rendezvous place of an event, CARTE.md §4.2): a tap
 * puts it there, « choose this place » gives it back.
 *
 * <p>v2 (HiF INTERFACE-V2-PARTIES.md, part 7; owner, 2026-12-01: « comme la carte du web »): T9's map. Each point is a
 * pin of the ambiance ({@link MapPin}); a tap on it shows its name in a label of strong glass above the pin, which
 * follows the map; the zoom and the attributions are on the strong glass; the state is in the state banner; the title
 * in a pill. The map lies under the system bars, the controls are kept away from them.
 */
public class activityMap extends activityBase {

    private static final String EXTRA_TITLE = "title";
    private static final String EXTRA_POINTS = "points";
    private static final String EXTRA_LATITUDE = "latitude";
    private static final String EXTRA_LONGITUDE = "longitude";
    private static final String EXTRA_RADIUS = "radius";
    private static final String EXTRA_PICK = "pick";
    /** The place chosen in the {@link #pick} mode, as doubles in the result. */
    public static final String RESULT_LATITUDE = "pickedLatitude";
    public static final String RESULT_LONGITUDE = "pickedLongitude";

    private static final String SOURCE = "t8-points";
    private static final String PINS = "t8-points-pins";
    private static final String PIN = "t8-pin";
    /** The room between a label and the top of its pin, as T9's 6 px. */
    private static final int LABEL_GAP_DP = 6;
    /** A label takes at most this share of the map's width. */
    private static final float LABEL_WIDTH = 0.7f;
    /** A zoom button that can do nothing more, as T9's {@code opacity: .35}. */
    private static final float ZOOM_DISABLED_ALPHA = 0.35f;

    private static final Gson GSON = new Gson();

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private MapView mapView;
    @Nullable
    private MapLibreMap map;
    private View overlay;
    private StateBanner status;
    private TextView attribution;
    private TextView label;
    private LinearLayout zoom;
    private Button zoomIn;
    private Button zoomOut;
    /** The point whose label is shown, or {@code null}. */
    @Nullable
    private LatLng labelled;
    private List<MapPoint> points = new ArrayList<>();
    private GeoJsonSource source;
    private boolean picking;
    private Button choose;
    private modelMapZone zone;

    /**
     * The map with these points.
     *
     * @param radiusKm the radius to show around the centre, or 0 to fit the points
     */
    @NonNull
    public static Intent intent(@NonNull Context context, @NonNull String title, @NonNull List<MapPoint> points,
                                double centreLatitude, double centreLongitude, int radiusKm) {
        return new Intent(context, activityMap.class)
                .putExtra(EXTRA_TITLE, title)
                .putExtra(EXTRA_POINTS, GSON.toJson(points))
                .putExtra(EXTRA_LATITUDE, centreLatitude)
                .putExtra(EXTRA_LONGITUDE, centreLongitude)
                .putExtra(EXTRA_RADIUS, radiusKm);
    }

    /**
     * The map to place one point on, starting from this one when there is one; the result carries
     * {@link #RESULT_LATITUDE} and {@link #RESULT_LONGITUDE}.
     */
    @NonNull
    public static Intent pick(@NonNull Context context, @NonNull String title, @Nullable Double latitude,
                              @Nullable Double longitude) {
        final List<MapPoint> start = new ArrayList<>();
        if (latitude != null && longitude != null && MapRules.onEarth(latitude, longitude)) {
            start.add(new MapPoint(latitude, longitude, title, ""));
        }
        return intent(context, title, start, 0, 0, 0).putExtra(EXTRA_PICK, true);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        picking = getIntent().getBooleanExtra(EXTRA_PICK, false);
        MapLibre.getInstance(getApplicationContext());
        HttpRequestUtil.setOkHttpClient(MapHttp.client(this));
        try {
            final List<MapPoint> read = GSON.fromJson(getIntent().getStringExtra(EXTRA_POINTS),
                    new TypeToken<List<MapPoint>>() { }.getType());
            if (read != null) points = read;
        } catch (JsonParseException unreadable) {
            points = new ArrayList<>();
        }
        final String title = getIntent().getStringExtra(EXTRA_TITLE);
        setTitle(title == null ? getString(R.string.map_title) : title);

        setContentView(R.layout.activity_map);
        final View root = findViewById(R.id.map_root);
        overlay = findViewById(R.id.map_overlay);
        SystemBars.padContent(root, overlay);
        final Look look = Look.of(this);
        final TextView titleView = findViewById(R.id.map_title);
        titleView.setText(getTitle());
        titleView.setBackground(look.micro(true));
        mapView = findViewById(R.id.map_view);
        status = findViewById(R.id.map_status);
        status.show(StateBanner.Kind.LOADING, getString(R.string.map_loading));
        attribution = findViewById(R.id.map_attribution);
        attribution.setBackground(look.control());
        label = findViewById(R.id.map_label);
        label.setBackground(look.control());
        label.setOnClickListener(v -> hideLabel());

        zoom = findViewById(R.id.map_zoom);
        zoom.setBackground(look.control());
        zoomIn = zoomButton(look, "+", R.string.map_zoom_in);
        final View line = new View(this);
        line.setBackgroundColor(look.color(R.color.v2_hairline));
        zoom.addView(line, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                getResources().getDimensionPixelSize(R.dimen.v2_hairline)));
        zoomOut = zoomButton(look, "\u2212", R.string.map_zoom_out);
        zoomIn.setOnClickListener(v -> zoomBy(1));
        zoomOut.setOnClickListener(v -> zoomBy(-1));
        // shown with the map, not over a map that could not be drawn
        zoom.setVisibility(View.GONE);

        if (picking) {
            choose = findViewById(R.id.map_choose);
            ActionButton.dress(choose, WaveWindow.Kind.MAIN);
            choose.setVisibility(View.VISIBLE);
            choose.setEnabled(!points.isEmpty());
            choose.setOnClickListener(v -> chosen());
        }

        mapView.onCreate(savedInstanceState);
        mapView.getMapAsync(this::ready);
    }

    @Override
    protected boolean drawsBehindSystemBars() {
        // the map goes under the bars, its controls are kept away from them (SystemBars.padContent)
        return true;
    }

    /** A button of the zoom: its sign, read by its description; the ambiance under the finger. */
    @NonNull
    private Button zoomButton(@NonNull Look look, @NonNull String sign, @StringRes int description) {
        // no style: the theme's button style would tint the glass with the primary colour and add its own sizes
        final Button button = new AppCompatButton(this, null, 0);
        button.setText(sign);
        button.setContentDescription(getString(description));
        TextViewCompat.setTextAppearance(button, R.style.TextAppearance_T8_V2_Title);
        button.setTextColor(look.color(R.color.v2_text));
        button.setGravity(Gravity.CENTER);
        button.setPadding(0, 0, 0, 0);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setStateListAnimator(null);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(Ambiance.withAlpha(look.ambiance().accent(),
                0x40)), null, new ColorDrawable(Color.WHITE)));
        final int side = getResources().getDimensionPixelSize(R.dimen.v2_touch);
        zoom.addView(button, new LinearLayout.LayoutParams(side, side));
        return button;
    }

    private void zoomBy(int steps) {
        if (map == null) return;
        map.animateCamera(steps > 0 ? CameraUpdateFactory.zoomIn() : CameraUpdateFactory.zoomOut());
    }

    /** Each zoom button fades when it can do nothing more, as on the web. */
    private void updateZoom() {
        if (map == null) return;
        final double now = map.getCameraPosition().zoom;
        setZoomEnabled(zoomIn, MapOverlayRules.canZoomIn(now, map.getMaxZoomLevel()));
        setZoomEnabled(zoomOut, MapOverlayRules.canZoomOut(now, map.getMinZoomLevel()));
    }

    private static void setZoomEnabled(@NonNull Button button, boolean enabled) {
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : ZOOM_DISABLED_ALPHA);
    }

    private void ready(@NonNull MapLibreMap map) {
        this.map = map;
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        final Context app = getApplicationContext();
        worker.execute(() -> {
            final result<modelMapZone> zone = t8Client.get(app).maps().zone(idUser);
            final String style = MapStyle.get(app);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (!zone.successful() && InstanceContents.REASON_DISABLED.equals(zone.reason())) {
                    // switched off since the start: the screens that lead here stop offering it
                    InstanceContents.mapRefused(app, "", "selectMapZone");
                    status.show(StateBanner.Kind.EMPTY, getString(R.string.map_disabled));
                    return;
                }
                show(map, zone.successful() ? zone.value() : null, style);
            });
        });
    }

    /** Reads the zone and the style again after a failure, the banner turning back to loading meanwhile. */
    private void retry(@NonNull MapLibreMap map) {
        status.show(StateBanner.Kind.LOADING, getString(R.string.map_loading));
        ready(map);
    }

    private void show(@NonNull MapLibreMap map, @Nullable modelMapZone zone, @Nullable String style) {
        this.zone = zone;
        final String credit = zone == null || zone.getAttribution() == null ? "" : zone.getAttribution();
        attribution.setText(credit);
        attribution.setVisibility(credit.isEmpty() ? View.GONE : View.VISIBLE);
        if (style == null) {
            // the style could not be read: the banner offers to read it again (owner, 2026-12-01)
            status.show(StateBanner.Kind.ERROR, getString(R.string.map_unavailable), getString(R.string.map_retry),
                    () -> retry(map));
            return;
        }
        // what HiF's map covers, said in words (owner, 2026-12-06): never an empty map that looks like a failure
        final MapNotice.Kind notice = MapNotice.of(zone, asked(), picking);
        final String served = MapNotice.served(zone, getString(R.string.map_zone_unnamed));
        android.util.Log.i(MapNotice.class.getSimpleName(), "carte ouverte : " + notice + " ; zone de HiF « " + served
                + " », ville " + MapNotice.here(zone, "?"));
        switch (notice) {
            case NO_TILES -> status.show(StateBanner.Kind.EMPTY, getString(R.string.map_no_tiles));
            case OUTSIDE_PLACE -> status.show(StateBanner.Kind.EMPTY, getString(R.string.map_outside_place, served));
            case OUTSIDE_PICK -> status.show(StateBanner.Kind.EMPTY, getString(R.string.map_outside_pick, served));
            case OUTSIDE_HERE -> status.show(StateBanner.Kind.EMPTY, getString(R.string.map_outside_here,
                    MapNotice.here(zone, getString(R.string.map_here_unnamed)), served));
            case PICK_HELP -> status.show(StateBanner.Kind.EMPTY, getString(R.string.map_pick_help));
            case NONE -> status.hide();
        }
        // as on the web, the attributions HiF gives are the only ones; MapLibre's stay when HiF gave none
        final UiSettings settings = map.getUiSettings();
        settings.setLogoEnabled(false);
        settings.setAttributionEnabled(credit.isEmpty());
        map.setStyle(new Style.Builder().fromJson(style), loaded -> {
            addPoints(loaded);
            place(map, zone);
            map.addOnMapClickListener(point -> picking ? picked(point) : tapped(map, point));
            map.addOnCameraMoveListener(this::placeLabel);
            map.addOnCameraIdleListener(this::updateZoom);
            zoom.setVisibility(View.VISIBLE);
            updateZoom();
            keepClear(settings);
        });
    }

    /** MapLibre's compass under the zoom, its attribution button (when shown) away from the system bars. */
    private void keepClear(@NonNull UiSettings settings) {
        zoom.post(() -> {
            if (isFinishing() || isDestroyed()) return;
            final int space = getResources().getDimensionPixelSize(R.dimen.v2_space_s);
            final int[] zoomAt = new int[2];
            final int[] mapAt = new int[2];
            zoom.getLocationInWindow(zoomAt);
            mapView.getLocationInWindow(mapAt);
            final int top = zoomAt[1] - mapAt[1] + zoom.getHeight() + space;
            final int end = mapView.getWidth() - (zoomAt[0] - mapAt[0] + zoom.getWidth());
            settings.setCompassMargins(0, top, end, 0);
            settings.setAttributionMargins(overlay.getPaddingLeft() + space, 0, 0, overlay.getPaddingBottom() + space);
        });
    }

    /** The pick mode: the tap places the point (one at a time). */
    private boolean picked(@NonNull LatLng where) {
        if (!MapRules.onEarth(where.getLatitude(), where.getLongitude())) return false;
        hideLabel();
        if (zone != null && !MapRules.inside(zone, where.getLatitude(), where.getLongitude())) {
            fonctionSnackBarService.make(this, getString(R.string.event_refused_zone), Snackbar.LENGTH_LONG).show();
            return true;
        }
        final String title = getTitle() == null ? "" : getTitle().toString();
        points = new ArrayList<>(List.of(new MapPoint(where.getLatitude(), where.getLongitude(), title, "")));
        if (source != null) source.setGeoJson(MapRules.featureCollection(points));
        if (choose != null) choose.setEnabled(true);
        return true;
    }

    private void chosen() {
        if (points.isEmpty()) return;
        setResult(RESULT_OK, new Intent().putExtra(RESULT_LATITUDE, points.get(0).latitude)
                .putExtra(RESULT_LONGITUDE, points.get(0).longitude));
        finish();
    }

    private void addPoints(@NonNull Style style) {
        style.addImage(PIN, MapPin.bitmap(this, Look.of(this).ambiance().accent()));
        source = new GeoJsonSource(SOURCE, MapRules.featureCollection(points));
        style.addSource(source);
        // the tip of the pin on the point; every pin shown, even when they overlap
        style.addLayer(new SymbolLayer(PINS, SOURCE).withProperties(
                PropertyFactory.iconImage(PIN),
                PropertyFactory.iconAnchor(Property.ICON_ANCHOR_BOTTOM),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true)));
    }

    /** The centre and radius given, or the points, or the user's city, or the zone. */
    private void place(@NonNull MapLibreMap map, @Nullable modelMapZone zone) {
        final double latitude = getIntent().getDoubleExtra(EXTRA_LATITUDE, 0);
        final double longitude = getIntent().getDoubleExtra(EXTRA_LONGITUDE, 0);
        final int radius = getIntent().getIntExtra(EXTRA_RADIUS, 0);
        if (radius > 0 && MapRules.onEarth(latitude, longitude)) {
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(latitude, longitude), MapRules.zoomFor(radius)));
            return;
        }
        final List<LatLng> placed = new ArrayList<>();
        for (MapPoint point : points) {
            if (MapRules.onEarth(point.latitude, point.longitude)) placed.add(new LatLng(point.latitude, point.longitude));
        }
        if (placed.size() >= 2) {
            map.moveCamera(CameraUpdateFactory.newLatLngBounds(new LatLngBounds.Builder().includes(placed).build(),
                    getResources().getDimensionPixelSize(R.dimen.v2_touch)));
        } else if (placed.size() == 1) {
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(placed.get(0), 13));
        } else if (zone != null && zone.isLocated() && !MapNotice.awayFromHere(zone)) {
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(zone.getLatitude(), zone.getLongitude()), 10));
        } else if (zone != null) {
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng((zone.getSouth() + zone.getNorth()) / 2,
                    (zone.getWest() + zone.getEast()) / 2), MapRules.ZONE_ZOOM));
        }
    }

    /** The places the map was opened on: its centre with a radius, or its points; empty when none. */
    @NonNull
    private List<double[]> asked() {
        final List<double[]> asked = new ArrayList<>();
        final double latitude = getIntent().getDoubleExtra(EXTRA_LATITUDE, 0);
        final double longitude = getIntent().getDoubleExtra(EXTRA_LONGITUDE, 0);
        if (getIntent().getIntExtra(EXTRA_RADIUS, 0) > 0 && MapRules.onEarth(latitude, longitude)) {
            asked.add(new double[]{latitude, longitude});
            return asked;
        }
        // a place being chosen is not a place asked: the start of the choice is only where the map opens
        if (picking) return asked;
        for (MapPoint point : points) {
            if (MapRules.onEarth(point.latitude, point.longitude)) asked.add(new double[]{point.latitude, point.longitude});
        }
        return asked;
    }

    private boolean tapped(@NonNull MapLibreMap map, @NonNull LatLng where) {
        final PointF screen = map.getProjection().toScreenLocation(where);
        final List<Feature> found = map.queryRenderedFeatures(screen, PINS);
        if (found.isEmpty()) {
            hideLabel();
            return false;
        }
        final Feature feature = found.get(0);
        final String title = feature.hasProperty("title") ? feature.getStringProperty("title") : "";
        final String detail = feature.hasProperty("detail") ? feature.getStringProperty("detail") : "";
        // the label stands over the point itself, not over the finger
        final LatLng point = feature.geometry() instanceof Point at ? new LatLng(at.latitude(), at.longitude()) : where;
        showLabel(point, detail.isEmpty() ? title : title + "\n" + detail);
        return true;
    }

    /** The name of a point in its label of strong glass, above its pin. */
    private void showLabel(@NonNull LatLng point, @NonNull String text) {
        labelled = point;
        label.setText(text);
        label.setMaxWidth(Math.round(mapView.getWidth() * LABEL_WIDTH));
        label.setVisibility(View.VISIBLE);
        // placed once it knows its size
        label.post(this::placeLabel);
    }

    /** Keeps the label above its pin while the map moves. */
    private void placeLabel() {
        if (labelled == null || map == null || label.getVisibility() != View.VISIBLE) return;
        final PointF at = map.getProjection().toScreenLocation(labelled);
        final float density = getResources().getDisplayMetrics().density;
        final MapOverlayRules.Place place = MapOverlayRules.label(at.x, at.y, MapPin.heightDp() * density,
                LABEL_GAP_DP * density, label.getWidth(), label.getHeight(), mapView.getWidth(),
                getResources().getDimensionPixelSize(R.dimen.v2_space_s), overlay.getPaddingTop());
        label.setX(place.left());
        label.setY(place.top());
    }

    private void hideLabel() {
        labelled = null;
        label.setVisibility(View.GONE);
    }

    // ------------------------------------------------------------------ the map view's life

    @Override
    protected void onStart() {
        super.onStart();
        mapView.onStart();
    }

    @Override
    protected void onResume() {
        super.onResume();
        mapView.onResume();
    }

    @Override
    protected void onPause() {
        mapView.onPause();
        super.onPause();
    }

    @Override
    protected void onStop() {
        mapView.onStop();
        super.onStop();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        mapView.onSaveInstanceState(outState);
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        mapView.onLowMemory();
    }

    @Override
    protected void onDestroy() {
        worker.shutdownNow();
        mapView.onDestroy();
        super.onDestroy();
    }
}
