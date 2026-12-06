package com.project_t48.t8.activity;

import com.project_t48.t8.client.AppAccount;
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
import com.project_t48.t8.client.sessionExpiry;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.design.Backdrop;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.StartupRelay;
import com.project_t48.t8.fonction.fonctionFirstActivityCallNetwork;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.fonction.Motion;
import com.project_t48.t8.fragment.fragmentScreenFirstConnection;
import com.project_t48.t8.model.modelActualVersionModule;
import com.project_t48.t8.session.ChatSession;
import com.project_t48.t8.shell.SystemBars;
import com.projectt48.T6.model.modelCircle;
import com.project_t48.t8.webSocket.webSocketHiF;

import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The type Activity first.
 */
/*
####################################################################################################
TRES IMPORTANT : en cas de probleme similaire a :
Unmarshalling unknown type code -50 at offset 608
ou
String cannot be converted to JSONObject
retirer l'encodage de la base de donné avant toutes chose puis reverifier
####################################################################################################
 */
public class activityFirst extends activityBase implements fonctionFirstActivityCallNetwork.update {

    /**
     * La clé qui dit que les cercles viennent d'être rechargés : si l'application n'en a toujours
     * aucun, l'erreur est dite au lieu de recommencer sans fin.
     */
    private static final String EXTRA_CIRCLES_RELOADED = "EXTRA_CIRCLES_RELOADED";
    /**
     * La session de chat du processus : le démarrage y lit le profil de l'utilisateur courant.
     */
    private final ChatSession session = T8Context.session();
    /**
     * The Info chargement.
     */
    private TextView info_chargement;


    /**
     * On create.
     *
     * @param savedInstanceState the saved instance state
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        overridePendingTransition(R.anim.do_not_move, R.anim.do_not_move);
        setContentView(R.layout.activity_splash_screen);
        ConstraintLayout layout = findViewById(R.id.layoutSplashScreen);
        // premier lancement : l'introduction prend la suite et relance cet écran à sa fin. Le démarrage
        // ne continue pas en arrière-plan, sinon l'application s'ouvrirait par-dessus l'introduction.
        if (lancemen()) return;
        // the page of the web behind the start, its bubbles drifting (owner, 2026-11-30: « des interfaces proches et
        // le plus possible unifiées »); the logo, the triangle and the loading line open over it in a circle
        Backdrop.install(this, true);
        SystemBars.padContent(layout, layout);
        final Look look = Look.of(this);
        info_chargement.setBackground(look.micro(false));
        findViewById(R.id.app_version).setBackground(look.micro(true));
        new fonctionModificationInterface(this, this).playCircleAnimation(layout, new ColorDrawable(Color.TRANSPARENT),
                null, true, true, () -> {
                });
        // aucune permission n'est exigée ici : la caméra, la galerie et le micro se demandent à
        // l'ouverture de la fonction, la superposition à l'ouverture d'un groupe. Un chat texte démarre
        // sans rien accorder.
        // the sequence lives with the process (bug of 2026-12-06): a screen created again, or back from the background,
        // watches the one that runs instead of starting a second one
        new fonctionFirstActivityCallNetwork(session).callNetwork();
        // Back leaves T8 from here, as before; every other way out of this screen opens the next one
        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                Log.i(StartupRelay.TAG, "retour pendant le démarrage : T8 se ferme");
                leftByBack = true;
                finishAndRemoveTask();
            }
        });
    }

    /** True when the user left this screen with Back: only then does it close the task. */
    private boolean leftByBack;

    @Override
    protected void onStart() {
        super.onStart();
        // shown: the last loading line now, and the end of the sequence when it waits for a screen
        fonctionFirstActivityCallNetwork.RELAY.attach(this);
    }

    @Override
    protected void onStop() {
        // stopped (home, another application, the next screen): the sequence goes on and keeps its end for later
        fonctionFirstActivityCallNetwork.RELAY.detach(this);
        if (!isFinishing()) {
            Log.i(StartupRelay.TAG, "écran de démarrage en arrière-plan"
                    + (fonctionFirstActivityCallNetwork.RELAY.running() ? " : la séquence continue, sa fin attendra" : ""));
        }
        super.onStop();
    }

    @Override
    public void openConnection(@Nullable String why) {
        if (isFinishing() || isDestroyed()) return;
        final Intent login = new Intent(this, activityCreateConnectionCompte.class);
        if (why != null) login.putExtra(why, true);
        startActivity(login);
        finish();
    }

    /** The start lays its page under the bars and keeps its views clear of them. */
    @Override
    protected boolean drawsBehindSystemBars() {
        return true;
    }

