package com.project_t48.t8.fonction;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

/**
 * Where the start of T8 stands, kept by the process; the first screen only draws it (bug of 2026-12-06, owner: « la
 * cause profonde est que les étapes sont linéaires, sortir du flux provoque une sortie du circuit »).
 *
 * <p>The start was a chain: each step called the next on the screen that started it, and the last one opened the next
 * screen. A screen away at that moment (home, the report of a problem, a rotation), or a window closed without
 * choosing (the confirmation of « Changer de serveur maître » refused), broke the chain: nothing followed, the screen
 * waited forever. A first relay kept the end for a screen to come, but a window once closed was still lost.
 *
 * <p>Now the start is a state, never a chain. The sequence and what follows it only move the state; the screen draws
 * the state whenever it is in front, whenever a window closes, and whenever the state moves. Whatever way the user
 * leaves the flow, coming back draws where it stands, and every state says what to show or to do:
 * <ul>
 *   <li>{@link Idle}: nothing runs, the screen starts the sequence;</li>
 *   <li>{@link Running}: the sequence (or what follows it) runs, the screen shows its last line;</li>
 *   <li>{@link Failed}: the window of the error and its choices, shown again as long as none is taken;</li>
 *   <li>{@link Notice}: a window T8 cannot go on after (an obsolete T8, circles missing), shown again;</li>
 *   <li>{@link Go}: the next screen, opened by the first screen shown.</li>
 * </ul>
 * A state that ends the start ({@link #ended}) goes back to {@link Idle} when the first screen leaves for good
 * ({@link #reset}): « Réessayer », the next screen, Back. Pure: tested on the JVM.
 */
public final class StartupFlow {

    /** Logcat tag of the start. */
    public static final String TAG = "T8Startup";

    /** Where the start stands. */
    public sealed interface State permits Idle, Running, Failed, Notice, Go {
    }

    /**
     * Nothing runs: the next screen shown starts the sequence.
     *
     * @param circlesReloaded true when the circles were asked again once already: missing again, they are an error
     */
    public record Idle(boolean circlesReloaded) implements State {
    }

    /** The sequence or what follows it runs; {@code line} is the last loading line, or {@code null}. */
    public record Running(@Nullable String line, boolean circlesReloaded) implements State {
    }

    /** The start failed: the steps that failed (key of the step, text), in their order. */
    public record Failed(@NonNull Map<String, String> errors) implements State {
        public Failed {
            errors = Collections.unmodifiableMap(new LinkedHashMap<>(errors));
        }
    }

    /** A window T8 cannot go on after: its title and its text. */
    public record Notice(@NonNull String title, @NonNull String message) implements State {
    }

    /** Where the start leads. */
    public enum Destination {
        /** The application itself. */
        MAIN,
        /** The login screen. */
        LOGIN,
        /** The server no longer knows the account: its data are erased and T8 starts from the first screen again. */
        RESTART
    }

    /**
     * The start leads to another screen.
     *
     * @param why for {@link Destination#LOGIN}, the extra that makes the login screen say why it opens, or
     *            {@code null}
     */
    public record Go(@NonNull Destination destination, @Nullable String why) implements State {
    }

    private final Executor ui;
    @NonNull
    private State state = new Idle(false);
    @Nullable
    private Consumer<State> watcher;

    /** @param ui where the screen is told (the display thread) */
    public StartupFlow(@NonNull Executor ui) {
        this.ui = ui;
    }

    /** Where the start stands now. */
    @NonNull
    public synchronized State state() {
        return state;
    }

    /** True for a state where the start is over: an error, a window, a destination. */
    public static boolean ended(@NonNull State state) {
        return state instanceof Failed || state instanceof Notice || state instanceof Go;
    }

    /**
     * A screen asks for the sequence: true when it must run it ({@link Idle} becomes {@link Running}), false when one
     * runs already or the start is over.
     */
    public synchronized boolean begin() {
        if (!(state instanceof Idle idle)) return false;
        move(new Running(null, idle.circlesReloaded()));
        return true;
    }

    /** A loading line, while the sequence runs. */
    public synchronized void progress(@NonNull String line) {
        if (state instanceof Running running) move(new Running(line, running.circlesReloaded()));
    }

    /** True while the circles are being asked again (the second pass of the sequence). */
    public synchronized boolean circlesReloaded() {
        return (state instanceof Running running && running.circlesReloaded())
                || (state instanceof Idle idle && idle.circlesReloaded());
    }

    /**
     * The circles are missing after the sequence: it runs again once, asking them again; true when it must (the caller
     * starts it), false when they were asked again already.
     */
    public synchronized boolean reloadCircles() {
        if (!(state instanceof Running running) || running.circlesReloaded()) return false;
        move(new Running(running.line(), true));
        return true;
    }

    /** The start is over: an error, a window or a destination. Ignored when no sequence runs (a late answer). */
    public synchronized void end(@NonNull State end) {
        if (!ended(end) || !(state instanceof Running)) return;
        move(end);
    }

    /**
     * The first screen leaves for good (« Réessayer », the next screen, Back): a start that is over is forgotten, the
     * next first screen runs a new one. A sequence that runs goes on.
     */
    public synchronized void reset() {
        if (ended(state)) move(new Idle(false));
    }

    /** The first screen shown: it is told the state now and at each move ({@code null}: nobody is told). */
    public synchronized void watch(@Nullable Consumer<State> screen) {
        watcher = screen;
        if (screen != null) {
            final State now = state;
            ui.execute(() -> screen.accept(now));
        }
    }

    /** The screen stops watching, if it is still the one watching. */
    public synchronized void unwatch(@NonNull Consumer<State> screen) {
        if (watcher == screen) watcher = null;
    }

    private void move(@NonNull State next) {
        state = next;
        final Consumer<State> screen = watcher;
        if (screen != null) ui.execute(() -> screen.accept(next));
    }
}
