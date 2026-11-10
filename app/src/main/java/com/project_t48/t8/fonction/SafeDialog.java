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
 * Montrer une boîte de dialogue sans faire tomber l'application quand son écran s'en va.
 *
 * <p>Une réponse du réseau, un rappel du flux ou un {@code runOnUiThread} arrivent souvent après la fermeture de
 * l'écran (retour arrière, rotation, session expirée qui ramène à la connexion) : {@code show()} lève alors
 * {@code WindowManager.BadTokenException} et l'application se ferme. Ici, la boîte n'est simplement pas montrée.
 *
 * <p>Seulement pour les boîtes d'une activité : celles de la bulle (fenêtre superposée d'un service) n'en ont pas.
 */
public final class SafeDialog {

    private static final String TAG = "SafeDialog";

    private SafeDialog() {
    }

    /** L'écran de ce contexte peut-il encore recevoir une fenêtre ? */
    public static boolean canShow(@Nullable Context context) {
        final Activity activity = activityOf(context);
        return activity != null && !activity.isFinishing() && !activity.isDestroyed();
    }

    /**
     * Montre la boîte si son écran est encore là.
     *
     * @return vrai si elle est montrée
     */
    public static boolean show(@NonNull Dialog dialog) {
        if (!canShow(dialog.getContext())) return false;
        try {
            dialog.show();
            return true;
        } catch (WindowManager.BadTokenException | IllegalStateException gone) {
            // l'écran est parti entre la vérification et l'affichage
            Log.w(TAG, "boîte non montrée, écran fermé : " + gone);
            return false;
        }
    }

    /** L'activité derrière ce contexte (les boîtes l'enveloppent dans un thème), ou {@code null}. */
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
