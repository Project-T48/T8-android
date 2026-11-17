package com.project_t48.t8.fonction;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.client.ClientVersion;
import com.project_t48.t8.client.sessionStorageAndroid;
import com.project_t48.t8.client.t8Client;
import com.projectt48.T7.api.resources;
import com.projectt48.T7.records.resourceLocation;

import java.util.Collections;
import java.util.Map;

/**
 * How the application reads a file of HiF's resource server: the address and the headers, for every
 * reader alike (Glide for images, Media3 for videos).
 *
 * <p>There is one source for the address, the HiF base the user picked in the settings, through
 * {@link t8Client}: user files ({@code RessourceUser/...}) and default images
 * ({@code RessourceDefaultT8/...}) are both served by HiF. The session token goes with the request for
 * a user file only. A default image is public, and the token must not be sent where it is not needed.
 * The version of the application goes with both: HiF refuses a request without it once it has a minimum
 * version (APRES-TESTS.md §13).
 * The address is always built on the HiF base, whatever the recorded path says, so the token cannot
 * leave HiF.
 */
public final class ResourceAccess {

    private ResourceAccess() {
    }

    /**
     * Where to read what a recorded path designates ({@code null}, empty or unusable gives the default
     * "missing" image).
     */
    @NonNull
    public static resourceLocation locate(@NonNull Context context, @Nullable String path) {
        // a view of an instance's pane in the bubble reads that instance's files (HiF DISCUSSION.md phase 3)
        final com.project_t48.t8.chat.ChatServer pane = com.project_t48.t8.chat.ServerContext.serverOf(context);
        if (pane != null) return pane.locate(path);
        return t8Client.resources(context).locate(path);
    }

    /**
     * The session token that goes with the user files a context reads: the main server's, or, for a view of an
     * instance's pane, the account's session there. A token never goes to another server than its own: the address
     * comes from the same server ({@link #locate}).
     */
    @Nullable
    public static String tokenFor(@NonNull Context context) {
        final com.project_t48.t8.chat.ChatServer pane = com.project_t48.t8.chat.ServerContext.serverOf(context);
        if (pane != null) return pane.fileToken();
        return new sessionStorageAndroid(context).sessionToken();
    }

    /**
     * The request headers for a location: the session token for a user file, nothing for a default image.
     */
    @NonNull
    public static Map<String, String> headersFor(@NonNull Context context, @NonNull resourceLocation location) {
        if (!location.needsToken()) return ClientVersion.with(null);
        return ClientVersion.with(headers(location, tokenFor(context)));
    }

    /**
     * The pure part of {@link #headersFor}: the token header when the location needs it and there is a
     * token, an empty map otherwise.
     */
    @NonNull
    public static Map<String, String> headers(@NonNull resourceLocation location, @Nullable String token) {
        if (!location.needsToken() || token == null || token.isBlank()) return Collections.emptyMap();
        return Collections.singletonMap(resources.TOKEN_HEADER, token);
    }
}
