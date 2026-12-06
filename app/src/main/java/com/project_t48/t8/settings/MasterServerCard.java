package com.project_t48.t8.settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T7.records.serverCard;

import java.net.URI;
import java.util.Locale;

/**
 * What the master-server screen shows of a server before the user confirms it (APRES-TESTS.md §7): a name, the
 * fingerprint of its signing key, and whether it introduces itself under the address that was typed.
 *
 * <p>Pure, to be tested alone.
 *
 * @param name          the host the server gives as its public address, or the typed host when it gives none
 * @param fingerprint   the key id in groups of four, empty when the server shows no key
 * @param originDiffers the server gives a public address whose host is not the typed one
 * @param origin        that public address, empty when none
 */
public record MasterServerCard(@NonNull String name, @NonNull String fingerprint, boolean originDiffers,
                               @NonNull String origin) {

    /**
     * @param card     what the server answered
     * @param typedUrl the address the user typed, as {@link com.projectt48.T7.net.ServerAddress} gives it
     */
    @NonNull
    public static MasterServerCard of(@NonNull serverCard card, @NonNull String typedUrl) {
        final String typedHost = hostOf(typedUrl);
        final String origin = card.origin() == null ? "" : card.origin().strip();
        final String originHost = origin.isEmpty() ? "" : hostOf(origin);
        final boolean differs = !originHost.isEmpty() && !originHost.equals(typedHost);
        return new MasterServerCard(originHost.isEmpty() ? typedHost : originHost, card.fingerprint(), differs, origin);
    }

    /** Does the server show a key the installation can keep? */
    public boolean hasKey() {
        return !fingerprint.isEmpty();
    }

    /** The host (and port when not 443) of an address, lower case; the address itself when it cannot be read. */
    @NonNull
    static String hostOf(@Nullable String url) {
        if (url == null) return "";
        try {
            final URI uri = URI.create(url.strip());
            if (uri.getHost() == null) return url.strip().toLowerCase(Locale.ROOT);
            final String host = uri.getHost().toLowerCase(Locale.ROOT);
            return uri.getPort() > 0 && uri.getPort() != 443 ? host + ":" + uri.getPort() : host;
        } catch (IllegalArgumentException unreadable) {
            return url.strip().toLowerCase(Locale.ROOT);
        }
    }
}
