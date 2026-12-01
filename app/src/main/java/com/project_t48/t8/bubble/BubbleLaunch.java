package com.project_t48.t8.bubble;

import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.fonction.WindowDialogs;

/**
 * Opens a screen of T8 from anywhere, the bubble included (point G9 of the tests of 2026-11-25).
 *
 * <p>The bubble is an overlay window of the service, always above T8's screens: a screen opened from it (creating a
 * survey or an event, the purchases, the surveys and events of a group, the permission screen) opened underneath, the
 * bubble still unfolded over it, and the user could believe nothing had happened. Opened from a context with no
 * activity around it (the bubble), the screen now folds the bubble first, into its small round form, and gets a task
 * of its own as Android asks. From an activity nothing changes. {@code BubbleLaunchTest} checks that the packages the
 * bubble shows open their screens through here.
 */
public final class BubbleLaunch {

    /** The tag of the screens opened from the bubble in Logcat. */
    public static final String TAG = "T8Bubble";

    /** Folds the bubble shown; {@code null} while there is none. */
    @Nullable
    private static volatile Runnable folding;
    /** Opens the bubble shown again; {@code null} while there is none. */
    @Nullable
    private static volatile Runnable unfolding;

    private BubbleLaunch() {
    }

    /** The bubble is shown: this is how it folds. */
    static void attach(@NonNull Runnable folds) {
        attach(folds, null);
    }

    /** The bubble is shown: this is how it folds, and how it opens again. */
    static void attach(@NonNull Runnable folds, @Nullable Runnable unfolds) {
        folding = folds;
        unfolding = unfolds;
    }

    /** The bubble is gone; another one shown since keeps its own folding. */
    static void detach(@NonNull Runnable folds) {
        if (folding == folds) {
            folding = null;
            unfolding = null;
        }
    }

    /**
     * Opens the bubble again after a screen it folded for: the permission of the camera, of the photos or of the
     * position granted, what the user asked for opens inside the bubble, and stayed out of sight in the folded bubble
     * (the camera of the chat looked missing, HiF BUGS-2026-12-01.md §2).
     *
     * @param what names the screen in Logcat
     */
    public static void unfold(@NonNull String what) {
        final Runnable unfolds = unfolding;
        if (unfolds != null) unfolds.run();
        try {
            Log.i(TAG, unfolds != null ? "bulle rouverte après « " + what + " »" : "aucune bulle à rouvrir après « " + what + " »");
        } catch (RuntimeException notOnAndroid) {
            // the unit tests run without Android's log
        }
    }

    /**
     * Opens the screen; from the bubble, the bubble folds first.
     *
     * @param what names the screen in Logcat
     */
    public static void open(@NonNull Context context, @NonNull Intent intent, @NonNull String what) {
        if (foldIfBubble(context, what)) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }

    /**
     * Folds the bubble when {@code context} has no activity around it, which is the bubble's case: a screen is about
     * to open, and it must not open underneath the bubble.
     *
     * @return true when the context has no activity (the screen needs {@link Intent#FLAG_ACTIVITY_NEW_TASK})
     */
    public static boolean foldIfBubble(@Nullable Context context, @NonNull String what) {
        if (WindowDialogs.insideActivity(context)) return false;
        final Runnable folds = folding;
        if (folds != null) folds.run();
        try {
            Log.i(TAG, "écran « " + what + " » ouvert hors d'un écran de T8"
                    + (folds != null ? ", bulle repliée" : ", aucune bulle à replier"));
        } catch (RuntimeException notOnAndroid) {
            // the unit tests run without Android's log
        }
        return true;
    }
}
