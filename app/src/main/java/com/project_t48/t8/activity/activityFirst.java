package com.project_t48.t8.activity;

import android.app.ActivityOptions;
import android.content.Intent;
import android.util.Log;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.util.AndroidRuntimeException;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;

import com.project_t48.t8.BuildConfig;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.design.Backdrop;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.fonction.StartupFlow;
import com.project_t48.t8.fonction.fonctionFirstActivityCallNetwork;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.fonction.Motion;
import com.project_t48.t8.fragment.fragmentScreenFirstConnection;
import com.project_t48.t8.model.modelActualVersionModule;
import com.project_t48.t8.session.ChatSession;
import com.project_t48.t8.shell.SystemBars;
import com.project_t48.t8.webSocket.webSocketHiF;

import java.util.concurrent.ConcurrentHashMap;

/**
 * The type Activity first.
 */
/*
####################################################################################################
VERY IMPORTANT: in case of a problem similar to:
Unmarshalling unknown type code -50 at offset 608
or
String cannot be converted to JSONObject
remove the encoding of the database before anything else, then check again
####################################################################################################
*/
public class activityFirst extends activityBase {

    /** Where the start stands: the sequence and what follows it move it, this screen draws it. */
    private static final StartupFlow FLOW = fonctionFirstActivityCallNetwork.FLOW;
    /**
     * The chat session of the process: startup reads the current user's profile from it.
     */
    private final ChatSession session = T8Context.session();
    /**
     * The Info chargement.
     */
    private TextView info_chargement;
    /** True when the user left this screen with Back: only then does it close the task. */
    private boolean leftByBack;
    /** The state the window on the screen was shown for: drawn again, the same state shows no second window. */
    @Nullable
    private StartupFlow.State windowFor;
    /**
     * True from onStart to onStop. Not the lifecycle's state: it says STARTED only after onStart returns, and the first
     * drawing, asked from onStart, was ignored — the sequence never started (bug of beta190, owner 2026-12-06: « ton
     * nouveau système de splash screen a totalement bloqué le système »).
     */
    private boolean shown;
    /** Told by the flow while this screen is started. */
    private final java.util.function.Consumer<StartupFlow.State> drawer = this::draw;

    /**
     * On create.
     *
     * @param savedInstanceState the saved instance state
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        com.project_t48.t8.client.UndergroundMove.started();
        overridePendingTransition(R.anim.do_not_move, R.anim.do_not_move);
        setContentView(R.layout.activity_splash_screen);
        ConstraintLayout layout = findViewById(R.id.layoutSplashScreen);
        // first launch: the introduction takes over and starts this screen again when it ends. Startup does not go on
        // in the background, otherwise the application would open on top of the introduction.
        if (lancemen()) return;
        // the page of the web behind the start, its bubbles drifting (owner, 2026-11-30: « des interfaces proches et
        // le plus possible unifiées »); the logo, the triangle and the loading line open over it in a circle
        Backdrop.install(this,this.getWindow().getDecorView(), true);
        SystemBars.padContent(layout, layout);
        final Look look = Look.of(this);
        info_chargement.setBackground(look.micro(false));
        findViewById(R.id.app_version).setBackground(look.micro(true));
        new fonctionModificationInterface(this, this).playCircleAnimation(layout, new ColorDrawable(Color.TRANSPARENT),
                null, true, true, () -> {
                });
        // no permission is required here: camera, gallery and microphone are asked for when the feature opens, the
        // overlay when a group opens. A text chat starts without granting anything. The sequence itself starts when
        // the state is drawn (Idle), in onStart.
        // Back leaves T8 from here, as before; every other way out of this screen opens the next one
        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                Log.i(StartupFlow.TAG, "retour pendant le démarrage : T8 se ferme");
                leftByBack = true;
                leave();
                finishAndRemoveTask();
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        // shown: drawn now, and at each move of the start
        shown = true;
        if (!isFinishing()) FLOW.watch(drawer);
    }

    @Override
    protected void onStop() {
        // stopped (home, another application, the report of a problem): the start goes on, drawn when back
        shown = false;
        FLOW.unwatch(drawer);
        if (!isFinishing()) {
            Log.i(StartupFlow.TAG, "écran de démarrage en arrière-plan : " + FLOW.state().getClass().getSimpleName());
        }
        super.onStop();
    }

    /**
     * A window shown here may close without leaving (« Changer de serveur maître » replaced by its confirmation, which
     * « Non » or Back closes): the state is drawn again, and a start that failed shows its error again.
     */
    @Override
    public void showDialog(@NonNull androidx.appcompat.app.AlertDialog dialog) {
        super.showDialog(dialog);
        // a window that replaces another is shown before this runs: the drawing finds it
        dialog.setOnDismissListener(d -> T8Context.getHandler().post(() -> draw(FLOW.state())));
    }

    /**
     * Leaves for good: a start that is over is forgotten first, so the next first screen (« Réessayer », the master
     * server chosen again) runs a new one instead of drawing this end again. Called before the next screen is created.
     */
    @Override
    public void finish() {
        leave();
        super.finish();
    }

    /**
     * This screen stops drawing, then the start is forgotten. Bug of 2026-12-07 (« après la connexion, retour à l'écran
     * de connexion »): the reset told this screen, not finishing yet, the {@link StartupFlow.Idle} it moved to, and the
     * drawing started a second sequence. Nobody drew its end (« vers LOGIN »), which stayed in the flow: the first
     * screen opened by the next login went there at once, and every login came back to the login screen.
     */
    private void leave() {
        shown = false;
        FLOW.unwatch(drawer);
        FLOW.reset();
    }

