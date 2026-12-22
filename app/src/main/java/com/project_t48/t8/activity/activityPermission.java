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
 * Asks for a permission when the feature that needs it opens, and not at startup.
 *
 * <p>A text chat needs neither the camera, nor the gallery, nor the microphone: the application no longer requires
 * them before opening. The camera and the gallery also open from the bubble, which is a service window with no
 * activity to receive the system's answer; this transparent activity therefore carries the request, then closes and
 * hands back to the caller.
 *
 * <p>It lives in its own task (see the manifest): once closed, it leaves in front the application the bubble was
 * floating over, and not T8's main screen.
 */
public class activityPermission extends Activity {

    /**
     * What the caller wants to open.
     */
    public enum Kind {
        /**
         * The camera. The microphone is asked for along with it, for videos, but is not required: the camera opens
         * without it all the same.
         */
        CAMERA,
        /**
         * The gallery: photos and videos.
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
     * The settings file specific to these requests, and the key that remembers that notifications have already been
     * offered.
     */
    private static final String PREFS = "t8_permissions";
    private static final String KEY_NOTIFICATIONS_ASKED = "notificationsAsked";

    /**
     * What must be done once the permission is granted. One request at a time: the system screen stacks them anyway.
     * Retains only what the caller passed, and is emptied as soon as the answer arrives.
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
     * The permissions without which the feature cannot open.
     */
    @NonNull
    private static String[] required(@NonNull Kind kind) {
        if (kind == Kind.CAMERA) return new String[]{Manifest.permission.CAMERA};
        if (kind == Kind.LOCATION) return new String[]{Manifest.permission.ACCESS_FINE_LOCATION};
        if (kind == Kind.MICROPHONE) return new String[]{Manifest.permission.RECORD_AUDIO};
        // the three READ_MEDIA_* only exist from Android 13; before that it is READ_EXTERNAL_STORAGE
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ? new String[]{Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO}
                : new String[]{Manifest.permission.READ_EXTERNAL_STORAGE};
    }

    /**
     * What the user is asked for: what is necessary, and the microphone with the camera.
     */
    @NonNull
    private static String[] requested(@NonNull Kind kind) {
        if (kind == Kind.CAMERA) {
            return new String[]{Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO};
        }
        return required(kind);
    }

    /**
     * The message that says why the feature does not open, and where to change the refusal.
     */
    private static int refusal(@NonNull Kind kind) {
        if (kind == Kind.LOCATION) return R.string.event_location_denied;
        if (kind == Kind.MICROPHONE) return R.string.permission_microphone_denied;
        return kind == Kind.CAMERA ? R.string.permission_camera_denied : R.string.permission_media_denied;
    }

    /**
     * Does the feature have what it needs to open?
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
     * Runs {@code granted} if the permission is granted, after asking for it otherwise. A refusal closes nothing: a
     * message says what is missing, and the feature stays closed.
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
     * Routes a button's click through the permission request.
     *
     * <p>{@code fonctionModificationInterface.camera} sets the opening listener itself on the view it is given, and
     * it cannot be wrapped. It is therefore given the relay view returned here, and the button only relays the click
     * once the permission is granted.
     *
     * @param trigger the button the user touches
     * @return the view to pass to {@code camera(...)} in place of the button
     */
    @NonNull
    public static View gate(@NonNull View trigger, @NonNull Kind kind) {
        final View relay = new View(trigger.getContext());
        trigger.setOnClickListener(v -> ensure(trigger.getContext(), kind, relay::callOnClick));
        return relay;
    }

    /**
     * Explains what the screen overlay is for, then leads to the settings that grant it. The discussion bubble is a
     * window on top of other applications: without this authorisation it cannot be displayed, and nothing else in T8
     * needs it.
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
     * Offers notifications only once, without blocking anything: a refusal changes nothing in the use of the
     * application.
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
        // the process was recreated: the caller no longer exists, there is nothing to return
        if (kind == null || pending == null) {
            if (kind != null) Log.w(tag(kind), "autorisation " + kind + " : demande perdue (processus recréé), rien à rouvrir");
            finish();
            return;
        }
        // recreated by a rotation, the request is already made: the system will give its answer to this instance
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
