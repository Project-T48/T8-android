package com.project_t48.t8.media;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.datasource.okhttp.OkHttpDataSource;

import com.project_t48.t8.client.sessionStorageAndroid;
import com.project_t48.t8.client.t8Client;
import com.projectt48.T7.records.resourceLocation;

import java.util.Map;

/**
 * What every reader of a media shares, whatever it reads (an image through Glide, a video or a sound through
 * Media3): the time it waits for the server, what it does when the session is not there yet, and the HTTP
 * source it hands the player. The address and the headers stay in {@code ResourceAccess}; the failures and the
 * retries are {@link MediaFailure} and {@link RetryPolicy}.
 *
 * <h2>The waits</h2>
 * Glide waits 2.5 s for the server by default, and Media3 8 s. HiF reads a file from disk or from the object
 * store behind a proxy, and a phone on a mobile network is slow on the first byte: a wait that short turned a
 * slow answer into the "missing image". The limits here are those of a mobile connection, and a timeout that
 * still happens is a {@link MediaFailure#TRANSIENT} failure that is retried.
 */
public final class MediaAccess {

    /** One value for the connection and the reading of an image (T8GlideModule). */
    public static final int IMAGE_TIMEOUT_MS = 20_000;

    /** Connecting a player to the server. */
    public static final int CONNECT_TIMEOUT_MS = 15_000;

    /** Waiting for the next bytes of a video or a sound. */
    public static final int READ_TIMEOUT_MS = 30_000;

    private MediaAccess() {
    }

    /**
     * True when the file needs the session token and there is none yet (the application just started, or
     * the connection is being re-opened). A request sent now would be refused (401) and read as a missing
     * file: it is better not to send it, and to try again in a moment.
     */
    public static boolean waitsForSession(@NonNull resourceLocation location, @Nullable String token) {
        return location.needsToken() && (token == null || token.isBlank());
    }

    /**
     * {@link #waitsForSession(resourceLocation, String)} with the token the application holds now.
     */
    public static boolean waitsForSession(@NonNull Context context, @NonNull resourceLocation location) {
        // the token of the server the view reads from (an instance's pane has its own: HiF DISCUSSION.md phase 3)
        return location.needsToken()
                && waitsForSession(location, com.project_t48.t8.fonction.ResourceAccess.tokenFor(context));
    }

    /**
     * The HTTP source for Media3: the client T7 lends (HiF T8-VERS-T7.md, M6), whose delays are the ones above
     * (15 s, 30 s), and the headers (the session token for a user file) as defaults of every request, the player
     * adding its own {@code Range}.
     */
    @NonNull
    @UnstableApi
    public static OkHttpDataSource.Factory httpDataSource(@NonNull Map<String, String> headers) {
        final OkHttpDataSource.Factory factory = new OkHttpDataSource.Factory(t8Client.network().client());
        if (!headers.isEmpty()) factory.setDefaultRequestProperties(headers);
        return factory;
    }
}
