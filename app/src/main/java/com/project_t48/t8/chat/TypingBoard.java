package com.project_t48.t8.chat;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Who is typing, per group of each server (defect D15 of the tests of 2026-11-25, owner's decision in HiF
 * IL-ECRIT.md §6): one line per group, naming everyone typing there.
 *
 * <p>"Is typing" used to be a row of the message list, keyed by the id of the message to come: one row per message
 * and per device, rows left empty or doubled when typing was erased and taken up again (D9, D15). It is now a board
 * of its own, which no message list holds: a group not shown keeps its typists, and its line is there when it opens.
 * The account itself is a typist like the others when it types on another device (its frames come from HiF only to
 * its other devices).
 *
 * <p>A typist not heard again for {@link #MAX_AGE_MS} goes (its end may never come: application killed, stream cut);
 * the author repeats the announcement every {@link TypingPresence#REFRESH_MS} while typing. Any thread.
 */
public final class TypingBoard {

    /** The longest a typist stays without news (owner, 2026-11-24: one minute). */
    public static final long MAX_AGE_MS = 60_000;

    /** Hears the changes of the board: a typist came or went in a group. Called on the thread of the change. */
    public interface Listener {
        void typingChanged(@NonNull String server, @NonNull String idGroup);
    }

    /** Per server and group: each typist and when it was last heard, in the order they began. */
    private static final Map<String, LinkedHashMap<String, Long>> BOARD = new HashMap<>();
    private static final CopyOnWriteArrayList<Listener> LISTENERS = new CopyOnWriteArrayList<>();

    private TypingBoard() {
    }

    public static void addListener(@NonNull Listener listener) {
        LISTENERS.addIfAbsent(listener);
    }

    public static void removeListener(@NonNull Listener listener) {
        LISTENERS.remove(listener);
    }

    @NonNull
    private static String key(@NonNull String server, @NonNull String idGroup) {
        return server + "\n" + idGroup;
    }

    /**
     * An announcement of {@code idUser} in a group.
     *
     * @return true when it begins a typing (it was not typing there, or not heard for {@link #MAX_AGE_MS}): the
     * notification « X écrit dans G » is shown once per typing, not once per frame
     */
    public static boolean heard(@NonNull String server, @NonNull String idGroup, @NonNull String idUser, long now) {
        final boolean began;
        synchronized (BOARD) {
            final LinkedHashMap<String, Long> typists = BOARD.computeIfAbsent(key(server, idGroup),
                    k -> new LinkedHashMap<>());
            final Long last = typists.get(idUser);
            began = last == null || now - last >= MAX_AGE_MS;
            // a typing that begins again goes to the end of the line
            if (began) typists.remove(idUser);
            typists.put(idUser, now);
        }
        if (began) changed(server, idGroup);
        return began;
    }

    /** The typing of {@code idUser} in a group is over: its end, or its message, came. */
    public static void ended(@NonNull String server, @NonNull String idGroup, @NonNull String idUser) {
        final boolean removed;
        synchronized (BOARD) {
            final LinkedHashMap<String, Long> typists = BOARD.get(key(server, idGroup));
            removed = typists != null && typists.remove(idUser) != null;
            if (typists != null && typists.isEmpty()) BOARD.remove(key(server, idGroup));
        }
        if (removed) changed(server, idGroup);
    }

    /** The typists of a group, in the order they began; those not heard for {@link #MAX_AGE_MS} are dropped. */
    @NonNull
    public static List<String> typists(@NonNull String server, @NonNull String idGroup, long now) {
        final List<String> live = new ArrayList<>();
        synchronized (BOARD) {
            final LinkedHashMap<String, Long> typists = BOARD.get(key(server, idGroup));
            if (typists == null) return live;
            final Iterator<Map.Entry<String, Long>> entries = typists.entrySet().iterator();
            while (entries.hasNext()) {
                final Map.Entry<String, Long> entry = entries.next();
                if (now - entry.getValue() >= MAX_AGE_MS) entries.remove();
                else live.add(entry.getKey());
            }
            if (typists.isEmpty()) BOARD.remove(key(server, idGroup));
        }
        return live;
    }

    /** {@code idUser} left the stream of a server, or a group there: it types nowhere there any more. */
    public static void removeAuthor(@NonNull String server, @NonNull String idUser) {
        final List<String> groups = new ArrayList<>();
        synchronized (BOARD) {
            final String prefix = server + "\n";
            final Iterator<Map.Entry<String, LinkedHashMap<String, Long>>> entries = BOARD.entrySet().iterator();
            while (entries.hasNext()) {
                final Map.Entry<String, LinkedHashMap<String, Long>> entry = entries.next();
                if (!entry.getKey().startsWith(prefix) || entry.getValue().remove(idUser) == null) continue;
                groups.add(entry.getKey().substring(prefix.length()));
                if (entry.getValue().isEmpty()) entries.remove();
            }
        }
        for (String idGroup : groups) changed(server, idGroup);
    }

    /** The stream of a server closed: nothing heard there is known any more. */
    public static void clearServer(@NonNull String server) {
        final List<String> groups = new ArrayList<>();
        synchronized (BOARD) {
            final String prefix = server + "\n";
            final Iterator<String> keys = BOARD.keySet().iterator();
            while (keys.hasNext()) {
                final String key = keys.next();
                if (!key.startsWith(prefix)) continue;
                groups.add(key.substring(prefix.length()));
                keys.remove();
            }
        }
        for (String idGroup : groups) changed(server, idGroup);
    }

    /** Forgets everything; for the tests. */
    static void clear() {
        synchronized (BOARD) {
            BOARD.clear();
        }
    }

    private static void changed(@NonNull String server, @NonNull String idGroup) {
        for (Listener listener : LISTENERS) listener.typingChanged(server, idGroup);
    }
}
