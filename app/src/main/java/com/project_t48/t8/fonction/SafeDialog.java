package com.project_t48.t8.fonction;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.ContextWrapper;
import android.util.Log;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Shows a dialog without crashing the application when its screen goes away.
 *
 * <p>A network answer, a stream callback or a {@code runOnUiThread} often arrive after the screen has closed (back
 * navigation, rotation, expired session leading back to the login): {@code show()} then throws {@code
 * WindowManager.BadTokenException} and the application closes. Here, the dialog is simply not shown.
 *
 * <p>Only for an activity's dialogs: the bubble's (overlay window of a service) have none.
 */
public final class SafeDialog {

    private static final String TAG = "SafeDialog";

    private SafeDialog() {
    }

    /** Can this context's screen still receive a window? */
    public static boolean canShow(@Nullable Context context) {
        final Activity activity = activityOf(context);
        return activity != null && !activity.isFinishing() && !activity.isDestroyed();
    }

    /**
     * Shows the dialog if its screen is still there.
     *
     * @return true if it is shown
     */
    public static boolean show(@NonNull Dialog dialog) {
        if (!canShow(dialog.getContext())) return false;
        try {
            dialog.show();
            return true;
        } catch (WindowManager.BadTokenException | IllegalStateException gone) {
            // the screen left between the check and the display
            Log.w(TAG, "boîte non montrée, écran fermé : " + gone);
            return false;
        }
    }

    /** The activity behind this context (dialogs wrap it in a theme), or {@code null}. */
    @Nullable
    static Activity activityOf(@Nullable Context context) {
        Context current = context;
        while (current instanceof ContextWrapper) {
            if (current instanceof Activity activity) return activity;
            current = ((ContextWrapper) current).getBaseContext();
        }
        return null;
    }
}
