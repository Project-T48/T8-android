package com.project_t48.t8.activity;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.project_t48.t8.fonction.fonctionUserPreferences;

/**
 * Ce que toutes les activités de T8 font de la même façon : appliquer le thème choisi par
 * l'utilisateur, et tenir le dialogue qu'elles affichent.
 *
 * <h2>Le thème</h2>
 * Il se pose avant {@code super.onCreate} : après, la fenêtre est déjà bâtie avec celui du manifeste.
 * La ligne était recopiée dans quatre écrans (RS-35) ; l'un d'eux la posait après {@code super.onCreate}.
 *
 * <h2>Le dialogue</h2>
 * Un dialogue retient son activité. Celle-ci en garde donc un seul, remplace l'ancien par le suivant
 * et le ferme à sa destruction ; un dialogue qui survivrait à son écran le ferait fuir. Les dialogues
 * se posent par {@link #showDialog}, de l'extérieur comme de l'intérieur (voir
 * {@code fonctionModificationInterface.DisplayDialog}).
 */
public abstract class activityBase extends AppCompatActivity {

    @Nullable
    private AlertDialog alert;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        setTheme(fonctionUserPreferences.getThemes());
        super.onCreate(savedInstanceState);
    }

    /**
     * Montre un dialogue de cet écran, à la place de celui qui était affiché.
     */
    public void showDialog(@NonNull AlertDialog dialog) {
        dismissDialog();
        alert = dialog;
        dialog.show();
    }

    /**
     * Ferme le dialogue affiché, s'il y en a un. Un écran qui passe en pause le fait pour que la fenêtre
     * ne reste pas par-dessus une autre application.
     */
    protected final void dismissDialog() {
        if (alert == null) return;
        try {
            alert.dismiss();
        } catch (IllegalArgumentException ignored) {
            // fenêtre déjà détachée : il n'y a plus rien à fermer
        }
        alert = null;
    }

    @Override
    protected void onDestroy() {
        // refermé même quand l'activité se termine : c'est alors que la fenêtre fuit
        dismissDialog();
        super.onDestroy();
    }
}
