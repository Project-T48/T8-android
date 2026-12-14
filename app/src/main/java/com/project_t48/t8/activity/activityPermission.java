package com.project_t48.t8.activity;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.bubble.BubbleLaunch;
import com.project_t48.t8.camera.CameraFault;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.WindowDialogs;
import com.project_t48.t8.fonction.fonctionSnackBarService;

/**
 * Demande une permission au moment où la fonction qui en a besoin s'ouvre, et non au démarrage.
 *
 * <p>Un chat texte n'a besoin ni de la caméra, ni de la galerie, ni du micro : l'application ne les
 * exige plus avant de s'ouvrir. La caméra et la galerie s'ouvrent aussi depuis la bulle, qui est une
 * fenêtre de service sans activité pour recevoir la réponse du système ; cette activité transparente
 * porte donc la demande, puis se referme et rend la main à l'appelant.
 *
 * <p>Elle vit dans sa propre tâche (voir le manifeste) : fermée, elle laisse au premier plan
 * l'application que la bulle surplombait, et non l'écran principal de T8.
 */
public class activityPermission extends Activity {

    /**
     * Ce que l'appelant veut ouvrir.
     */
    public enum Kind {
        /**
         * La caméra. Le micro est demandé avec elle, pour les vidéos, mais n'est pas exigé : sans lui
         * la caméra s'ouvre quand même.
         */
        CAMERA,
        /**
         * La galerie : les photos et les vidéos.
         */
        MEDIA,
        /**
         * The precise position of the phone, for a location sent in a group (HiF CARTE.md §4.1), asked each time.
         */
        LOCATION,
        /** The microphone alone, for a voice note or the sound of a slideshow (HiF FORMATS.md). */
        MICROPHONE
    }

    private static final String EXTRA_KIND = "EXTRA_KIND";
    private static final int REQUEST_FEATURE = 48;
    private static final int REQUEST_NOTIFICATIONS = 49;

    /**
     * Le fichier de réglages propre à ces demandes, et la clé qui retient que les notifications ont
     * déjà été proposées.
     */
    private static final String PREFS = "t8_permissions";
    private static final String KEY_NOTIFICATIONS_ASKED = "notificationsAsked";

    /**
     * Ce qui doit se faire une fois la permission accordée. Une seule demande à la fois : l'écran
     * système les empile de toute façon. Ne retient que ce que l'appelant a passé, et se vide dès la
     * réponse.
     */
    @Nullable
    private static Runnable pending;
    /**
     * True when the pending request came from the bubble, which folded for this screen: once granted, it opens again,
     * or what was asked (the camera) opened out of sight inside the folded bubble.
     */
    private static boolean pendingFromBubble;

    /** The tag of a request in Logcat: the camera's journal for the camera (HiF BUGS-2026-12-01.md §2). */
    @NonNull
    private static String tag(@NonNull Kind kind) {
        return kind == Kind.CAMERA ? CameraFault.TAG : "T8Permission";
    }

    /**
     * Les permissions sans lesquelles la fonction ne peut pas s'ouvrir.
     */
    @NonNull
    private static String[] required(@NonNull Kind kind) {
        if (kind == Kind.CAMERA) return new String[]{Manifest.permission.CAMERA};
        if (kind == Kind.LOCATION) return new String[]{Manifest.permission.ACCESS_FINE_LOCATION};
        if (kind == Kind.MICROPHONE) return new String[]{Manifest.permission.RECORD_AUDIO};
        // les trois READ_MEDIA_* n'existent qu'à partir d'Android 13 ; avant, c'est READ_EXTERNAL_STORAGE
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ? new String[]{Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO}
                : new String[]{Manifest.permission.READ_EXTERNAL_STORAGE};
    }

    /**
     * Ce qui est demandé à l'utilisateur : le nécessaire, et le micro avec la caméra.
     */
    @NonNull
    private static String[] requested(@NonNull Kind kind) {
        if (kind == Kind.CAMERA) {
            return new String[]{Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO};
        }
        return required(kind);
    }

    /**
     * Le message qui dit pourquoi la fonction ne s'ouvre pas, et où revenir sur le refus.
     */
    private static int refusal(@NonNull Kind kind) {
        if (kind == Kind.LOCATION) return R.string.event_location_denied;
        if (kind == Kind.MICROPHONE) return R.string.permission_microphone_denied;
        return kind == Kind.CAMERA ? R.string.permission_camera_denied : R.string.permission_media_denied;
    }

