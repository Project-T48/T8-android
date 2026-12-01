package com.project_t48.t8.camera;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.project_t48.t8.R;

import java.util.Locale;

/**
 * Why the camera is missing or stopped (« le bug de caméra indisponible », HiF BUGS-2026-12-01.md §2): every error of
 * the chain, from the permission to the system, with its line in Logcat (tag {@link #TAG}) and what the user reads.
 * Until beta171 every one of them showed the same « Caméra indisponible ».
 *
 * <p>The chain, in order: the permission ({@code activityPermission}, kind CAMERA), the device (a camera at all, one on
 * each side, its administrator), CameraX's provider, what carries the camera (a screen's lifecycle, or the bubble's
 * own since beta171), the binding, then the states CameraX reports while the camera runs (taken by another
 * application, disabled by the system, fatal error). Pure: the tests run on the JVM.
 */
public enum CameraFault {

    /** The permission CAMERA is not granted: refused, or revoked since (a « this time only » that expired). */
    PERMISSION(R.string.permission_camera_denied, true, "autorisation CAMERA absente"),
    /** The device has no camera at all: no FEATURE_CAMERA_ANY, or CameraX finds none on either side. */
    NO_CAMERA(R.string.camera_fault_no_camera, true, "aucune caméra utilisable sur l'appareil"),
    /** CameraX could not start (its provider failed); the cause follows in the log line. */
    PROVIDER(R.string.camera_fault_start, true, "CameraX n'a pas démarré"),
    /** The device's administrator disabled the camera (DevicePolicyManager). */
    POLICY(R.string.camera_fault_policy, true, "caméra désactivée par l'administrateur de l'appareil"),
    /**
     * Nothing carries the camera: no lifecycle of a screen, none of its own. The cause of the bug in the bubble until
     * beta171 (the bubble is a window of a service); it should not happen any more.
     */
    NO_LIFECYCLE(R.string.camera_fault_start, true, "aucun cycle de vie pour porter la caméra"),
    /** The screen that carried the camera was destroyed before the camera opened: there is no one to tell. */
    SCREEN_GONE(0, true, "écran détruit avant l'ouverture de la caméra"),
    /** CameraX refused to bind the camera (use cases not supported together, camera gone meanwhile). */
    BIND(R.string.camera_fault_start, true, "liaison de la caméra refusée par CameraX"),
    /** Another application holds the camera: CameraX opens it again by itself once it is free. */
    IN_USE(R.string.camera_fault_in_use, false, "caméra prise par une autre application"),
    /** Too many cameras are open on the device: CameraX opens it again by itself once one closes. */
    MAX_IN_USE(R.string.camera_fault_max_in_use, false, "trop de caméras ouvertes sur l'appareil"),
    /** A passing error CameraX recovers from by itself: logged, not said. */
    RECOVERABLE(0, false, "erreur passagère de la caméra, reprise par CameraX"),
    /** The camera refused the configuration of its streams. */
    STREAM_CONFIG(R.string.camera_fault_start, true, "configuration des flux refusée par la caméra"),
    /** Android refused the camera to T8 (a privacy setting, or T8 not on screen without a camera service). */
    DISABLED(R.string.camera_fault_disabled, true, "Android a refusé la caméra à T8"),
    /**
     * The same refusal in the bubble, after Android refused the type « camera » to the bubble's foreground service:
     * T8 is not on screen, and Android 11 and later only give the camera to what is on screen or holds that type.
     */
    BACKGROUND(R.string.camera_fault_background, true,
            "Android a refusé la caméra à la bulle (service au premier plan sans le type camera)"),
    /** The camera service of the device failed: only a restart of the device helps. */
    FATAL(R.string.camera_fault_fatal, true, "erreur fatale du service caméra de l'appareil"),
    /** « Ne pas déranger » blocks the camera (some devices of Android 9). */
    DO_NOT_DISTURB(R.string.camera_fault_dnd, true, "mode « Ne pas déranger » de l'appareil"),
    /** An external camera was unplugged while it was used. */
    REMOVED(R.string.camera_fault_removed, true, "caméra débranchée"),
    /** A critical error CameraX did not name (a code newer than this version of T8). */
    UNKNOWN(R.string.camera_fault_start, true, "erreur de caméra inconnue");

    /** The tag of the whole chain in Logcat: permission, opening, binding, states, foreground service. */
    public static final String TAG = "T8Camera";

    // the codes of androidx.camera.core.CameraState (CameraX 1.6), kept here so that the rule reads without Android
    static final int STATE_MAX_CAMERAS_IN_USE = 1;
    static final int STATE_CAMERA_IN_USE = 2;
    static final int STATE_OTHER_RECOVERABLE = 3;
    static final int STATE_STREAM_CONFIG = 4;
    static final int STATE_CAMERA_DISABLED = 5;
    static final int STATE_CAMERA_FATAL = 6;
    static final int STATE_DO_NOT_DISTURB = 7;
    static final int STATE_CAMERA_REMOVED = 8;

