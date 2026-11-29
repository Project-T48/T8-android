package com.project_t48.t8.instances;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.records.instanceProfile;
import com.projectt48.T7.records.serverCard;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import com.projectt48.T7.chat.TempleKey;

/**
 * The identity each HiF gives itself on its card (HiF beta-61, owner, 2026-11-17): its name, its description and the
 * address of its logo, by canonical address, the main server included. Learned each time a card is read (the start
 * of the client, the opening of an instance, a visit, the choice of the main server), kept on the phone (public data,
 * device data: it outlives a logout) and shown wherever an instance appears.
 */
public final class InstanceProfiles {

    /** What a card said. Stored as JSON by Gson: plain fields. */
    public static final class Known {
        private String name;
        private String description;
        private String logoUrl;

        /** For Gson. */
        @SuppressWarnings("unused")
        private Known() {
        }

        public Known(@Nullable String name, @Nullable String description, @Nullable String logoUrl) {
            this.name = name == null ? "" : name.strip();
            this.description = description == null ? "" : description.strip();
            this.logoUrl = logoUrl == null ? "" : logoUrl;
        }

        @NonNull
        public String name() {
            return name == null ? "" : name;
        }

        @NonNull
        public String description() {
            return description == null ? "" : description;
        }

        /** The address of its logo, a new one at each new logo; {@code ""} without one. */
        @NonNull
        public String logoUrl() {
            return logoUrl == null ? "" : logoUrl;
        }

        public boolean isEmpty() {
            return name().isEmpty() && description().isEmpty() && logoUrl().isEmpty();
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Known known && name().equals(known.name())
                    && description().equals(known.description()) && logoUrl().equals(known.logoUrl());
        }

        @Override
        public int hashCode() {
            return Objects.hash(name(), description(), logoUrl());
        }
    }

    private static final Map<String, Known> KNOWN = new ConcurrentHashMap<>();
    private static volatile boolean loaded = false;

    private InstanceProfiles() {
    }

    /** What the card of {@code client}'s server said of its identity, kept under {@code server}. */
    public static void remember(@NonNull String server, @NonNull clientT7 client, @Nullable serverCard card) {
        if (card == null) return;
        final instanceProfile profile = card.profile();
        remember(server, new Known(profile.name(), profile.description(),
                client.resources().instanceLogoUrl(profile.logo())));
    }

    /** Keeps what a card said; written to the phone only when it changed. */
    public static void remember(@NonNull String server, @NonNull Known known) {
        load();
        final String id = TempleKey.server(server);
        if (id.isEmpty() || known.equals(KNOWN.get(id))) return;
        if (known.isEmpty()) KNOWN.remove(id);
        else KNOWN.put(id, known);
        save();
    }

    /** What is known of {@code server}; an empty identity when nothing is. */
    @NonNull
    public static Known of(@Nullable String server) {
        if (server == null || server.isBlank()) return new Known("", "", "");
        load();
        final Known known = KNOWN.get(TempleKey.server(server));
        return known == null ? new Known("", "", "") : known;
    }

    /** The name of {@code server}; {@code ""} when it gave none. */
    @NonNull
    public static String name(@Nullable String server) {
        return of(server).name();
    }

    /** What a list shows of an instance: its name when it gave one, otherwise its host. Pure. */
    @NonNull
    static String titleOf(@NonNull String name, @NonNull String host) {
        return name.isBlank() ? host : name;
    }

    private static void load() {
        if (loaded) return;
        synchronized (KNOWN) {
            if (loaded) return;
            // outside the application (the tests on the JVM), nothing is stored: nothing is known
            if (T8Context.getAppContext() == null) return;
            try {
                final Map<String, Known> stored = fonctionUserPreferences.getInstanceProfiles();
                if (stored != null) {
                    for (Map.Entry<String, Known> entry : stored.entrySet()) {
                        if (entry.getKey() != null && entry.getValue() != null) KNOWN.putIfAbsent(entry.getKey(), entry.getValue());
                    }
                }
            } catch (RuntimeException unreadable) {
                // an unreadable file: learned again from the next cards
            }
            loaded = true;
        }
    }

    private static void save() {
        if (T8Context.getAppContext() == null) return;
        try {
            fonctionUserPreferences.setInstanceProfiles(new HashMap<>(KNOWN));
        } catch (RuntimeException unwritable) {
            // kept in memory; written again at the next change
        }
    }
}
