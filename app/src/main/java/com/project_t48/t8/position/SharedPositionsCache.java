package com.project_t48.t8.position;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.model.modelSharedPosition;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The positions shared in the groups, as this phone knows them (HiF APRES-TESTS.md §1): read when the map of a group
 * opens, then kept up to date by the alerts {@code position} of the stream. In memory only, like on HiF.
 */
public final class SharedPositionsCache {

    /** Told when the positions of a group changed; called on the thread that changed them. */
    public interface Listener {
        void changed(@NonNull String idGroup);
    }

    private static final ConcurrentHashMap<String, ConcurrentHashMap<String, modelSharedPosition>> BY_GROUP =
            new ConcurrentHashMap<>();
    private static final CopyOnWriteArrayList<Listener> LISTENERS = new CopyOnWriteArrayList<>();

    private SharedPositionsCache() {
    }

    /** A position received (an alert, or this phone's own share): kept, or dropped when its member stopped. */
    public static void apply(@Nullable modelSharedPosition position) {
        if (position == null || position.idGroup() == null || position.idUser() == null) return;
        final ConcurrentHashMap<String, modelSharedPosition> group = BY_GROUP.computeIfAbsent(position.idGroup(),
                id -> new ConcurrentHashMap<>());
        if (position.stopped()) group.remove(position.idUser());
        else group.put(position.idUser(), position);
        changed(position.idGroup());
    }

    /** The positions of a group as HiF gave them now: they replace what was known. */
    public static void replace(@NonNull String idGroup, @NonNull List<modelSharedPosition> positions) {
        final ConcurrentHashMap<String, modelSharedPosition> group = new ConcurrentHashMap<>();
        for (modelSharedPosition position : positions) {
            if (position != null && position.idUser() != null && !position.stopped()) group.put(position.idUser(), position);
        }
        BY_GROUP.put(idGroup, group);
        changed(idGroup);
    }

    /** The positions of a group still shown at this time, the ended ones dropped. */
    @NonNull
    public static List<modelSharedPosition> of(@NonNull String idGroup, long now) {
        final List<modelSharedPosition> shown = new ArrayList<>();
        final ConcurrentHashMap<String, modelSharedPosition> group = BY_GROUP.get(idGroup);
        if (group == null) return shown;
        for (Map.Entry<String, modelSharedPosition> entry : group.entrySet()) {
            if (entry.getValue().shownAt(now)) shown.add(entry.getValue());
            else group.remove(entry.getKey(), entry.getValue());
        }
        return shown;
    }

    public static void listen(@NonNull Listener listener) {
        LISTENERS.addIfAbsent(listener);
    }

    public static void forget(@NonNull Listener listener) {
        LISTENERS.remove(listener);
    }

    /** Everything forgotten: the account signed out. */
    public static void clear() {
        BY_GROUP.clear();
    }

    private static void changed(@NonNull String idGroup) {
        for (Listener listener : LISTENERS) listener.changed(idGroup);
    }
}
