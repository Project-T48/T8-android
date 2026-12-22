package com.project_t48.t8.shell;

import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;

/**
 * The main screen's rules regarding the system bars, without a view or a window: when it must deal with them, what
 * the content keeps clear of, and what colour the bars' icons are.
 *
 * <h2>Why</h2>
 * Since target 35, Android 15 and later draw the application under the system bars (RS-34). Nothing kept clear: the
 * toolbar went under the clock, the gesture bar covered the bottom of the screen, and the keyboard no longer pushed
 * the content (the window is no longer resized for it). Before Android 15 the window stops at the bars: these rules
 * are never applied there.
 */
public final class SystemBarRules {

    /**
     * The first Android version that imposes edge-to-edge display on applications whose target is 35 or more (Android
     * 15).
     */
    static final int EDGE_TO_EDGE_ENFORCED_SDK = 35;

    private SystemBarRules() {
    }

    /**
     * True if the system imposes edge-to-edge on this Android version. Only these versions have insets to respect, a
     * keyboard to follow and bar icons to tint; on the others, nothing is touched.
     */
    public static boolean isEdgeToEdgeEnforced(int sdkInt) {
        return sdkInt >= EDGE_TO_EDGE_ENFORCED_SDK;
    }

    /**
     * The space the content leaves free on each side.
     *
     * <p>Insets overlap instead of adding up: the cutout and the status bar take the same edge, and the keyboard is
     * drawn on top of the navigation bar. So the largest is what counts.
     *
     * @param systemBars the space taken by the status bar and the navigation bar
     * @param cutout     the space taken by the cutout
     * @param ime        the space taken by the keyboard (zero when it is closed)
     */
    @NonNull
    public static Insets contentPadding(@NonNull Insets systemBars, @NonNull Insets cutout, @NonNull Insets ime) {
        return Insets.max(Insets.max(systemBars, cutout), Insets.of(0, 0, 0, ime.bottom));
    }
}
