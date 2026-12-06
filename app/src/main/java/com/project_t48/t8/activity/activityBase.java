package com.project_t48.t8.activity;

import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.project_t48.t8.chat.ChatServer;
import com.project_t48.t8.chat.ChatServers;
import com.project_t48.t8.chat.ServerContext;
import com.project_t48.t8.chat.ServerScreen;
import com.project_t48.t8.design.LookChange;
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
 * Every other screen has the root of its layout kept away from the bars here ({@link #onContentChanged}).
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
    /** The generation of the look this screen was drawn at ({@link LookChange}). */
    private int lookDrawn;
    @Nullable
    private ServerContext serverContext;
    /** The root already kept away from the bars: padding it twice would count its first space as its own. */
    @Nullable
    private View paddedRoot;

    @Override
    protected void attachBaseContext(@NonNull Context newBase) {
        // relu du disque à chaque activité : un réglage changé s'applique dès l'écran qui suit
        NightMode.apply();
        super.attachBaseContext(newBase);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        // every screen goes edge to edge with transparent bars and icons that follow its theme: since Android 15 the
        // system imposes it anyway, and a screen that did not ask kept the icons of the theme over its own colours
        SystemBars.enable(this);
        lookDrawn = LookChange.generation();
        super.onCreate(savedInstanceState);
    }

    /**
     * Back in front after the theme or the ambiance changed behind it (owner, 2026-12-06: no more restart): the screen
     * is drawn again in the look of now, with its state, as for a rotation.
     */
    @Override
    protected void onResume() {
        super.onResume();
        if (LookChange.stale(lookDrawn) && !isFinishing()) {
            lookDrawn = LookChange.generation();
            android.util.Log.i(LookChange.TAG, getClass().getSimpleName() + " revient devant : redessiné au nouveau thème");
            recreate();
        }
    }

    /**
     * The layout is laid ({@code setContentView}): a screen that does not keep itself away from the bars has its root
     * kept away from them, the notch and the keyboard here (bug of 2026-12-06: « en mode plein écran les contenus
     * header ne possèdent pas de margin visible » — since Android 15 the window goes under the status bar, and thirteen
     * screens laid their title under it).
     */
    @Override
    public void onContentChanged() {
        super.onContentChanged();
        if (drawsBehindSystemBars()) return;
        final View frame = findViewById(android.R.id.content);
        if (!(frame instanceof ViewGroup group) || group.getChildCount() == 0) return;
        final View root = group.getChildAt(0);
        // addContentView calls this again with the same first child
        if (root == paddedRoot) return;
        paddedRoot = root;
        SystemBars.padContent(root, root);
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
     * True when this screen keeps its content away from the system bars itself ({@link SystemBars#padContent}: the map
     * under the bars, the main screen and its tabs, the entry screens). False by default: the base keeps the root of
     * the layout away from them ({@link #onContentChanged}).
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

    /** True while the window shown by {@link #showDialog} is still on the screen. */
    protected final boolean dialogShown() {
        return alert != null && alert.isShowing();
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