    @StringRes
    private final int message;
    private final boolean closes;
    @NonNull
    private final String cause;

    CameraFault(@StringRes int message, boolean closes, @NonNull String cause) {
        this.message = message;
        this.closes = closes;
        this.cause = cause;
    }

    /** What the user reads; 0 when there is nothing to tell (the screen is gone, CameraX recovers alone). */
    @StringRes
    public int message() {
        return message;
    }

    /** True when the camera cannot go on: the panel closes. False: the camera comes back by itself. */
    public boolean closes() {
        return closes;
    }

    /** The cause, in words, for Logcat. */
    @NonNull
    public String cause() {
        return cause;
    }

    /** « IN_USE (caméra prise par une autre application) : detail », the line of Logcat. */
    @NonNull
    public String describe(@Nullable String detail) {
        final String head = name() + " (" + cause + ")";
        return detail == null || detail.isEmpty() ? head : head + " : " + detail;
    }

    /**
     * The fault behind an error of CameraState.
     *
     * @param code     {@code CameraState.StateError.getCode()}
     * @param critical true when CameraX called it critical: an unknown code then closes the camera
     */
    @NonNull
    public static CameraFault ofState(int code, boolean critical) {
        return switch (code) {
            case STATE_MAX_CAMERAS_IN_USE -> MAX_IN_USE;
            case STATE_CAMERA_IN_USE -> IN_USE;
            case STATE_OTHER_RECOVERABLE -> RECOVERABLE;
            case STATE_STREAM_CONFIG -> STREAM_CONFIG;
            case STATE_CAMERA_DISABLED -> DISABLED;
            case STATE_CAMERA_FATAL -> FATAL;
            case STATE_DO_NOT_DISTURB -> DO_NOT_DISTURB;
            case STATE_CAMERA_REMOVED -> REMOVED;
            default -> critical ? UNKNOWN : RECOVERABLE;
        };
    }

    /**
     * Names a refusal of the system more precisely: the administrator's, or Android refusing the camera to the bubble
     * whose service could not take the type « camera ».
     *
     * @param policyDisabled  DevicePolicyManager disables the camera
     * @param inBubble        the camera is carried by its own lifecycle (no screen of T8 around it)
     * @param foregroundHeld  the bubble's service holds the type « camera »
     */
    @NonNull
    public static CameraFault refine(@NonNull CameraFault fault, boolean policyDisabled, boolean inBubble,
                                     boolean foregroundHeld) {
        if (fault != DISABLED && fault != PROVIDER) return fault;
        if (policyDisabled) return POLICY;
        if (fault == DISABLED && inBubble && !foregroundHeld) return BACKGROUND;
        return fault;
    }

    /**
     * The fault behind a failure of CameraX's provider ({@code ProcessCameraProvider.getInstance}): its causes are
     * read, the first one that says something wins.
     */
    @NonNull
    public static CameraFault ofProvider(@Nullable Throwable failure) {
        Throwable current = failure;
        for (int depth = 0; current != null && depth < 8; depth++) {
            // CameraValidator$CameraIdListIncorrectException: the device announces a camera CameraX cannot find
            final String type = current.getClass().getName().toLowerCase(Locale.ROOT);
            if (type.contains("cameraidlistincorrect")) return NO_CAMERA;
            if (current instanceof androidx.camera.core.CameraUnavailableException unavailable) {
                return ofUnavailable(unavailable.getReason());
            }
            if (current.getCause() == current) break;
            current = current.getCause();
        }
        return PROVIDER;
    }

    /** The fault behind a {@code CameraUnavailableException}'s reason. */
    @NonNull
    static CameraFault ofUnavailable(int reason) {
        if (reason == androidx.camera.core.CameraUnavailableException.CAMERA_DISABLED) return DISABLED;
        if (reason == androidx.camera.core.CameraUnavailableException.CAMERA_IN_USE) return IN_USE;
        if (reason == androidx.camera.core.CameraUnavailableException.CAMERA_MAX_IN_USE) return MAX_IN_USE;
        if (reason == androidx.camera.core.CameraUnavailableException.CAMERA_UNAVAILABLE_DO_NOT_DISTURB) {
            return DO_NOT_DISTURB;
        }
        if (reason == androidx.camera.core.CameraUnavailableException.CAMERA_ERROR) return FATAL;
        return PROVIDER;
    }

    /** The name of an error of {@code ImageCapture}, for Logcat. */
    @NonNull
    public static String pictureError(int code) {
        return switch (code) {
            case 1 -> "ERROR_FILE_IO (photo non écrite)";
            case 2 -> "ERROR_CAPTURE_FAILED (la caméra n'a pas rendu d'image)";
            case 3 -> "ERROR_CAMERA_CLOSED (caméra fermée pendant la prise)";
            case 4 -> "ERROR_INVALID_CAMERA (caméra disparue)";
            default -> "ERROR_UNKNOWN (" + code + ")";
        };
    }
}
