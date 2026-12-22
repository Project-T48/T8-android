package com.project_t48.t8.shell;

import android.graphics.Color;
import android.os.Build;
import android.view.View;

import androidx.activity.ComponentActivity;
import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;


/**
 * The system bars of the main screen: the edge-to-edge the system imposes since Android 15, the distance the content
 * must keep, and the colour of the icons (RS-34). The calculations are in {@link SystemBarRules}.
 *
 * <p>Everything is inert before Android 15: the window already stops at the bars there, and nothing changes. None of
 * this has been seen on a device running Android 15 or later.
 */
public final class SystemBars {

    private SystemBars() {
    }

    private static boolean enforced() {
        return SystemBarRules.isEdgeToEdgeEnforced(Build.VERSION.SDK_INT);
    }

    /**
     * Declares edge-to-edge, with transparent bars. To be called before {@code super.onCreate}, once the theme is
     * set: the window is built with the theme it then finds.
     *
     * <p>The icons follow the screen's theme ({@code SystemBarStyle.auto}): dark on the light background of the light
     * theme, light on the dark background of the dark theme. The drawer, light or dark like the screen, never makes
     * them unreadable.
     */
    public static void enable(@NonNull ComponentActivity activity) {
        if (!enforced()) return;
        EdgeToEdge.enable(activity,
                SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
                SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT));
    }

    /**
     * Keeps {@code content} clear of the bars, the cutout and the keyboard.
     *
     * <p>The distance is computed from the insets that reach {@code root}, not from the window's: if the system had
     * already taken them into account, none arrives any more and nothing is counted twice. The insets go on intact,
     * so that the drawer (a child of {@code root}) takes its own into account.
     *
     * @param root    the view that receives the insets
     * @param content the view kept clear, child of {@code root}
     */
    public static void padContent(@NonNull View root, @NonNull View content) {
        if (!enforced()) return;
        // the padding the content already had stays inside the distance
        final int left = content.getPaddingLeft();
        final int top = content.getPaddingTop();
        final int right = content.getPaddingRight();
        final int bottom = content.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            final Insets pad = SystemBarRules.contentPadding(
                    windowInsets.getInsets(WindowInsetsCompat.Type.systemBars()),
                    windowInsets.getInsets(WindowInsetsCompat.Type.displayCutout()),
                    windowInsets.getInsets(WindowInsetsCompat.Type.ime()));
            content.setPadding(left + pad.left, top + pad.top, right + pad.right, bottom + pad.bottom);
            journal(content, pad);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(root);
    }

    /** Logcat tag of the space kept from the bars. */
    public static final String TAG = "T8Bars";

    /** Writes the space a screen keeps from the bars, each time it changes (the keyboard, a rotation, a notch). */
    private static void journal(@NonNull View content, @NonNull Insets pad) {
        final String now = pad.left + "/" + pad.top + "/" + pad.right + "/" + pad.bottom;
        if (now.equals(content.getTag(com.project_t48.t8.R.id.system_bars_pad))) return;
        content.setTag(com.project_t48.t8.R.id.system_bars_pad, now);
        android.util.Log.i(TAG, content.getContext().getClass().getSimpleName()
                + " : écart des barres gauche/haut/droite/bas = " + now + " px");
    }

    /**
     * Like {@link #padContent(View, View)}, and {@code hiddenWithKeyboard} (the main screen's tab bar) hides as long
     * as the keyboard is open: it does not take its place above the keyboard. The hiding holds on all versions; the
     * distance, only where edge-to-edge is imposed.
     */
    public static void padContent(@NonNull View root, @NonNull View content, @NonNull View hiddenWithKeyboard) {
        final boolean enforced = enforced();
        final int left = content.getPaddingLeft();
        final int top = content.getPaddingTop();
        final int right = content.getPaddingRight();
        final int bottom = content.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            final boolean keyboard = windowInsets.isVisible(WindowInsetsCompat.Type.ime());
            hiddenWithKeyboard.setVisibility(keyboard ? View.GONE : View.VISIBLE);
            if (enforced) {
                final Insets pad = SystemBarRules.contentPadding(
                        windowInsets.getInsets(WindowInsetsCompat.Type.systemBars()),
                        windowInsets.getInsets(WindowInsetsCompat.Type.displayCutout()),
                        windowInsets.getInsets(WindowInsetsCompat.Type.ime()));
                content.setPadding(left + pad.left, top + pad.top, right + pad.right, bottom + pad.bottom);
                journal(content, pad);
            }
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(root);
    }
}
