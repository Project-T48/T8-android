package com.project_t48.t8.instances;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import com.projectt48.T7.chat.TempleKey;

/**
 * The favourite instances (HiF APRES-TESTS.md §20, owner, 2026-11-17): the secondary servers T8 follows in real time,
 * by WebSocket. The account's circle gives how many (« connexions en temps réel », bought on the master; 0 for every
 * circle for now). Every other instance is read by HTTP only, even a group it follows there. Pure.
 */
public final class Favourites {

    private Favourites() {
    }

    /** May one more favourite be chosen? */
    public static boolean canAdd(@NonNull List<String> favourites, int allowed) {
        return favourites.size() < Math.max(0, allowed);
    }

    /**
     * Chooses or drops {@code server}: dropped when chosen (always possible), chosen when the circle allows one more,
     * otherwise unchanged.
     */
    @NonNull
    public static List<String> toggle(@NonNull List<String> favourites, @NonNull String server, int allowed) {
        final String id = TempleKey.server(server);
        final List<String> next = new ArrayList<>(favourites);
        if (next.remove(id)) return next;
        if (canAdd(favourites, allowed)) next.add(id);
        return next;
    }

    /**
     * The favourites that get their WebSocket: those still in the list of instances, the first {@code allowed} in the
     * order chosen (a circle that gives fewer than before leaves the last ones on HTTP).
     */
    @NonNull
    public static List<String> live(@Nullable List<String> favourites, @NonNull Collection<String> instances, int allowed) {
        final List<String> live = new ArrayList<>();
        if (favourites == null) return live;
        final List<String> known = new ArrayList<>();
        for (String instance : instances) known.add(TempleKey.server(instance));
        for (String favourite : favourites) {
            if (live.size() >= Math.max(0, allowed)) break;
            if (favourite == null) continue;
            final String id = TempleKey.server(favourite);
            if (known.contains(id) && !live.contains(id)) live.add(id);
        }
        return live;
    }

    /** Is {@code server} among the favourites? */
    public static boolean chosen(@Nullable List<String> favourites, @NonNull String server) {
        if (favourites == null) return false;
        final String id = TempleKey.server(server);
        for (String favourite : favourites) if (favourite != null && TempleKey.server(favourite).equals(id)) return true;
        return false;
    }
}
