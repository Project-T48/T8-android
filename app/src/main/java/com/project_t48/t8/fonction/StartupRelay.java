package com.project_t48.t8.fonction;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.concurrent.Executor;
import java.util.function.Consumer;

/**
 * The startup sequence lives with the process; the first screen only watches it (bug of 2026-12-06: « effectuer des
 * actions sur le splash screen coupe la suite des opérations, cela est dû au fonctionnement linéaire de l'activité 0 »).
 *
 * <p>The sequence wrote into the screen that started it. Sent to the background (home, another application) or
 * created again (rotation, theme), that screen was stopped or gone when the sequence ended, and nothing followed; a
 * screen created again even started a second sequence. Now the sequence tells this relay, the relay tells the screen
 * that is shown: the last loading line at once, the end once a screen is there to act on it. A screen that comes back
 * finds the end waiting.
 *
 * @param <S> what watches: the first screen
 */
public final class StartupRelay<S> {

    /** Logcat tag of the relay. */
    public static final String TAG = "T8Startup";

    private final Executor ui;
    private boolean running;
    @Nullable
    private S watcher;
    @Nullable
    private Consumer<S> lastProgress;
    @Nullable
    private Consumer<S> pendingEnd;

    /** @param ui where what is told to the screen runs (the display thread) */
    public StartupRelay(@NonNull Executor ui) {
        this.ui = ui;
    }

    /**
     * A screen asks for the sequence: true when it must start one, false when one runs already or its end waits for a
     * screen (a rotation, a screen back from the background).
     */
    public synchronized boolean begin() {
        if (running || pendingEnd != null) return false;
        running = true;
        lastProgress = null;
        return true;
    }

    /** A step of the sequence (the loading line): told now to the screen shown, kept for the next one. */
    public synchronized void progress(@NonNull Consumer<S> step) {
        lastProgress = step;
        final S now = watcher;
        if (now != null) ui.execute(() -> step.accept(now));
    }

    /** The end of the sequence: told to the screen shown, or kept until one is. */
    public synchronized void end(@NonNull Consumer<S> end) {
        running = false;
        final S now = watcher;
        if (now != null) {
            ui.execute(() -> end.accept(now));
        } else {
            pendingEnd = end;
        }
    }

    /** A screen is shown: it gets the last loading line, and the end when it waits. */
    public synchronized void attach(@NonNull S screen) {
        watcher = screen;
        final Consumer<S> step = lastProgress;
        if (step != null) ui.execute(() -> step.accept(screen));
        final Consumer<S> end = pendingEnd;
        pendingEnd = null;
        if (end != null) ui.execute(() -> end.accept(screen));
    }

    /** A screen is no longer shown (stopped, gone): nothing is told to it any more. */
    public synchronized void detach(@NonNull S screen) {
        if (watcher == screen) watcher = null;
    }

    /** True while a sequence runs (Logcat). */
    public synchronized boolean running() {
        return running;
    }

    /** True while an end waits for a screen (Logcat). */
    public synchronized boolean waiting() {
        return pendingEnd != null;
    }
}