    /**
     * La fonction a-t-elle de quoi s'ouvrir ?
     */
    public static boolean has(@NonNull Context context, @NonNull Kind kind) {
        for (String permission : required(kind)) {
            if (ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    /**
     * Exécute {@code granted} si la permission est accordée, après l'avoir demandée sinon. Un refus
     * ne ferme rien : un message dit ce qui manque, et la fonction reste fermée.
     */
    public static void ensure(@NonNull Context context, @NonNull Kind kind, @NonNull Runnable granted) {
        if (has(context, kind)) {
            Log.i(tag(kind), "autorisation " + kind + " : déjà accordée");
            granted.run();
            return;
        }
        pending = granted;
        pendingFromBubble = !WindowDialogs.insideActivity(context);
        Log.i(tag(kind), "autorisation " + kind + " : demandée" + (pendingFromBubble ? " depuis la bulle" : ""));
        // asked from the bubble (camera, photos, position of the chat), the screen would open underneath it (G9)
        com.project_t48.t8.bubble.BubbleLaunch.open(context, new Intent(context, activityPermission.class)
                .putExtra(EXTRA_KIND, kind.name())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), "autorisation " + kind.name());
    }

    /**
     * Fait passer le clic d'un bouton par la demande de permission.
     *
     * <p>{@code fonctionModificationInterface.camera} pose elle-même l'écouteur d'ouverture sur la vue
     * qu'on lui donne, et on ne peut pas l'envelopper. On lui donne donc la vue relais rendue ici, et
     * le bouton ne relaie le clic qu'une fois la permission accordée.
     *
     * @param trigger le bouton que l'utilisateur touche
     * @return la vue à passer à {@code camera(...)} à la place du bouton
     */
    @NonNull
    public static View gate(@NonNull View trigger, @NonNull Kind kind) {
        final View relay = new View(trigger.getContext());
        trigger.setOnClickListener(v -> ensure(trigger.getContext(), kind, relay::callOnClick));
        return relay;
    }

    /**
     * Explique à quoi sert la superposition d'écran, puis mène aux réglages qui l'accordent. La bulle
     * de discussion est une fenêtre par-dessus les autres applications : sans cette autorisation,
     * elle ne peut pas s'afficher, et rien d'autre dans T8 n'en a besoin.
     */
    public static void explainOverlay(@NonNull Activity activity) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        final WaveWindow window = WaveWindow.create(activity).title(R.string.permission_overlay_title)
                .message(R.string.permission_overlay_message);
        window.action(R.string.permission_overlay_allow, WaveWindow.Kind.MAIN, dialog -> {
            dialog.dismiss();
            activity.startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + activity.getPackageName())));
        });
        window.action(R.string.permission_overlay_later, WaveWindow.Kind.NEUTRAL, null);
        window.show("superposition : explication");
    }

    /**
     * Propose les notifications une seule fois, sans rien bloquer : un refus ne change rien à
     * l'usage de l'application.
     */
    public static void askNotificationsOnce(@NonNull Activity activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return;
        if (ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) return;

        final SharedPreferences prefs = activity.getSharedPreferences(PREFS, MODE_PRIVATE);
        if (prefs.getBoolean(KEY_NOTIFICATIONS_ASKED, false)) return;
        prefs.edit().putBoolean(KEY_NOTIFICATIONS_ASKED, true).apply();
        ActivityCompat.requestPermissions(activity,
                new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_NOTIFICATIONS);
    }

    @Nullable
    private Kind kind() {
        final String name = getIntent().getStringExtra(EXTRA_KIND);
        if (name == null) return null;
        try {
            return Kind.valueOf(name);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final Kind kind = kind();
        // le processus a été recréé : l'appelant n'existe plus, il n'y a rien à rendre
        if (kind == null || pending == null) {
            if (kind != null) Log.w(tag(kind), "autorisation " + kind + " : demande perdue (processus recréé), rien à rouvrir");
            finish();
            return;
        }
        // recréée par une rotation, la demande est déjà posée : le système rendra sa réponse à cette
        // instance-ci
        if (savedInstanceState == null) {
            requestPermissions(requested(kind), REQUEST_FEATURE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQUEST_FEATURE) return;

        final Kind kind = kind();
        final Runnable granted = pending;
        final boolean fromBubble = pendingFromBubble;
        pending = null;
        pendingFromBubble = false;
        finish();
        if (kind == null) return;

        if (has(this, kind)) {
            Log.i(tag(kind), "autorisation " + kind + " : accordée");
            if (fromBubble) BubbleLaunch.unfold("autorisation " + kind);
            if (granted != null) granted.run();
        } else {
            Log.w(tag(kind), "autorisation " + kind + " : " + refusalCause(permissions, grantResults));
            fonctionSnackBarService.make(getApplicationContext(), refusal(kind), Snackbar.LENGTH_LONG).show();
        }
    }

    /**
     * Why a request ended without the permission, for Logcat: interrupted (no answer), refused, or refused for good
     * (Android will not ask again: only the settings of the application can grant it now).
     */
    @NonNull
    private String refusalCause(@NonNull String[] permissions, @NonNull int[] grantResults) {
        if (permissions.length == 0 || grantResults.length == 0) return "demande interrompue, sans réponse";
        final StringBuilder refused = new StringBuilder();
        boolean forGood = false;
        for (int i = 0; i < permissions.length && i < grantResults.length; i++) {
            if (grantResults[i] == PackageManager.PERMISSION_GRANTED) continue;
            if (refused.length() > 0) refused.append(", ");
            refused.append(permissions[i]);
            if (!shouldShowRequestPermissionRationale(permissions[i])) forGood = true;
        }
        return "refusée (" + refused + ")" + (forGood
                ? ", définitivement : Android ne la redemandera plus, seuls les réglages de l'application l'accordent"
                : "");
    }
}
