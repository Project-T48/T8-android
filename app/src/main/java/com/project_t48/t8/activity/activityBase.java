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
 * What all T8 activities do the same way: apply the theme chosen by the user, declare edge-to-edge for those that
 * handle it, and hold the dialog they display.
 *
 * <h2>The theme</h2>
 * There is a single theme ({@code Theme.T8}, the manifest's); the user's « Design » setting picks its light or dark
 * version through AppCompat's night mode ({@link NightMode#apply}). It is applied in {@link #attachBaseContext}:
 * AppCompat computes the activity's configuration there, before the window is built. The line {@code
 * setTheme(getThemes())} was copied into four screens (RS-35); one of them applied it after {@code super.onCreate}.
 *
 * <h2>The system bars</h2>
 * Since Android 15 the system draws every application under its bars (RS-34). A screen that keeps clear of them
 * itself says so with {@link #drawsBehindSystemBars}; the declaration is made here because it has its place in the
 * life cycle: after the theme, before the window is built. Every other screen has the root of its layout kept away
 * from the bars here ({@link #onContentChanged}).
 *
 * <h2>The dialog</h2>
 * A dialog retains its activity. The activity therefore keeps only one, replaces the old one with the next and closes
 * it when destroyed; a dialog that outlived its screen would leak it. Dialogs are shown through {@link #showDialog},
 * from outside as from inside (see {@code fonctionModificationInterface.DisplayDialog}).
 *
 * <h2>The server</h2>
 * A screen is opened for one server: the main server, or a favourite instance (HiF DISCUSSION.md, owner, 2026-11-17:
 * a single path for all servers). It reads it from {@link ChatServers#EXTRA_SERVER}; its calls, its dialogs and its
 * images go to that server ({@link #server()}, {@link ServerScreen}).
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
        // read again from disk by each activity: a changed setting applies from the next screen on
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
     * Shows a dialog of this screen, in place of the one that was displayed.
     */
    public void showDialog(@NonNull AlertDialog dialog) {
        dismissDialog();
        // an expiring session, a late answer: the screen may already be closing, and show() would crash it
        if (com.project_t48.t8.fonction.SafeDialog.show(dialog)) alert = dialog;
    }

    /** True while the window shown by {@link #showDialog} is still on the screen. */
    protected final boolean dialogShown() {
        return alert != null && alert.isShowing();
    }

    /**
     * Closes the displayed dialog, if there is one. A screen going into pause does so, to keep the window from
     * staying on top of another application.
     */
    protected final void dismissDialog() {
        if (alert == null) return;
        try {
            alert.dismiss();
        } catch (IllegalArgumentException ignored) {
            // window already detached: there is nothing left to close
        }
        alert = null;
    }

    @Override
    protected void onDestroy() {
        // closed even when the activity is finishing: that is when the window leaks
        dismissDialog();
        super.onDestroy();
    }
}
