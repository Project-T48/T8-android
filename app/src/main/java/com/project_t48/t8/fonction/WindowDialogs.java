package com.project_t48.t8.fonction;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.ContextWrapper;
import android.util.Log;
import android.view.Window;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

/**
 * Opens a dialog from any context (defect D20 of the tests of 2026-11-25).
 *
 * <p>From an activity, the dialog follows the activity. From the bubble, a window of the service with no activity around
 * it, the dialog must be an overlay window: otherwise Android refuses it ({@code BadTokenException: token null is not
 * valid}) and T8 is killed. That is what the « contenu complexe » button of the chat did (G8): its dialogs were built
 * with the bubble's context and shown as they were. {@link fonctionT8Dialog} already set the type; every dialog of the
 * chat now goes through here ({@code WindowDialogsTest} checks it).
 */
public final class WindowDialogs {

    /** The tag of the dialogs in Logcat. */
    public static final String TAG = "T8Dialog";

    private WindowDialogs() {
    }

    /**
     * Builds and shows the dialog (a {@code MaterialAlertDialogBuilder} or a plain builder), as an overlay window when its
     * context has no activity. A dialog Android refuses all
     * the same (the overlay permission withdrawn meanwhile) is logged instead of killing T8.
     *
     * @param what names the dialog in Logcat
     * @return the dialog shown, or {@code null} when Android refused it
     */
    @Nullable
    public static AlertDialog show(@NonNull AlertDialog.Builder builder, @NonNull String what) {
        final AlertDialog dialog = builder.create();
        final boolean overlay = applyWindowType(dialog, builder.getContext());
        try {
            dialog.show();
            Log.i(TAG, "fenêtre « " + what + " » ouverte" + (overlay ? " (bulle, superposition)" : ""));
            return dialog;
        } catch (WindowManager.BadTokenException refused) {
            Log.e(TAG, "fenêtre « " + what + " » refusée par Android" + (overlay ? " (bulle, superposition)" : "")
                    + " : " + refused.getMessage());
            return null;
        }
    }

    /**
     * Sets the window type of a dialog: an overlay only when its context has no activity (a service, the application).
     * From an activity the dialog follows that activity: an overlay there would need the overlay permission and would
     * pop up over the other applications if the user had left meanwhile.
     *
     * @return true when the dialog became an overlay window
     */
    public static boolean applyWindowType(@NonNull Dialog dialog, @Nullable Context context) {
        if (insideActivity(context)) return false;
        final Window window = dialog.getWindow();
        if (window == null) return false;
        window.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY);
        return true;
    }

    /** True when the context is an activity, or wraps one. */
    public static boolean insideActivity(@Nullable Context context) {
        Context current = context;
        while (current != null) {
            if (current instanceof Activity) return true;
            if (!(current instanceof ContextWrapper wrapper)) return false;
            final Context base = wrapper.getBaseContext();
            if (base == current) return false;
            current = base;
        }
        return false;
    }
}
