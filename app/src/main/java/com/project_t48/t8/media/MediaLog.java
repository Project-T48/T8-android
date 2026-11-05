package com.project_t48.t8.media;

import android.util.Log;

import androidx.annotation.NonNull;

/**
 * Ce que les reprises de lecture des médias disent dans le journal de l'appareil (logcat, étiquette
 * {@value #TAG}) : de quoi savoir, après une période de test, combien de lectures ont dû être redemandées et
 * pourquoi elles ont été abandonnées. Ni chemin, ni identifiant : seulement le genre de média et le motif.
 */
public final class MediaLog {

    public static final String TAG = "T8Media";

    private MediaLog() {
    }

    /** Une lecture a échoué et sera redemandée. */
    public static void retry(@NonNull String what, @NonNull MediaFailure failure, int retriesDone, long delayMillis) {
        Log.i(TAG, what + " : " + failure + ", reprise " + retriesDone + " dans " + delayMillis + " ms");
    }

    /** Une lecture est abandonnée : plus d'essai, ou un échec définitif. */
    public static void giveUp(@NonNull String what, @NonNull MediaFailure failure) {
        Log.w(TAG, what + " : abandonné (" + failure + ")");
    }
}
