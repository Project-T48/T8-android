package com.project_t48.t8.map;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.client.t8Client;
import com.projectt48.T7.api.maps;

import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * The style of HiF's map, read once per server and kept in memory: the big map and every mini-map draw with it. Read on
 * a worker thread only (it goes to the network the first time).
 */
public final class MapStyle {

    /** A style read is kept this long: HiF may change its zones meanwhile. */
    static final long KEPT_MS = 30 * 60_000L;

    private static String style;
    private static String styleUrl;
    private static long readAt;

    private MapStyle() {
    }

    /** The style of the current HiF, its addresses put on this server; {@code null} when it could not be read. */
    @Nullable
    public static String get(@NonNull Context context) {
        final Context app = context.getApplicationContext();
        final maps map = t8Client.get(app).maps();
        final String url = map.styleUrl();
        synchronized (MapStyle.class) {
            if (style != null && url.equals(styleUrl) && System.currentTimeMillis() - readAt < KEPT_MS) return style;
        }
        final Request request = new Request.Builder().url(url).get().build();
        try (Response response = MapHttp.client(app).newCall(request).execute()) {
            final ResponseBody body = response.body();
            if (!response.isSuccessful() || body == null) return null;
            final String read = map.resolveStyle(body.string());
            synchronized (MapStyle.class) {
                style = read;
                styleUrl = url;
                readAt = System.currentTimeMillis();
            }
            return read;
        } catch (Exception unreachable) {
            return null;
        }
    }
}
