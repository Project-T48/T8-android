package com.project_t48.t8.client;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.BuildConfig;
import com.projectt48.T7.api.obsolete;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The version of this application, told to HiF with every request (HiF APRES-TESTS.md §13): T7 sends it with its own
 * calls ({@code obsolete.clientVersion}); the requests T8 makes itself to HiF — images and videos, uploads, the map —
 * carry it here. Once HiF has a minimum version, it refuses a request without it (owner, 2026-11-16).
 */
public final class ClientVersion {

    /** The header HiF reads. */
    public static final String HEADER = obsolete.HEADER;

    private ClientVersion() {
    }

    /** The {@code versionCode} of this application, as sent. */
    @NonNull
    public static String value() {
        return Integer.toString(BuildConfig.VERSION_CODE);
    }

    /** These headers and the version, in a new map. */
    @NonNull
    public static Map<String, String> with(@Nullable Map<String, String> headers) {
        return with(headers, value());
    }

    @NonNull
    static Map<String, String> with(@Nullable Map<String, String> headers, @NonNull String version) {
        final Map<String, String> all = headers == null ? new LinkedHashMap<>() : new LinkedHashMap<>(headers);
        all.put(HEADER, version);
        return Collections.unmodifiableMap(all);
    }
}
