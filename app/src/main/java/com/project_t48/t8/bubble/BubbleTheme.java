package com.project_t48.t8.bubble;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.enumClass.enumSetting;

import java.util.Locale;

/**
 * The one look of the bubble (bug of 2026-12-01, HiF BUGS-2026-12-01.md §2: « le thème ne suit que partiellement la
 * bulle, elle affiche parfois les 2 couleurs d'ambiance »).
 *
 * <p>The bubble was drawn from two contexts at once: its views were inflated in the mode the user chose
 * ({@code NightMode.themed}), while its glass ({@code Look.of}) was read in the application context, whose mode is the
 * system's. With the user's choice different from the system's, « Fermer » was dark on a light panel, and each mode
 * brought its own ambiance of the couple (part 6). When the system's mode or the ambiance changed while the bubble
 * lived, the surfaces drawn before kept the former look and those drawn after took the new one.
 *
 * <p>Now one context, its mode frozen when the bubble is posed, draws all of it ({@code NightMode.frozen}); this class
 * says what that look was ({@link Signature}) and whether it is still the one wanted. When it is not, the service
 * builds the bubble again (never while it is open: at its next folding). Pure: tested on the JVM.
 */
public final class BubbleTheme {

    /** The Logcat tag of the look of the bubble. */
    public static final String TAG = "T8BubbleTheme";

    private BubbleTheme() {
    }

    /**
     * What a bubble was drawn with: its mode and the accent of its ambiance (the colour of the couple for that mode, or
     * the default accent of the mode).
     */
    public record Signature(boolean dark, int accent) {

        /** « sombre, ambiance #1E88E5 », for the log. */
        @NonNull
        public String describe() {
            return (dark ? "sombre" : "clair") + ", ambiance #"
                    + String.format(Locale.ROOT, "%06X", accent & 0xFFFFFF);
        }
    }

    /**
     * True when a bubble drawn with {@code drawn} no longer shows what {@code wanted} says: another mode, or another
     * ambiance. A bubble never drawn yet ({@code null}) is not stale: there is nothing to build again.
     */
    public static boolean stale(@Nullable Signature drawn, @NonNull Signature wanted) {
        return drawn != null && !drawn.equals(wanted);
    }

    /** True for a setting that changes the look of the bubble: the theme, the accent, the ambiance of either mode. */
    public static boolean changesLook(@Nullable enumSetting key) {
        return key == enumSetting.themeMode || key == enumSetting.colorTheme || key == enumSetting.ambianceLight
                || key == enumSetting.ambianceDark;
    }

    // ------------------------------------------------------------------ the settings that change the look

    /** Told when a setting of the look changes: the service of the bubble while it lives, nobody otherwise. */
    @Nullable
    private static volatile Runnable onLookChanged;

    /** The service of the bubble listens ({@code null}: it stops listening). */
    public static void listen(@Nullable Runnable listener) {
        onLookChanged = listener;
    }

    /**
     * A setting was saved: when it changes the look and a bubble lives, the bubble checks its look again. Called by the
     * settings store, on any thread; the listener posts its work to the main thread itself.
     */
    public static void settingSaved(@Nullable enumSetting key) {
        if (!changesLook(key)) return;
        final Runnable listener = onLookChanged;
        if (listener == null) return;
        try {
            Log.i(TAG, "réglage « " + key + " » changé : la bulle relit son thème");
        } catch (RuntimeException ignored) {
            // the JVM tests have no Logcat
        }
        listener.run();
    }
}
