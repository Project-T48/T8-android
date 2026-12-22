package com.project_t48.t8.media;

import android.util.Log;

import androidx.annotation.NonNull;

/**
 * What the retries of media readings say in the device's log (logcat, tag {@value #TAG}): enough to know, after a
 * test period, how many readings had to be requested again and why they were given up on. Neither path nor
 * identifier: only the kind of media and the reason.
 */
public final class MediaLog {

    public static final String TAG = "T8Media";

    private MediaLog() {
    }

    /** A reading failed and will be requested again. */
    public static void retry(@NonNull String what, @NonNull MediaFailure failure, int retriesDone, long delayMillis) {
        Log.i(TAG, what + " : " + failure + ", reprise " + retriesDone + " dans " + delayMillis + " ms");
    }

    /** A reading is given up on: no more attempts, or a definitive failure. */
    public static void giveUp(@NonNull String what, @NonNull MediaFailure failure) {
        Log.w(TAG, what + " : abandonné (" + failure + ")");
    }
}
