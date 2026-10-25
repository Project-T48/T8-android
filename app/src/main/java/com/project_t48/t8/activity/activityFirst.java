package com.project_t48.t8.activity;

import static com.project_t48.t8.model.modelCommonWs.getUserService;

import android.Manifest;
import android.app.ActivityOptions;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.AndroidRuntimeException;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.AnimationUtils;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionCompilCircleRule;
import com.project_t48.t8.fonction.fonctionFirstActivityCallNetwork;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUser;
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
    public AlertDialog alert;
    private Intent intent;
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
        super.onCreate(savedInstanceState);
        setTheme(fonctionUserPreferences.getThemes());
        ActivityResultLauncher<Intent> activityResultLauncher =
                this.registerForActivityResult(
                        new ActivityResultContracts.StartActivityForResult(), result -> {
                        });
        overridePendingTransition(R.anim.do_not_move, R.anim.do_not_move);
        setContentView(R.layout.activity_splash_screen);
        ConstraintLayout layout = findViewById(R.id.layoutSplashScreen);
        lancemen();
        new fonctionModificationInterface(this, this).playCircleAnimation(layout, layout.getBackground(), null, true,
                true, () -> {
                });
        new Thread(() -> controlPermission(activityResultLauncher)).start();
        ;
    }

    /**
     * On resume.
     */
    @Override
    protected void onResume() {
        super.onResume();
    }

    /**
     * Lancement.
     */
    private void lancemen() {
        int versionActual = (fonctionUserPreferences.getActualVersionModule().getVersionT8());
        if (versionActual == 0) {
            modelActualVersionModule actualVersion = fonctionUserPreferences.getActualVersionModule();
            actualVersion.setVersionT8(this.getResources().getInteger(R.integer.app_version_code));
            fonctionUserPreferences.setActualVersionModule(actualVersion);
        }

        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        info_chargement = findViewById(R.id.info_chargement);
        View logos = findViewById(R.id.turned);

        // on s'assure que la machine dispose d'un id unique long

        if (!fonctionUserPreferences.getFirstRead()) {
            startActivity(new Intent(this, fragmentScreenFirstConnection.class));
        } else {
            logos.setAnimation(AnimationUtils.loadAnimation(this, R.anim.fromtop));
            getWindow().setFlags(67108864, 67108864);
        }

        //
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

    /**
     * On activity result.
     *
     * @param requestCode the request code
     * @param resultCode  the result code
     * @param data        the data
     */
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 123) {
            if (!Settings.canDrawOverlays(this)) {
                //Permission is not available. Display error text.
                fonctionSnackBarService.make(this, "Draw over other app permission not available. Can't start the application without the permission",
                        Snackbar.LENGTH_LONG).show();
                this.finish();
            }
        }
    }

    /**
     * Control permission.
     *
     * @param activityResultLauncher the activity result launcher
     */
    private void controlPermission(ActivityResultLauncher<Intent> activityResultLauncher) {
        if (permissionsGranted() && Settings.canDrawOverlays(this)) {
            new fonctionFirstActivityCallNetwork(this, this, alert).callNetwork();
            return;
        }

        fonctionCallHandlerSecure.runOnUiThread(() -> {
            if (alert != null && alert.isShowing()) {
                alert.cancel();
            }
            alert = new fonctionT8Dialog(this).displayPermission(this, view -> {
                if (!activityFirst.this.isFinishing()) {
                    alert.cancel();
                }
                new fonctionUser().UserPermissions(this, this, activityResultLauncher);
            });
        });
    }

    /**
     * L'application a-t-elle de quoi lire la caméra, le micro et la galerie ?
     *
     * <p>Les trois permissions {@code READ_MEDIA_*} n'existent qu'à partir d'Android 13. Elles
     * étaient interrogées sans condition : sur Android 8 à 12 le système répond « refusé » pour une
     * permission qu'il ne connaît pas, l'écran de demande revenait donc indéfiniment et le
     * démarrage n'allait jamais plus loin.
     *
     * <p>Le double aiguillage sur {@code SDK_INT >= M} qui entourait ce contrôle est parti avec :
     * {@code minSdk} vaut 26, la branche inférieure était inatteignable.
     */
    private boolean permissionsGranted() {
        final String[] required = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ? new String[]{Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO,
                Manifest.permission.READ_MEDIA_AUDIO, Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO}
                : new String[]{Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO,
                Manifest.permission.READ_EXTERNAL_STORAGE};

        for (String permission : required) {
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        boolean verification = true;
        for (String permission : permissions) {
            if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_DENIED) {
                verification = false;
            }
        }
        if (!verification) {
            this.finish();
            return;
        }

        // l'activité se relançait en repassant son propre Intent à startActivity — celui-ci vient
        // de l'extérieur et n'a pas à être renvoyé tel quel. recreate() fait le même travail sans
        // faire transiter d'intention non vérifiée.
        recreate();
        completeSplash();
    }

    private void completeSplash() {
        intent = new Intent(this, activitySecond.class);
        startApp();
    }

    /**
     * Start app.
     */
    private void startApp() {
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        if (idUser.isEmpty()) {
            cleanAndReboot();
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
        if (!idUser.isEmpty()) {
            if (userKnown) {
                ArrayList<modelCircle> model = fonctionUserPreferences.getCircleAll();
                if (!model.isEmpty()) {
                    modelCircle CircleUser = new fonctionCompilCircleRule(idUser, null).getActualCircle();
                    if (CircleUser != null) {
                        new Thread(() -> {
                            try {
                                ActivityOptions options = ActivityOptions.makeCustomAnimation(getApplicationContext(), R.anim.slide_down, R.anim.slide_up);
                                startActivity(intent, options.toBundle());
                                finish();
                            } catch (AndroidRuntimeException | IllegalArgumentException e) {
                                finish();
                                e.printStackTrace();
                            }
                        }).start();
                    } else {
                        cleanAndReboot();
                    }
                } else {
                    cleanAndReboot();
                }
            } else {
                cleanAndReboot();
            }
        } else {
            cleanAndReboot();
        }

    }

    /**
     * Clean and reboot.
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
