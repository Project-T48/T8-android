package com.project_t48.t8.map;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PointF;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.google.android.material.snackbar.Snackbar;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.InstanceContents;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.survey.SurveyViews;
import com.projectt48.T6.model.modelMapZone;
import com.projectt48.T7.api.maps;
import com.projectt48.T7.records.result;

import org.maplibre.android.MapLibre;
import org.maplibre.android.camera.CameraUpdateFactory;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.geometry.LatLngBounds;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.MapView;
import org.maplibre.android.maps.Style;
import org.maplibre.android.module.http.HttpRequestUtil;
import org.maplibre.android.style.expressions.Expression;
import org.maplibre.android.style.layers.CircleLayer;
import org.maplibre.android.style.layers.PropertyFactory;
import org.maplibre.android.style.layers.SymbolLayer;
import org.maplibre.android.style.sources.GeoJsonSource;
import org.maplibre.geojson.Feature;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * The map (HiF APRES-TESTS.md §1): MapLibre draws the vector tiles, the style and the labels HiF serves itself — T8
 * calls no outside service — with the points it is given (the groups around the user, the events of a group). The
 * attributions HiF gives are always shown. A tap on a point says what it is.
 */
public class activityMap extends activityBase {

    private static final String EXTRA_TITLE = "title";
    private static final String EXTRA_POINTS = "points";
    private static final String EXTRA_LATITUDE = "latitude";
    private static final String EXTRA_LONGITUDE = "longitude";
    private static final String EXTRA_RADIUS = "radius";

    private static final String SOURCE = "t8-points";
    private static final String CIRCLES = "t8-points-circles";
    private static final String LABELS = "t8-points-labels";
    /** The font of HiF's style ({@code resources/map/style.json}). */
    private static final String[] FONT = {"Noto Sans Regular"};

    private static final Gson GSON = new Gson();

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private MapView mapView;
    private TextView status;
    private TextView attribution;
    private List<MapPoint> points = new ArrayList<>();

    /**
     * The map with these points.
     *
     * @param radiusKm the radius of « autour de moi » around the centre, or 0 to fit the points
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

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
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

        final FrameLayout root = new FrameLayout(this);
        mapView = new MapView(this);
        root.addView(mapView, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        status = SurveyViews.text(this, getString(R.string.map_loading));
        status.setBackgroundColor(0xCCFFFFFF);
        status.setTextColor(Color.BLACK);
        final int padding = SurveyViews.dp(this, 12);
        status.setPadding(padding, padding, padding, padding);
        root.addView(status, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));
        attribution = SurveyViews.text(this, "");
        attribution.setTextSize(11);
        attribution.setTextColor(Color.BLACK);
        attribution.setBackgroundColor(0xB3FFFFFF);
        attribution.setPadding(padding / 2, padding / 4, padding / 2, padding / 4);
        root.addView(attribution, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.END));
        setContentView(root);

        mapView.onCreate(savedInstanceState);
        mapView.getMapAsync(this::ready);
    }

    private void ready(@NonNull MapLibreMap map) {
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        final Context app = getApplicationContext();
        worker.execute(() -> {
            final result<modelMapZone> zone = t8Client.get(app).maps().zone(idUser);
            final String style = fetchStyle(app);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (!zone.successful() && InstanceContents.REASON_DISABLED.equals(zone.reason())) {
                    status.setText(R.string.map_disabled);
                    return;
                }
                show(map, zone.successful() ? zone.value() : null, style);
            });
        });
    }

    /** The style of HiF, its addresses put on this server; {@code null} when it could not be read. */
    @Nullable
    private static String fetchStyle(@NonNull Context app) {
        final maps map = t8Client.get(app).maps();
        final Request request = new Request.Builder().url(map.styleUrl()).get().build();
        try (Response response = MapHttp.client(app).newCall(request).execute()) {
            final ResponseBody body = response.body();
            if (!response.isSuccessful() || body == null) return null;
            return map.resolveStyle(body.string());
        } catch (Exception unreachable) {
            return null;
        }
    }

    private void show(@NonNull MapLibreMap map, @Nullable modelMapZone zone, @Nullable String style) {
        if (zone != null) attribution.setText(zone.getAttribution());
        if (style == null) {
            status.setText(R.string.map_unavailable);
            return;
        }
        if (zone != null && !zone.isTiles()) {
            status.setText(R.string.map_no_tiles);
        } else {
            status.setVisibility(View.GONE);
        }
        map.setStyle(new Style.Builder().fromJson(style), loaded -> {
            addPoints(loaded);
            place(map, zone);
            map.addOnMapClickListener(point -> tapped(map, point));
        });
    }

    private void addPoints(@NonNull Style style) {
        style.addSource(new GeoJsonSource(SOURCE, MapRules.featureCollection(points)));
        final int accent = ContextCompat.getColor(this, R.color.color_Blue_Light);
        style.addLayer(new CircleLayer(CIRCLES, SOURCE).withProperties(
                PropertyFactory.circleRadius(8f),
                PropertyFactory.circleColor(accent),
                PropertyFactory.circleStrokeWidth(2f),
                PropertyFactory.circleStrokeColor(Color.WHITE)));
        style.addLayer(new SymbolLayer(LABELS, SOURCE).withProperties(
                PropertyFactory.textField(Expression.get("title")),
                PropertyFactory.textFont(FONT),
                PropertyFactory.textSize(12f),
                PropertyFactory.textAnchor("top"),
                PropertyFactory.textOffset(new Float[]{0f, 1.2f})));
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
                    SurveyViews.dp(this, 48)));
        } else if (placed.size() == 1) {
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(placed.get(0), 13));
        } else if (zone != null && zone.isLocated()) {
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(zone.getLatitude(), zone.getLongitude()), 10));
        } else if (zone != null) {
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng((zone.getSouth() + zone.getNorth()) / 2,
                    (zone.getWest() + zone.getEast()) / 2), MapRules.ZONE_ZOOM));
        }
    }

    private boolean tapped(@NonNull MapLibreMap map, @NonNull LatLng where) {
        final PointF screen = map.getProjection().toScreenLocation(where);
        final List<Feature> found = map.queryRenderedFeatures(screen, CIRCLES);
        if (found.isEmpty()) return false;
        final Feature feature = found.get(0);
        final String title = feature.hasProperty("title") ? feature.getStringProperty("title") : "";
        final String detail = feature.hasProperty("detail") ? feature.getStringProperty("detail") : "";
        fonctionSnackBarService.make(this, detail.isEmpty() ? title : title + " · " + detail, Snackbar.LENGTH_LONG).show();
        return true;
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
