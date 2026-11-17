package com.project_t48.t8.activity;

import android.content.Context;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.project_t48.t8.chat.ChatServer;
import com.project_t48.t8.chat.ChatServers;
import com.project_t48.t8.chat.ServerContext;
import com.project_t48.t8.chat.ServerScreen;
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
 *
 * <h2>Le serveur</h2>
 * Un écran est ouvert pour un serveur : le serveur principal, ou une instance favorite (HiF DISCUSSION.md, titulaire,
 * 2026-11-17 : un parcours unique pour tous les serveurs). Il le lit dans {@link ChatServers#EXTRA_SERVER} ; ses appels,
 * ses dialogues et ses images vont à ce serveur ({@link #server()}, {@link ServerScreen}).
 */
public abstract class activityBase extends AppCompatActivity implements ServerScreen {

    @Nullable
    private AlertDialog alert;
    @Nullable
    private ChatServer server;
    @Nullable
    private ServerContext serverContext;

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

    /** The server this screen was opened for (the main server when its intent names none). */
    @NonNull
    public final ChatServer server() {
        if (server == null) {
            server = ChatServers.of(getIntent() == null ? null : getIntent().getStringExtra(ChatServers.EXTRA_SERVER));
        }
        return server;
    }

    @Nullable
    @Override
    public final ServerContext serverContext() {
        final ChatServer here = server();
        if (here.address().isEmpty()) return null;
        if (serverContext == null) {
            serverContext = com.project_t48.t8.instances.InstanceSessions.context(this, here.address());
        }
        return serverContext;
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
