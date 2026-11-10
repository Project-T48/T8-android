package com.project_t48.t8.activity;

import android.content.Context;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.project_t48.t8.fonction.NightMode;
import com.project_t48.t8.shell.SystemBars;

/**
 * Ce que toutes les activités de T8 font de la même façon : appliquer le thème choisi par
 * l'utilisateur, déclarer le bord à bord de celles qui le gèrent, et tenir le dialogue qu'elles
 * affichent.
 *
 * <h2>Le thème</h2>
 * Le thème est unique ({@code Theme.T8}, celui du manifeste) ; le réglage « Design » de l'utilisateur
 * choisit sa version claire ou sombre par le mode nuit d'AppCompat ({@link NightMode#apply}). Il se pose
 * dans {@link #attachBaseContext} : AppCompat y calcule la configuration de l'activité, avant la
 * construction de la fenêtre. La ligne {@code setTheme(getThemes())} était recopiée dans quatre
 * écrans (RS-35) ; l'un d'eux la posait après {@code super.onCreate}.
 *
 * <h2>Les barres système</h2>
 * Depuis Android 15 le système dessine toute application sous ses barres (RS-34). Un écran qui s'en
 * écarte lui-même le dit par {@link #drawsBehindSystemBars} ; la déclaration se fait ici parce qu'elle
 * a sa place dans le cycle de vie : après le thème, avant la construction de la fenêtre.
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
    protected void attachBaseContext(@NonNull Context newBase) {
        // relu du disque à chaque activité : un réglage changé s'applique dès l'écran qui suit
        NightMode.apply();
        super.attachBaseContext(newBase);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        if (drawsBehindSystemBars()) SystemBars.enable(this);
        super.onCreate(savedInstanceState);
    }

    /**
     * Vrai si cet écran s'écarte lui-même des barres système (voir {@link SystemBars#padContent}). Faux
     * par défaut : les écrans qui ne s'en occupent pas restent comme ils sont.
     */
    protected boolean drawsBehindSystemBars() {
        return false;
    }

    /**
     * Montre un dialogue de cet écran, à la place de celui qui était affiché.
     */
    public void showDialog(@NonNull AlertDialog dialog) {
        dismissDialog();
        // une session qui expire, une réponse tardive : l'écran peut déjà se fermer, et show() le ferait tomber
        if (com.project_t48.t8.fonction.SafeDialog.show(dialog)) alert = dialog;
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
