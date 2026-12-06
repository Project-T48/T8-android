package com.project_t48.t8.design;

import android.app.Activity;
import android.util.Log;

import androidx.annotation.NonNull;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.fonction.NightMode;
import com.project_t48.t8.fonction.fonctionUserPreferences;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * The theme or the ambiance changes while T8 runs, and everything drawn takes it at once (owner, 2026-12-06: « le
 * système de sélection de thème actuellement il demande un redémarrage […] je pense que cela serait plus propre de le
 * rendre vraiment fonctionnel »). Before, the settings offered to restart the application.
 *
 * <p>What follows a change:
 * <ul>
 *   <li>the context of the application, its services and notifications ({@code T8Context.getAppContext}) is themed
 *       again ({@link T8Context#refreshTheme});</li>
 *   <li>the screen in front is drawn again: by AppCompat when its mode changes ({@code setDefaultNightMode} recreates
 *       it), by T8 otherwise (the ambiance alone, or a choice that gives the mode already shown);</li>
 *   <li>the screens behind are drawn again when they come back in front: each one remembers the {@link #generation()}
 *       it was drawn at ({@code activityBase});</li>
 *   <li>the bubble is built again by its service ({@code BubbleTheme}, told by the settings store): at once when folded,
 *       at its next folding when open.</li>
 * </ul>
 * A recreated screen keeps its state (the tab, the page of the settings), as for a rotation.
 */
public final class LookChange {

    /** The Logcat tag of a change of look. */
    public static final String TAG = "T8Look";

    /** Raised by each change: a screen drawn at an older value is drawn again. */
    private static final AtomicInteger generation = new AtomicInteger();

    private LookChange() {
    }

    /** The current generation of the look, remembered by a screen when it is drawn. */
    public static int generation() {
        return generation.get();
    }

    /** True when a screen drawn at generation {@code drawn} no longer shows the look of now. */
    public static boolean stale(int drawn) {
        return drawn != generation.get();
    }

    /**
     * True when T8 must recreate the screen in front itself: AppCompat only recreates a screen whose mode changes.
     *
     * @param shownDark  the mode the screen shows
     * @param wantedDark the mode the saved choice gives now
     */
    public static boolean recreateByHand(boolean shownDark, boolean wantedDark) {
        return shownDark == wantedDark;
    }

    /**
     * The theme or the ambiance was saved: applies it now. On the main thread, after the setting is written.
     *
     * @param front the screen in front (the settings), drawn again
     * @param what  what changed, for the log
     */
    public static void apply(@NonNull Activity front, @NonNull String what) {
        generation.incrementAndGet();
        T8Context.refreshTheme();
        final boolean shownDark = Look.isDark(front);
        final boolean wantedDark = NightMode.isDark(fonctionUserPreferences.getThemeChoice(),
                front.getApplicationContext().getResources().getConfiguration().uiMode);
        final boolean byHand = recreateByHand(shownDark, wantedDark);
        Log.i(TAG, what + " changé : " + (shownDark ? "sombre" : "clair") + " → " + (wantedDark ? "sombre" : "clair")
                + (byHand ? ", l'écran est redessiné par T8" : ", l'écran est redessiné par AppCompat"));
        NightMode.apply();
        if (byHand && !front.isFinishing() && !front.isDestroyed()) front.recreate();
    }
}
