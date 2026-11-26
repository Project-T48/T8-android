package com.project_t48.t8.map;

import android.content.Context;

import androidx.annotation.NonNull;

import com.project_t48.t8.client.ClientVersion;
import com.project_t48.t8.client.sessionStorageAndroid;
import com.project_t48.t8.client.t8Client;
import com.projectt48.T7.api.maps;

import okhttp3.OkHttpClient;
import okhttp3.Request;

/**
 * The HTTP client of the map library: it adds the session token to the addresses of this HiF's map (tiles, style,
 * glyphs) and to no other (HiF APRES-TESTS.md §1, T7 {@code maps.needsToken}). The server and the token are read at
 * each request, so a renewed session or a change of server goes on working with the same client.
 *
 * <p>It is derived from the client T7 lends ({@code t8Client.network().client()}, HiF T8-VERS-T7.md, decision M6):
 * the map shares the pool of connections of every call, with the lent client's delays (15 s, 30 s).
 */
public final class MapHttp {

    private static OkHttpClient client;

    private MapHttp() {
    }

    /** The one client of the map, built on first use. */
    @NonNull
    public static synchronized OkHttpClient client(@NonNull Context context) {
        if (client != null) return client;
        final Context app = context.getApplicationContext();
        client = t8Client.network().client().newBuilder()
                .addInterceptor(chain -> {
                    final Request request = chain.request();
                    final maps map = t8Client.get(app).maps();
                    if (!map.needsToken(request.url().toString())) return chain.proceed(request);
                    // the version of T8 to HiF's map, which refuses a request without it once it has a minimum
                    final Request.Builder toHif = request.newBuilder()
                            .header(ClientVersion.HEADER, ClientVersion.value());
                    final String token = new sessionStorageAndroid(app).sessionToken();
                    if (token != null && !token.isBlank()) toHif.header(maps.TOKEN_HEADER, token);
                    return chain.proceed(toHif.build());
                })
                .build();
        return client;
    }
}