    /**
     * Lancement.
     *
     * @return vrai si l'introduction du premier lancement a pris la suite : cet écran se ferme alors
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

        // on s'assure que la machine dispose d'un id unique long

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
        // the task closed here at every destruction but a rotation: « Réessayer », « Changer de serveur maître », the
        // reload of the circles open the next screen and finish this one, and that closed the task under them; a
        // screen the system removed in the background closed T8 too. Only Back closes it now (bug of 2026-12-06).
        fonctionFirstActivityCallNetwork.RELAY.detach(this);
        super.onDestroy();
        if (leftByBack) Log.i(StartupRelay.TAG, "écran de démarrage fermé par le retour");
    }

    private void completeSplash() {
        // une instance détruite (rotation) ne lance rien : la nouvelle a sa propre séquence
        if (isFinishing() || isDestroyed()) return;

        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        if (idUser.isEmpty()) {
            // personne n'est connecté : la connexion, sans rien effacer
            startActivity(new Intent(this, activityCreateConnectionCompte.class));
            finish();
            return;
        }

        // le profil peut devoir être demandé au serveur : ce n'est pas au fil d'affichage de l'attendre
        t8Call.run(() -> {
            final boolean known = session.users().await(idUser) != null;
            fonctionCallHandlerSecure.runOnUiThread(() -> startApp(idUser, known));
        });
    }

    /**
     * La suite du démarrage, une fois su si le profil de l'utilisateur courant est connu.
     */
    private void startApp(@NonNull String idUser, boolean userKnown) {
        if (isFinishing() || isDestroyed()) return;

        // le profil n'est pas en mémoire : le flux n'a pas encore rendu les profils, par exemple
        // quand le réseau est lent. Ce n'est pas une raison d'effacer le compte : on demande au
        // serveur s'il le connaît, et lui seul peut dire qu'il ne le connaît plus.
        if (!userKnown) {
            checkAccount(idUser);
            return;
        }

        final ArrayList<modelCircle> circles = new ArrayList<>(AppAccount.state().circles());
        // le cercle tenu vient de HiF (fonctionCompilCircleRule) : seul le catalogue manquant demande une relecture
        if (circles.isEmpty()) {
            reloadCircles();
            return;
        }
        openMain();
    }

    /**
     * Demande au serveur si le compte existe encore. Seule sa réponse « inconnu » est définitive et
     * efface les préférences ; une session perdue ramène à la connexion, et une panne de réseau ou de
     * serveur ouvre l'application avec ce qu'elle a en local.
     */
    private void checkAccount(@NonNull String idUser) {
        t8Call.run(() -> t8Client.get(getApplicationContext()).users().exists(idUser), new t8Call.onResult<Boolean>() {
            @Override
            public void onSuccess(Boolean exists) {
                if (isFinishing() || isDestroyed()) return;
                if (Boolean.FALSE.equals(exists)) cleanAndReboot();
                else openMain();
            }

            @Override
            public void onFailure(@Nullable String reason) {
                if (isFinishing() || isDestroyed()) return;
                if (sessionExpiry.isSessionLost(reason)) {
                    startActivity(new Intent(activityFirst.this, activityCreateConnectionCompte.class)
                            .putExtra(sessionExpiry.EXTRA_SESSION_EXPIRED, true));
                    finish();
                } else {
                    openMain();
                }
            }
        });
    }

    /**
     * Les cercles manquent : ils se rechargent une fois depuis le serveur, sans toucher au compte. Si
     * l'application n'en a toujours aucun après ce passage, l'erreur est dite.
     */
    private void reloadCircles() {
        if (getIntent().getBooleanExtra(EXTRA_CIRCLES_RELOADED, false)) {
            showDialog(new fonctionT8Dialog(this).popupInfo(getString(R.string.error_title),
                    getString(R.string.error_circles_missing), true));
            return;
        }
        // le numéro de version des cercles retombe à zéro : la séquence de démarrage les redemande
        final modelActualVersionModule actual = fonctionUserPreferences.getActualVersionModule();
        actual.setVersionCircle(0);
        fonctionUserPreferences.setActualVersionModule(actual);
        startActivity(new Intent(this, activityFirst.class).putExtra(EXTRA_CIRCLES_RELOADED, true));
        finish();
    }

    /**
     * Ouvre l'application.
     */
    private void openMain() {
        try {
            final ActivityOptions options = ActivityOptions.makeCustomAnimation(getApplicationContext(), R.anim.slide_down, R.anim.slide_up);
            startActivity(new Intent(this, activitySecond.class), options.toBundle());
        } catch (AndroidRuntimeException | IllegalArgumentException e) {
            e.printStackTrace();
        }
        finish();
    }

    /**
     * Efface le compte et repart de zéro. Réservé au cas où le serveur dit ne plus connaître
     * l'utilisateur : aucun autre défaut ne justifie de déconnecter quelqu'un.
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

    @Override
    public void updateActivity(@Nullable String title, String message) {
        if (!activityFirst.this.isFinishing()) {
            fonctionCallHandlerSecure.runOnUiThread(() -> {
                if (title == null) {
                    info_chargement.setText(message);
                } else {
                    showDialog(new fonctionT8Dialog(activityFirst.this).popupInfo(title, message, true));
                }
            });
        }
    }

    @Override
    public void ending() {
        completeSplash();
    }

    @Override
    public void displayMapError(ConcurrentHashMap<String, String> map) {
        if (!activityFirst.this.isFinishing()) {
            fonctionCallHandlerSecure.runOnUiThread(() -> {
                showDialog(new fonctionT8Dialog(activityFirst.this).PopupErrorInternet(activityFirst.this, map, true));
            });
        }
    }
}
