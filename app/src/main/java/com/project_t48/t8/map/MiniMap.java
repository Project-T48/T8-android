package com.project_t48.t8.map;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.fonction.InstanceContents;
import com.projectt48.T6.model.modelCity;

import org.maplibre.android.MapLibre;
import org.maplibre.android.camera.CameraPosition;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.maps.Style;
import org.maplibre.android.module.http.HttpRequestUtil;
import org.maplibre.android.snapshotter.MapSnapshotter;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The mini-map of the localisation (HiF CARTE.md §3.3): a still image of HiF's map centred on a city, with its name. No
 * move, no button, no precise place — the centre of the city, never an address — and a tap does nothing. MapLibre draws
 * it without an interactive view ({@link MapSnapshotter}), with the style and the tiles HiF serves.
 *
 * <p>Outside a zone HiF serves, or while the map is off, only the name shows.
 */
public final class MiniMap {

    private static final ExecutorService STYLE_READER = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    /** The snapshotters at work: held until they answer, or the garbage collector could take them first. */
    private static final Set<MapSnapshotter> RUNNING = Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<>()));

    private MiniMap() {
    }

    /**
     * Shows a city: its name in {@code label}, and the mini-map in {@code image} when HiF serves its zone. A city not
     * shared or not known hides both.
     *
     * @param prefix put before the name (« Créé à », « Dernière ville : »), or {@code null}
     */
    public static void show(@NonNull ImageView image, @NonNull TextView label, @Nullable modelCity city,
                            @Nullable String prefix) {
        if (!CityRules.shows(city)) {
            label.setVisibility(View.GONE);
            image.setVisibility(View.GONE);
            image.setImageDrawable(null);
            return;
        }
        final String name = CityRules.label(city);
        label.setText(prefix == null ? name : prefix + " " + name);
        label.setVisibility(View.VISIBLE);
        if (!CityRules.drawsMap(city, InstanceContents.mapOffered(image.getContext()))) {
            image.setVisibility(View.GONE);
            image.setImageDrawable(null);
            return;
        }
        // the view may be recycled meanwhile: the image goes only where this city is still wanted
        final String wanted = city.getLatitude() + "," + city.getLongitude();
        image.setTag(wanted);
        image.setVisibility(View.VISIBLE);
        image.setImageDrawable(null);
        final Context app = image.getContext().getApplicationContext();
        STYLE_READER.execute(() -> {
            final String style = MapStyle.get(app);
            MAIN.post(() -> {
                if (style == null || !wanted.equals(image.getTag())) {
                    if (style == null) image.setVisibility(View.GONE);
                    return;
                }
                draw(image, style, city.getLatitude(), city.getLongitude(), wanted);
            });
        });
    }

    private static void draw(@NonNull ImageView image, @NonNull String style, double latitude, double longitude,
                             @NonNull String wanted) {
        final Context context = image.getContext();
        MapLibre.getInstance(context.getApplicationContext());
        HttpRequestUtil.setOkHttpClient(MapHttp.client(context));
        final int width = image.getWidth() > 0 ? image.getWidth() : context.getResources().getDisplayMetrics().widthPixels;
        final int height = Math.max(1, (int) (140 * context.getResources().getDisplayMetrics().density));
        final MapSnapshotter.Options options = new MapSnapshotter.Options(width, height)
                .withStyleBuilder(new Style.Builder().fromJson(style))
                .withCameraPosition(new CameraPosition.Builder().target(new LatLng(latitude, longitude))
                        .zoom(CityRules.MINI_MAP_ZOOM).build())
                .withLogo(false)
                .withAttribution(true);
        final MapSnapshotter snapshotter = new MapSnapshotter(context.getApplicationContext(), options);
        RUNNING.add(snapshotter);
        snapshotter.start(snapshot -> {
            RUNNING.remove(snapshotter);
            if (wanted.equals(image.getTag())) image.setImageBitmap(snapshot.getBitmap());
        }, error -> {
            RUNNING.remove(snapshotter);
            if (wanted.equals(image.getTag())) image.setVisibility(View.GONE);
        });
    }
}
