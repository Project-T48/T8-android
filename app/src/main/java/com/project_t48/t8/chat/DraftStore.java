package com.project_t48.t8.chat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;
import java.util.function.BooleanSupplier;

/**
 * Le texte que l'utilisateur a commencé à écrire, par groupe : il le retrouve en revenant dans le groupe, et, quand
 * le réglage « Partager mes brouillons entre mes appareils » est mis (par défaut), sur ses autres appareils (defect
 * D15 of the tests of 2026-11-25, owner's decision in HiF IL-ECRIT.md §6).
 *
 * <p>Un brouillon est le texte entier de la saisie à l'instant où elle a changé — pas la suite du précédent. Its key
 * is the group under its server's address ({@code InstanceKey.of}). One store for the whole application: every chat
 * pane reads the same drafts, and a draft received for a group not shown waits there.
 *
 * <h2>The draft of another device</h2>
 * The account's other devices send their text as they type ({@link #remote}). The last text wins, with one guard: a
 * device where the user typed in the last {@link #LOCAL_GUARD_MS} is not overwritten under their fingers; the text
 * received is applied once the field has been idle that long, unless the user typed again meanwhile (their text,
 * sent after, is then the last). A message sent from another device clears the draft the same way; a message sent
 * from this one does not touch the draft typed here since ({@link #sentHere}).
 *
 * <p>Nothing of this leaves the device but through the stream frames of the composer; nothing is logged.
 */
public final class DraftStore {

    /** A field where the user typed this recently is not overwritten by the draft of another device. */
    public static final long LOCAL_GUARD_MS = 3_000;

    /** Hears a draft received from another device once applied; on the main thread. */
    public interface Listener {
        void draftChanged(@NonNull String key, @NonNull String text);
    }

    /** Runs a task after a delay, on the main thread. */
    public interface Later {
        void run(long delayMs, @NonNull Runnable task);
    }

    /** The setting « Partager mes brouillons entre mes appareils »; replaced by the tests. */
    static volatile BooleanSupplier sharing = () -> com.project_t48.t8.fonction.fonctionUserPreferences.isShareDrafts();
    /** Where the listeners are called: the main thread; replaced by the tests. */
    static volatile Executor ui = task -> com.project_t48.t8.fonction.fonctionCallHandlerSecure.runOnUiThread(task);
    /** Where a draft held back is applied later; replaced by the tests. */
    static volatile Later later = (delayMs, task) ->
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(task, delayMs);

    private static final Map<String, String> DRAFTS = new HashMap<>();
    /** When the user last typed in each field. */
    private static final Map<String, Long> LOCAL_EDITS = new HashMap<>();
    /** A draft received while the user was typing, applied once the field is idle. */
    private static final Map<String, String> HELD = new HashMap<>();
    /** The ids of the last messages sent from this device: their echo does not clear the draft typed since. */
    private static final Map<String, Boolean> SENT_HERE = new LinkedHashMap<String, Boolean>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest) {
            return size() > 64;
        }
    };
    private static final CopyOnWriteArrayList<Listener> LISTENERS = new CopyOnWriteArrayList<>();

    private DraftStore() {
    }

    /** True when the drafts are shared between the account's devices (the setting, on by default). */
    public static boolean sharing() {
        return sharing.getAsBoolean();
    }

    public static void addListener(@NonNull Listener listener) {
        LISTENERS.addIfAbsent(listener);
    }

    public static void removeListener(@NonNull Listener listener) {
        LISTENERS.remove(listener);
    }

    /**
     * Retient le texte de la saisie comme brouillon du groupe : the user typed it, now. A draft of another device held
     * back is dropped: this text is the newer.
     */
    public static synchronized void keep(@NonNull String key, @Nullable CharSequence text, long now) {
        DRAFTS.put(key, text != null ? text.toString() : "");
        LOCAL_EDITS.put(key, now);
        HELD.remove(key);
    }

    /** Le brouillon du groupe, ou une chaîne vide s'il n'y en a pas. */
    @NonNull
    public static synchronized String draftOf(@Nullable String key) {
        final String draft = key != null ? DRAFTS.get(key) : null;
        return draft != null ? draft : "";
    }

    /** Le message est parti : le groupe n'a plus de brouillon. */
    public static synchronized void discard(@NonNull String key) {
        DRAFTS.put(key, "");
        HELD.remove(key);
    }

    /** Le groupe n'existe plus : son brouillon non plus. */
    public static synchronized void forget(@Nullable String key) {
        if (key == null) return;
        DRAFTS.remove(key);
        LOCAL_EDITS.remove(key);
        HELD.remove(key);
    }

    /** A message leaves this device: its echo from HiF is not a message of another device. */
    public static synchronized void sentHere(@Nullable String idMessage) {
        if (idMessage != null) SENT_HERE.put(idMessage, Boolean.TRUE);
    }

    /** True for a message this device sent. */
    public static synchronized boolean wasSentHere(@Nullable String idMessage) {
        return idMessage != null && SENT_HERE.containsKey(idMessage);
    }

    /**
     * The draft of another device of the account (an empty text erases it): applied now, or held back while the user
     * types here ({@link #LOCAL_GUARD_MS}). Nothing when the drafts are not shared.
     */
    public static void remote(@NonNull String key, @NonNull String text, long now) {
        if (!sharing()) return;
        final long wait;
        synchronized (DraftStore.class) {
            wait = idleIn(key, now);
            if (wait > 0) {
                HELD.put(key, text);
            } else {
                HELD.remove(key);
                if (text.equals(DRAFTS.get(key)) || (text.isEmpty() && !DRAFTS.containsKey(key))) return;
                DRAFTS.put(key, text);
            }
        }
        if (wait > 0) later.run(wait, () -> applyHeld(key, System.currentTimeMillis()));
        else changed(key, text);
    }

    /** Applies the draft held back for {@code key} once its field is idle; waits again while the user types. */
    static void applyHeld(@NonNull String key, long now) {
        final String text;
        final long wait;
        synchronized (DraftStore.class) {
            text = HELD.get(key);
            if (text == null) return;
            wait = idleIn(key, now);
            if (wait <= 0) {
                HELD.remove(key);
                DRAFTS.put(key, text);
            }
        }
        if (wait > 0) later.run(wait, () -> applyHeld(key, System.currentTimeMillis()));
        else changed(key, text);
    }

    /** How long until the field of {@code key} has been idle {@link #LOCAL_GUARD_MS}; 0 when it is. */
    private static long idleIn(@NonNull String key, long now) {
        final Long typed = LOCAL_EDITS.get(key);
        return typed == null ? 0 : Math.max(0, typed + LOCAL_GUARD_MS - now);
    }

    private static void changed(@NonNull String key, @NonNull String text) {
        ui.execute(() -> {
            for (Listener listener : LISTENERS) listener.draftChanged(key, text);
        });
    }

    /** Forgets everything; for the tests. */
    static synchronized void clear() {
        DRAFTS.clear();
        LOCAL_EDITS.clear();
        HELD.clear();
        SENT_HERE.clear();
    }
}
