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
import com.projectt48.T7.map.CityRules;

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
        show(image, label, city, prefix, MapRules.MINI_MAP_ZOOM, false);
    }

    /**
     * The same at this zoom, with a pin at the centre when {@code pin} (a precise position sent in a group, CARTE.md
     * §4.1).
     */
    public static void show(@NonNull ImageView image, @NonNull TextView label, @Nullable modelCity city,
                            @Nullable String prefix, double zoom, boolean pin) {
        if (!CityRules.shows(city)) {
            label.setVisibility(View.GONE);
            image.setVisibility(View.GONE);
            image.setImageDrawable(null);
            return;
        }
        final boolean offered = InstanceContents.mapOffered(image.getContext());
        // a city HiF does not serve says so, instead of a mini-map that seems not to load (owner, 2026-12-06)
        final String name = CityRules.uncovered(city, offered)
                ? image.getContext().getString(com.project_t48.t8.R.string.city_uncovered, CityRules.label(city)) : CityRules.label(city);
        label.setText(prefix == null ? name : prefix + " " + name);
        label.setVisibility(View.VISIBLE);
        if (!CityRules.drawsMap(city, offered)) {
            image.setVisibility(View.GONE);
            image.setImageDrawable(null);
            return;
        }
        styled(image, city.getLatitude(), city.getLongitude(), zoom, pin);
    }

    /**
     * The mini-map of a precise place with its pin at the centre, without a name (the rendezvous of an event, part 7);
     * nothing while the map is off or for a place off the earth.
     */
    public static void showPlace(@NonNull ImageView image, double latitude, double longitude) {
        if (!InstanceContents.mapOffered(image.getContext()) || !MapRules.onEarth(latitude, longitude)) {
            image.setVisibility(View.GONE);
            image.setImageDrawable(null);
            return;
        }
        styled(image, latitude, longitude, MessageLocationRules.FINE_ZOOM, true);
    }

    /** Reads the style off the main thread, then draws the snapshot where it is still wanted. */
    private static void styled(@NonNull ImageView image, double latitude, double longitude, double zoom, boolean pin) {
        // the view may be recycled meanwhile: the image goes only where this place is still wanted
        final String wanted = latitude + "," + longitude;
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
                draw(image, style, latitude, longitude, wanted, zoom, pin);
            });
        });
    }

    private static void draw(@NonNull ImageView image, @NonNull String style, double latitude, double longitude,
                             @NonNull String wanted, double zoom, boolean pin) {
        final Context context = image.getContext();
        MapLibre.getInstance(context.getApplicationContext());
        HttpRequestUtil.setOkHttpClient(MapHttp.client(context));
        final int width = image.getWidth() > 0 ? image.getWidth() : context.getResources().getDisplayMetrics().widthPixels;
        final int height = Math.max(1, (int) (140 * context.getResources().getDisplayMetrics().density));
        final MapSnapshotter.Options options = new MapSnapshotter.Options(width, height)
                .withStyleBuilder(new Style.Builder().fromJson(style))
                .withCameraPosition(new CameraPosition.Builder().target(new LatLng(latitude, longitude))
                        .zoom(zoom).build())
                .withLogo(false)
                .withAttribution(true);
        final MapSnapshotter snapshotter = new MapSnapshotter(context.getApplicationContext(), options);
        RUNNING.add(snapshotter);
        snapshotter.start(snapshot -> {
            RUNNING.remove(snapshotter);
            if (wanted.equals(image.getTag())) image.setImageBitmap(pin ? pinned(snapshot.getBitmap(), context) : snapshot.getBitmap());
        }, error -> {
            RUNNING.remove(snapshotter);
            if (wanted.equals(image.getTag())) image.setVisibility(View.GONE);
        });
    }

    /**
     * A copy of the snapshot with a pin at its centre: the precise position. The pin of the big map (part 7, « comme la
     * carte du web »): a drop of the ambiance bordered with white, its tip on the place.
     */
    @NonNull
    private static android.graphics.Bitmap pinned(@NonNull android.graphics.Bitmap snapshot, @NonNull Context context) {
        final android.graphics.Bitmap copy = snapshot.copy(android.graphics.Bitmap.Config.ARGB_8888, true);
        if (copy == null) return snapshot;
        final android.graphics.Bitmap pin = MapPin.bitmap(context,
                com.project_t48.t8.design.Look.of(context).ambiance().accent());
        final android.graphics.Canvas canvas = new android.graphics.Canvas(copy);
        canvas.drawBitmap(pin, (copy.getWidth() - pin.getWidth()) / 2f, copy.getHeight() / 2f - pin.getHeight(), null);
        return copy;
    }
}
