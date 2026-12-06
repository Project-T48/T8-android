package com.project_t48.t8.camera;

import android.content.pm.ServiceInfo;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * The camera in the bubble needs the bubble's service to hold the foreground type « camera » (and « microphone » for
 * the sound of a video).
 *
 * <p>Since Android 11 the camera is a « while in use » permission: Android only gives it to an application that is on
 * screen (an activity in front) or to a foreground service started with the type « camera ». The bubble is an overlay
 * window of {@code serviceGroup}, whose type was only « remoteMessaging »: with T8 behind another application, Android
 * refused the camera (CameraState ERROR_CAMERA_DISABLED), even once the camera had something to carry it. The service
 * now takes the type while the camera of the bubble runs, and gives it back after; the visible overlay makes T8
 * eligible for it.
 *
 * <p>The service registers a {@link Holder} while it lives; the camera asks through {@link #take(boolean)} and
 * {@link #release()}. {@link #types(int, boolean, boolean)} is pure: the tests run on the JVM.
 */
public final class CameraForeground {

    /** What the bubble's service does to hold or give back the camera. */
    public interface Holder {
        /**
         * Restarts the foreground with the types of {@link #types(int, boolean, boolean)}, the camera included.
         *
         * @return false when Android refused (the reason is in Logcat)
         */
        boolean hold(boolean microphone);

        /** Restarts the foreground with its own type only. */
        void letGo();
    }

    @Nullable
    private static volatile Holder holder;

    private CameraForeground() {
    }

    /** The bubble's service is there. */
    public static void register(@NonNull Holder service) {
        holder = service;
    }

    /** The bubble's service is gone; another one registered since keeps its place. */
    public static void unregister(@NonNull Holder service) {
        if (holder == service) holder = null;
    }

    /**
     * Has the bubble's service hold the camera.
     *
     * @param microphone the permission RECORD_AUDIO is granted: the type « microphone » goes with it
     * @return true when the service holds it now
     */
    static boolean take(boolean microphone) {
        final Holder current = holder;
        if (current == null) {
            Log.w(CameraFault.TAG, "aucun service de la bulle pour tenir la caméra au premier plan");
            return false;
        }
        return current.hold(microphone);
    }

    /** The camera of the bubble is closed or hidden: the service keeps its own type only. */
    static void release() {
        final Holder current = holder;
        if (current != null) current.letGo();
    }

    /**
     * The foreground types the bubble's service starts with.
     *
     * <p>Before Android 11 the camera and the microphone were not types yet: the manifest's types are used, as they
     * always were. From Android 11 the types are said each time, the manifest declaring « camera » and « microphone »
     * too: without a type, Android 14 and later would start the service with all of them, and refuse it while the
     * camera is not granted. « remoteMessaging » exists from Android 14.
     *
     * @param sdk        {@code Build.VERSION.SDK_INT}
     * @param camera     the camera of the bubble runs
     * @param microphone a video may record its sound (RECORD_AUDIO granted)
     */
    public static int types(int sdk, boolean camera, boolean microphone) {
        if (sdk < 30) return ServiceInfo.FOREGROUND_SERVICE_TYPE_MANIFEST;
        int types = sdk >= 34 ? ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING
                : ServiceInfo.FOREGROUND_SERVICE_TYPE_NONE;
        if (camera) {
            types |= ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA;
            if (microphone) types |= ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE;
        }
        return types;
    }

    /** « remoteMessaging|camera|microphone »: the types, in words, for Logcat. */
    @NonNull
    public static String describe(int types) {
        if (types == ServiceInfo.FOREGROUND_SERVICE_TYPE_MANIFEST) return "types du manifeste";
        if (types == ServiceInfo.FOREGROUND_SERVICE_TYPE_NONE) return "aucun type";
        final StringBuilder words = new StringBuilder();
        if ((types & ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING) != 0) words.append("remoteMessaging");
        if ((types & ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA) != 0) words.append(words.length() > 0 ? "|" : "").append("camera");
        if ((types & ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE) != 0) words.append(words.length() > 0 ? "|" : "").append("microphone");
        return words.toString();
    }
}
