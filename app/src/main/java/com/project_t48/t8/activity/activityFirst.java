package com.project_t48.t8.activity;

import static com.project_t48.t8.model.modelCommonWs.getUserService;

import android.app.ActivityOptions;
import android.content.Intent;
import android.os.Bundle;
import android.util.AndroidRuntimeException;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.AnimationUtils;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;

import com.project_t48.t8.BuildConfig;
import com.project_t48.t8.R;
import com.project_t48.t8.client.sessionExpiry;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionCompilCircleRule;
import com.project_t48.t8.fonction.fonctionFirstActivityCallNetwork;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.fragment.fragmentScreenFirstConnection;
import com.project_t48.t8.model.modelActualVersionModule;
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
public class activityFirst extends AppCompatActivity implements fonctionFirstActivityCallNetwork.update {

    /**
     * Le dialogue affiché. Ce champ était statique : un dialogue retient son activité, et la classe
     * retenait donc la dernière activité détruite.
     */
    @Nullable
    private AlertDialog alert;
    /**
     * La clé qui dit que les cercles viennent d'être rechargés : si l'application n'en a toujours
     * aucun, l'erreur est dite au lieu de recommencer sans fin.
     */
    private static final String EXTRA_CIRCLES_RELOADED = "EXTRA_CIRCLES_RELOADED";
    /**
     * The Info chargement.
     */
    private TextView info_chargement;


    /**
     * On create.
     *
     * @param savedInstanceState the saved instance state
     */
    protected void onCreate(Bundle savedInstanceState) {
        // le thème se pose avant la création de l'écran : après, il n'est plus appliqué
        setTheme(fonctionUserPreferences.getThemes());
        super.onCreate(savedInstanceState);
        overridePendingTransition(R.anim.do_not_move, R.anim.do_not_move);
        setContentView(R.layout.activity_splash_screen);
        ConstraintLayout layout = findViewById(R.id.layoutSplashScreen);
        // premier lancement : l'introduction prend la suite et relance cet écran à sa fin. Le démarrage
        // ne continue pas en arrière-plan, sinon l'application s'ouvrirait par-dessus l'introduction.
        if (lancemen()) return;
        new fonctionModificationInterface(this, this).playCircleAnimation(layout, layout.getBackground(), null, true,
                true, () -> {
                });
        // aucune permission n'est exigée ici : la caméra, la galerie et le micro se demandent à
        // l'ouverture de la fonction, la superposition à l'ouverture d'un groupe. Un chat texte démarre
        // sans rien accorder.
        new fonctionFirstActivityCallNetwork(this, this, alert).callNetwork();
    }

    /**
     * Lancement.
     *
     * @return vrai si l'introduction du premier lancement a pris la suite : cet écran se ferme alors
     */
    private boolean lancemen() {
        int versionActual = (fonctionUserPreferences.getActualVersionModule().getVersionT8());
        if (versionActual == 0) {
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
            startActivity(new Intent(this, fragmentScreenFirstConnection.class));
            finish();
            return true;
        }
        logos.setAnimation(AnimationUtils.loadAnimation(this, R.anim.fromtop));
        getWindow().setFlags(67108864, 67108864);
        return false;
    }

    /**
     * Montre un dialogue de cet écran, à la place de celui qui était affiché. Il est fermé avec
     * l'activité.
     */
    public void showDialog(@NonNull AlertDialog dialog) {
        if (alert != null && alert.isShowing()) alert.dismiss();
        alert = dialog;
        dialog.show();
    }

    /**
     * On destroy.
     */
    @Override
    public void onDestroy() {
        super.onDestroy();
        // refermé même quand l'activité se termine : c'est alors que la fenêtre fuit
        if (alert != null) {
            try {
                alert.dismiss();
            } catch (IllegalArgumentException ignored) {
                // fenêtre déjà détachée
            }
            alert = null;
        }
        this.finishAffinity();
        this.finishAndRemoveTask();
        this.finish();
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
            final boolean known = getUserService(idUser) != null;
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

        final ArrayList<modelCircle> circles = fonctionUserPreferences.getCircleAll();
        if (circles == null || circles.isEmpty() || new fonctionCompilCircleRule(idUser, null).getActualCircle() == null) {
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
            if (alert != null && alert.isShowing()) alert.dismiss();
            alert = new fonctionT8Dialog(this).popupInfo(getString(R.string.error_title),
                    getString(R.string.error_circles_missing), true);
            alert.show();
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
                    if (alert != null && alert.isShowing()) {
                        alert.dismiss();
                    }
                    alert = new fonctionT8Dialog(activityFirst.this).popupInfo(title, message, true);
                    alert.show();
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
                if (alert != null && alert.isShowing()) {
                    alert.dismiss();
                }
                alert = new fonctionT8Dialog(activityFirst.this).PopupErrorInternet(activityFirst.this, map, true);
                alert.show();
            });
        }
    }
}
