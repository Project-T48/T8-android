package com.project_t48.t8.instances;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.projectt48.T7.chat.TempleKey;

/**
 * The names of the members of the other instances (owner, 2026-11-17): one directory for every instance, keyed by
 * (address, id) — two instances may give the same id to two people, and this phone's directory of the main server is
 * never used for them. Kept in memory while T8 runs, the oldest forgotten first. Pure.
 */
public final class InstanceDirectory {

    /** Beyond this, the oldest names are forgotten. */
    static final int MAX = 2000;
    /** A name that could not be read is asked again after this long, not at every display. */
    static final long ASK_AGAIN_MS = 10 * 60_000L;

    /** When each unknown name was last asked, by (address, id). */
    private final Map<String, Long> asked = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Long> eldest) {
            return size() > MAX;
        }
    };

    private final Map<String, String> names = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
            return size() > MAX;
        }
    };

    /** The name of {@code idUser} on {@code server}; {@code ""} when not known. */
    @NonNull
    public synchronized String name(@NonNull String server, @Nullable String idUser) {
        if (idUser == null) return "";
        final String name = names.get(TempleKey.of(server, idUser));
        return name == null ? "" : name;
    }

    /** Keeps a name read on {@code server}; an empty name is not kept. */
    public synchronized void put(@NonNull String server, @Nullable String idUser, @Nullable String name) {
        if (idUser == null || name == null || name.isBlank()) return;
        names.put(TempleKey.of(server, idUser), name);
    }

    /** The ids of {@code idUsers} whose name on {@code server} is not known yet, each once. */
    @NonNull
    public synchronized List<String> missing(@NonNull String server, @NonNull Collection<String> idUsers) {
        final List<String> missing = new ArrayList<>();
        for (String idUser : idUsers) {
            if (idUser == null || idUser.isEmpty() || missing.contains(idUser)) continue;
            if (!names.containsKey(TempleKey.of(server, idUser))) missing.add(idUser);
        }
        return missing;
    }

    /**
     * The ids of {@code idUsers} to ask {@code server} for now: not known, and not asked in the last
     * {@link #ASK_AGAIN_MS}; they count as asked from now.
     */
    @NonNull
    public synchronized List<String> toAsk(@NonNull String server, @NonNull Collection<String> idUsers, long now) {
        final List<String> ask = new ArrayList<>();
        for (String idUser : missing(server, idUsers)) {
            final String key = TempleKey.of(server, idUser);
            final Long last = asked.get(key);
            if (last != null && now - last < ASK_AGAIN_MS) continue;
            asked.put(key, now);
            ask.add(idUser);
        }
        return ask;
    }

    /** Forgets everything (the account signs out). */
    public synchronized void clear() {
        names.clear();
        asked.clear();
    }
}
