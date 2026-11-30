package com.project_t48.t8.alerts;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The errors of T8 (the server unreachable, a fault of the local database), shown with the alerts (owner, 2026-11-30:
 * « réunir avec alert »): one page « Erreurs » in the Alerts section, counted on its tab. They used to be cards behind
 * the information button of the main screen.
 *
 * <p>Kept for the life of the process, as those cards were. The same error told again (the server unreachable at each
 * tick of the poll) is one line that counts its repeats and comes back as unread, never a new line each time; the
 * newest come first, at most {@link #MAX} lines. Pure and thread-safe: listeners are told on the caller's thread.
 */
public final class AppErrors {

    /** The most lines kept: the oldest go. */
    public static final int MAX = 50;

    /**
     * One error: its title, its text, when it was last told, how many times, whether it was seen since.
     *
     * @param id a number of its own, for the list
     */
    public record Entry(long id, @NonNull String title, @NonNull String message, long at, int times, boolean read) {
    }

    private static final AppErrors PROCESS = new AppErrors();

    private final List<Entry> entries = new ArrayList<>();
    private final List<Runnable> listeners = new CopyOnWriteArrayList<>();
    private long nextId = 1;

    /** One list per process ({@link #get}); a test makes its own. */
    AppErrors() {
    }

    /** The errors of the process. */
    @NonNull
    public static AppErrors get() {
        return PROCESS;
    }

    /** Tells an error. */
    public void add(@NonNull String title, @NonNull String message, long at) {
        synchronized (entries) {
            final Entry first = entries.isEmpty() ? null : entries.get(0);
            if (first != null && first.title().equals(title) && first.message().equals(message)) {
                entries.set(0, new Entry(first.id(), title, message, at, first.times() + 1, false));
            } else {
                entries.add(0, new Entry(nextId++, title, message, at, 1, false));
                while (entries.size() > MAX) entries.remove(entries.size() - 1);
            }
        }
        changed();
    }

    /** The errors, newest first. */
    @NonNull
    public List<Entry> all() {
        synchronized (entries) {
            return List.copyOf(entries);
        }
    }

    /** How many were not seen. */
    public int unread() {
        synchronized (entries) {
            int unread = 0;
            for (Entry entry : entries) if (!entry.read()) unread++;
            return unread;
        }
    }

    /** All seen (their page is open). */
    public void markRead() {
        boolean marked = false;
        synchronized (entries) {
            for (int i = 0; i < entries.size(); i++) {
                final Entry entry = entries.get(i);
                if (entry.read()) continue;
                entries.set(i, new Entry(entry.id(), entry.title(), entry.message(), entry.at(), entry.times(), true));
                marked = true;
            }
        }
        if (marked) changed();
    }

    /** Empties the page. */
    public void clear() {
        synchronized (entries) {
            if (entries.isEmpty()) return;
            entries.clear();
        }
        changed();
    }

    public void addListener(@NonNull Runnable listener) {
        listeners.add(listener);
    }

    public void removeListener(@NonNull Runnable listener) {
        listeners.remove(listener);
    }

    private void changed() {
        for (Runnable listener : listeners) listener.run();
    }
}
