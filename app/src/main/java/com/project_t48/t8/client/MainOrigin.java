package com.project_t48.t8.client;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.project_t48.t8.BuildConfig;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.identity.MemorySession;
import com.project_t48.t8.instances.InstanceKey;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.records.result;
import com.projectt48.T7.records.serverCard;

/**
 * The public address of the main server (HiF APRES-TESTS.md §22, owner, 2026-11-17). The address typed in the
 * settings may be another way to reach the server (an alias, an IP) than the public address its administration set;
 * T8 reads that address on the server's own card, keeps it, and sends it on every call ({@code HiF-Origin}): HiF then
 * never refuses a call because of the alias, and a call that would reach another server (the name now pointing
 * elsewhere) is refused with {@code wrongServer} instead of being answered by it.
 *
 * <p>The card is read again at each start of the client, without the header (a server whose public address changed
 * would otherwise refuse the very call that tells it). It is also the id of the main server, compared with the
 * instances.
 */
public final class MainOrigin {

    private static final String TAG = "MainOrigin";

    /**
     * What the card of the main server said, for the address typed. Stored as JSON by Gson (device data): plain
     * fields, never changed once made.
     */
    public static final class Read {
        private String base;
        private String origin;
        private String fingerprint;
        private long readAt;

        /** For Gson. */
        @SuppressWarnings("unused")
        private Read() {
        }

        Read(@NonNull String base, @NonNull String origin, @NonNull String fingerprint, long readAt) {
            this.base = base;
            this.origin = origin;
            this.fingerprint = fingerprint;
            this.readAt = readAt;
        }

        /** Its public address, canonical; empty when the server has none set. */
        @NonNull
        public String origin() {
            return origin == null ? "" : origin;
        }

        @NonNull
        public String fingerprint() {
            return fingerprint == null ? "" : fingerprint;
        }

        public long readAt() {
            return readAt;
        }

        /** Is it about the address typed now? */
        boolean of(@NonNull String typed) {
            return base != null && InstanceKey.server(base).equals(InstanceKey.server(typed));
        }
    }

    private MainOrigin() {
    }

    /** What the card said for the address typed now; {@code null} before it was read. */
    @Nullable
    public static Read known() {
        final Read read = fonctionUserPreferences.getMainOrigin();
        return read != null && read.of(fonctionUserPreferences.getBaseUrl()) ? read : null;
    }

    /** The public address to send for {@code base}; {@code null} when unknown or not set by the server. */
    @Nullable
    static String expected(@NonNull String base) {
        final Read read = fonctionUserPreferences.getMainOrigin();
        if (read == null || !read.of(base) || read.origin().isEmpty()) return null;
        return read.origin();
    }

    /** The id of the main server: its public address once read, otherwise the address typed. */
    @NonNull
    public static String address() {
        final Read read = known();
        return read != null && !read.origin().isEmpty() ? read.origin() : fonctionUserPreferences.getBaseUrl();
    }

    /** Does the public address differ from the address typed? Then the settings say it. */
    public static boolean differs(@Nullable Read read, @NonNull String typed) {
        return read != null && !read.origin().isEmpty() && !InstanceKey.server(typed).equals(read.origin());
    }

    /** Reads the card of the main server again, keeps its public address, and sends it from now on. */
    @WorkerThread
    static void refresh(@NonNull Context context, @NonNull String base, @NonNull clientT7 shared) {
        // a client of its own, without the header: a server whose public address changed still answers its card
        final clientT7 reader = new clientT7(base, new MemorySession(), new httpCallOkHttp(), new wsConnectionOkHttp());
        reader.obsolete().clientVersion(BuildConfig.VERSION_CODE);
        final result<serverCard> card = reader.server().card();
        if (!card.successful() || card.value() == null) {
            Log.w(TAG, "carte du serveur principal non lue : " + card.reason());
            return;
        }
        final String origin = card.value().origin() == null || card.value().origin().isBlank() ? ""
                : InstanceKey.server(card.value().origin());
        final String fingerprint = card.value().fingerprint();
        fonctionUserPreferences.setMainOrigin(new Read(base, origin, fingerprint, System.currentTimeMillis()));
        // its identity (name, logo, description), under its public address when it has one
        com.project_t48.t8.instances.InstanceProfiles.remember(origin.isEmpty() ? base : origin, reader, card.value());
        shared.origin().expect(origin.isEmpty() ? null : origin);
    }
}
