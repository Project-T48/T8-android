package com.project_t48.t8.media;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.load.HttpException;
import com.bumptech.glide.load.engine.GlideException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Why a media (an image, a sound, a video) could not be read, in four answers that say what to do next. The one
 * place where the application decides it: Glide and Media3 each report a failure in their own words, and the
 * screens used to read them all as "not found" (the 404 image), a permanent state, whatever had happened.
 *
 * <ul>
 *   <li>{@link #NOT_FOUND}: the server does not have it (404, 410, any other refusal of the address). Final.</li>
 *   <li>{@link #UNAUTHORIZED}: the server refuses the session (401, 403): expired, not yet open, revoked. One
 *       retry is worth it, the session may have been renewed since the request left.</li>
 *   <li>{@link #TRANSIENT}: the network or the server failed (timeout, no connection, reset, 5xx, 429). It will
 *       probably work in a moment: retried with a growing delay.</li>
 *   <li>{@link #UNREADABLE}: the file is there but cannot be shown (format or codec the device lacks, a corrupt
 *       file). Final: asking again returns the same bytes.</li>
 * </ul>
 *
 * <p>A pure classification, no Android class: it is tested on the JVM.
 */
public enum MediaFailure {
    NOT_FOUND,
    UNAUTHORIZED,
    TRANSIENT,
    UNREADABLE;

    /**
     * The failure an HTTP status stands for. A status below 100 means "no answer at all" (what the HTTP stacks
     * report for a timeout or a lost connection): transient.
     */
    @NonNull
    public static MediaFailure ofStatus(int status) {
        if (status <= 0) return TRANSIENT;
        if (status == 401 || status == 403) return UNAUTHORIZED;
        if (status == 404 || status == 410) return NOT_FOUND;
        // the server is busy or the request was too slow: it will answer later
        if (status == 408 || status == 425 || status == 429 || status >= 500) return TRANSIENT;
        // 415: the server will not serve this kind of file; the rest of the 4xx: an address it does not serve
        if (status == 415) return UNREADABLE;
        if (status >= 400) return NOT_FOUND;
        // a 2xx or 3xx is not a failure; if one reaches here the answer was unusable, ask again
        return TRANSIENT;
    }

    /**
     * The failure a throwable stands for: the first HTTP status found in its causes, else a network or I/O
     * error (transient), else anything that is not I/O (a decoder that refused the bytes): unreadable.
     *
     * @param failure what the loader reported, or {@code null} (an unexplained failure is transient)
     */
    @NonNull
    public static MediaFailure of(@Nullable Throwable failure) {
        if (failure == null) return TRANSIENT;

        final List<Throwable> causes = causesOf(failure);
        for (Throwable cause : causes) {
            final int status = statusOf(cause);
            if (status > 0) return ofStatus(status);
        }
        for (Throwable cause : causes) {
            if (cause instanceof IOException) return TRANSIENT;
        }
        return UNREADABLE;
    }

    /**
     * The failure of a Media3 playback error ({@code PlaybackException.errorCode}). The HTTP status, when the
     * code says "bad HTTP status", is read in the causes.
     */
    @NonNull
    public static MediaFailure ofPlayback(int errorCode, @Nullable Throwable cause) {
        switch (errorCode) {
            case 2004: // ERROR_CODE_IO_BAD_HTTP_STATUS
                return cause == null ? TRANSIENT : of(cause);
            case 2005: // ERROR_CODE_IO_FILE_NOT_FOUND
                return NOT_FOUND;
            case 2006: // ERROR_CODE_IO_NO_PERMISSION
                return UNAUTHORIZED;
            case 2003: // ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE: the server sent something else than media
            case 2007: // ERROR_CODE_IO_CLEARTEXT_NOT_PERMITTED
            case 2008: // ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE
                return UNREADABLE;
            default:
                // 3xxx parsing and 4xxx decoding: the bytes arrived and cannot be played
                if (errorCode >= 3000 && errorCode < 6000) return UNREADABLE;
                // 1xxx (unspecified, remote, behind the live window, timeout) and 2000-2002 (I/O, network)
                return TRANSIENT;
        }
    }

    private static int statusOf(Throwable cause) {
        if (cause instanceof HttpException) return ((HttpException) cause).getStatusCode();
        // Media3's InvalidResponseCodeException: read by name, it needs no Android class to be recognised here
        if (cause.getClass().getName().endsWith("HttpDataSource$InvalidResponseCodeException")) {
            try {
                return cause.getClass().getField("responseCode").getInt(cause);
            } catch (ReflectiveOperationException | RuntimeException unreadable) {
                return -1;
            }
        }
        return -1;
    }

    /** The throwable, its causes in order, and the root causes a {@link GlideException} gathered. */
    private static List<Throwable> causesOf(Throwable failure) {
        final List<Throwable> causes = new ArrayList<>();
        Throwable current = failure;
        // a bounded walk: a cause that points back at itself must not loop
        for (int depth = 0; current != null && depth < 12 && !causes.contains(current); depth++) {
            causes.add(current);
            current = current.getCause();
        }
        if (failure instanceof GlideException) {
            for (Throwable root : ((GlideException) failure).getRootCauses()) {
                if (root != null && !causes.contains(root)) causes.add(root);
            }
        }
        return causes;
    }
}