    /**
     * Draws where the start stands (bug of 2026-12-06, owner: « les étapes sont linéaires, sortir du flux provoque une
     * sortie du circuit »): called when shown, at each move of the start, and when a window closes, it may be called
     * any number of times and always leads back into the start.
     */
    private void draw(@NonNull StartupFlow.State state) {
        if (isFinishing() || isDestroyed() || !shown) return;
        if (state instanceof StartupFlow.Idle) {
            new fonctionFirstActivityCallNetwork(session).callNetwork();
        } else if (state instanceof StartupFlow.Running running) {
            if (running.line() != null) info_chargement.setText(running.line());
        } else if (state instanceof StartupFlow.Failed failed) {
            window(state, () -> new fonctionT8Dialog(this).PopupErrorInternet(this,
                    new ConcurrentHashMap<>(failed.errors()), true));
        } else if (state instanceof StartupFlow.Notice notice) {
            window(state, () -> new fonctionT8Dialog(this).popupInfo(notice.title(), notice.message(), true));
        } else if (state instanceof StartupFlow.Go go) {
            go(go);
        }
    }

    /** Shows the window of {@code state}, unless it is on the screen already. */
    private void window(@NonNull StartupFlow.State state,
                        @NonNull java.util.function.Supplier<androidx.appcompat.app.AlertDialog> window) {
        if (dialogShown() && state.equals(windowFor)) return;
        Log.i(StartupFlow.TAG, "écran de démarrage : fenêtre de " + state.getClass().getSimpleName()
                + (windowFor != null ? " (de nouveau)" : ""));
        windowFor = state;
        showDialog(window.get());
    }

    /** The next screen. */
    private void go(@NonNull StartupFlow.Go go) {
        Log.i(StartupFlow.TAG, "écran de démarrage : vers " + go.destination());
        switch (go.destination()) {
            case MAIN -> {
                try {
                    final ActivityOptions options = ActivityOptions.makeCustomAnimation(getApplicationContext(),
                            R.anim.slide_down, R.anim.slide_up);
                    startActivity(new Intent(this, activitySecond.class), options.toBundle());
                } catch (AndroidRuntimeException | IllegalArgumentException e) {
                    Log.w(StartupFlow.TAG, "ouverture de l'application refusée : " + e);
                }
                finish();
            }
            case LOGIN -> {
                final Intent login = new Intent(this, activityCreateConnectionCompte.class);
                if (go.why() != null) login.putExtra(go.why(), true);
                startActivity(login);
                finish();
            }
            case RESTART -> cleanAndReboot();
        }
    }

    /** The start lays its page under the bars and keeps its views clear of them. */
    @Override
    protected boolean drawsBehindSystemBars() {
        return true;
    }

    /**
     * Launch.
     *
     * @return true if the introduction of the first launch has taken over: this screen then closes
     */
    private boolean lancemen() {
        // the version installed now: kept only at the first launch before, it stayed the code of the first
        // installation after an update, and an updated T8 still thought itself older than the minimum of HiF
        int versionActual = (fonctionUserPreferences.getActualVersionModule().getVersionT8());
        if (versionActual != BuildConfig.VERSION_CODE) {
            modelActualVersionModule actualVersion = fonctionUserPreferences.getActualVersionModule();
            actualVersion.setVersionT8(BuildConfig.VERSION_CODE);
            fonctionUserPreferences.setActualVersionModule(actualVersion);
        }

        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        info_chargement = findViewById(R.id.info_chargement);
        ((TextView) findViewById(R.id.app_version)).setText(BuildConfig.VERSION_NAME);
        View logos = findViewById(R.id.turned);

        // make sure the device has a unique long id

        if (!fonctionUserPreferences.getFirstRead()) {
            // a new installation: no default server any more, it chooses its master server after the introduction
            fonctionUserPreferences.markMasterServerPending();
            startActivity(new Intent(this, fragmentScreenFirstConnection.class));
            finish();
            return true;
        }
        // no call before a server is chosen (owner, 2026-11-22): a new installation, or nobody signed in on an
        // installation that never chose one (kept from an older T8, or signed out) would call the default server
        if (fonctionUserPreferences.mustAskMasterServer()) {
            startActivity(new Intent(this, activityMasterServer.class));
            finish();
            return true;
        }
        logos.setAnimation(Motion.load(this, R.anim.fromtop));
        getWindow().setFlags(67108864, 67108864);
        return false;
    }

    /**
     * On destroy.
     */
    @Override
    public void onDestroy() {
        // only Back closes the task (bug of 2026-12-06); a screen the system removed keeps the start where it stands
        FLOW.unwatch(drawer);
        super.onDestroy();
        if (leftByBack) Log.i(StartupFlow.TAG, "écran de démarrage fermé par le retour");
    }

    /**
     * Erases the account and starts from scratch. Reserved for the case where the server says it no longer knows the
     * user: no other fault justifies signing someone out.
     */
    private void cleanAndReboot() {
        fonctionUserPreferences.removeAllPreferences(this);
        fonctionUserPreferences.setIdUserCurrent(null);
        webSocketHiF.disconnect();
        this.finishAffinity();
        this.finishAndRemoveTask();
        this.finish();
        Intent intent = new Intent(this, activityFirst.class);
        this.startActivity(intent);
    }
}
