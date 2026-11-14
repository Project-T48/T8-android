package com.project_t48.t8.position;

import android.Manifest;
import android.app.Activity;
import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.event.PreciseLocation;
import com.project_t48.t8.fonction.CallFailureText;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.enums.enumPositionSharing;
import com.projectt48.T6.model.modelSharedPosition;
import com.projectt48.T7.api.positions;

import java.util.ArrayList;
import java.util.List;

/**
 * Shares this phone's precise position with all the members of a group (HiF APRES-TESTS.md §1, owner 2026-11-14):
 * once, or followed for 15 minutes, 1 hour or 8 hours, or stops. The precise position is the user's choice, each time.
 */
public final class PositionShareDialog {

    private PositionShareDialog() {
    }

    public static void show(@NonNull Activity activity, @NonNull String idGroup, @NonNull String groupName) {
        final List<String> labels = new ArrayList<>();
        final List<enumPositionSharing> modes = new ArrayList<>();
        add(labels, modes, activity.getString(R.string.position_once), enumPositionSharing.once);
        add(labels, modes, activity.getString(R.string.position_follow_15), enumPositionSharing.minutes15);
        add(labels, modes, activity.getString(R.string.position_follow_60), enumPositionSharing.hour1);
        add(labels, modes, activity.getString(R.string.position_follow_480), enumPositionSharing.hours8);
        final boolean following = PositionShareService.follows(idGroup);
        if (following) add(labels, modes, activity.getString(R.string.position_stop), null);
        new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.position_share)
                .setItems(labels.toArray(new String[0]), (dialog, which) -> {
                    final enumPositionSharing mode = modes.get(which);
                    if (mode == null) {
                        PositionShareService.stop(activity);
                        return;
                    }
                    if (!PreciseLocation.granted(activity)) {
                        // asked here; the user chooses again once allowed
                        ActivityCompat.requestPermissions(activity, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 0);
                        snack(activity, activity.getString(R.string.group_place_allow_then_retry));
                        return;
                    }
                    if (mode.followed()) {
                        PositionShareService.start(activity, idGroup, groupName, mode);
                        snack(activity, activity.getString(R.string.position_following));
                    } else {
                        once(activity, idGroup);
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static void add(@NonNull List<String> labels, @NonNull List<enumPositionSharing> modes, @NonNull String label,
                            @Nullable enumPositionSharing mode) {
        labels.add(label);
        modes.add(mode);
    }

    private static void once(@NonNull Activity activity, @NonNull String idGroup) {
        snack(activity, activity.getString(R.string.event_place_waiting));
        PreciseLocation.current(activity, location -> {
            if (location == null) {
                snack(activity, activity.getString(R.string.event_place_failed));
                return;
            }
            final String idUser = fonctionUserPreferences.getIdUserCurrent();
            final double latitude = location.getLatitude();
            final double longitude = location.getLongitude();
            final float accuracy = location.hasAccuracy() ? location.getAccuracy() : 0f;
            final Context app = activity.getApplicationContext();
            t8Call.run(() -> t8Client.get(app).positions().share(idUser, idGroup, latitude, longitude, accuracy,
                    enumPositionSharing.once), new t8Call.onResult<>() {
                @Override
                public void onSuccess(modelSharedPosition kept) {
                    SharedPositionsCache.apply(kept);
                    snack(activity, activity.getString(R.string.position_shared));
                }

                @Override
                public void onFailure(@Nullable String reason) {
                    snack(activity, refusal(activity, reason));
                }
            });
        });
    }

    /** What a refusal of HiF says to the user. */
    @NonNull
    static String refusal(@NonNull Context context, @Nullable String reason) {
        if (positions.REASON_DISABLED.equals(reason)) return context.getString(R.string.map_disabled);
        if (positions.REASON_FORBIDDEN.equals(reason)) return context.getString(R.string.position_refused_forbidden);
        return CallFailureText.of(context.getResources(), reason, null);
    }

    private static void snack(@NonNull Context context, @NonNull String message) {
        fonctionSnackBarService.make(context, message, Snackbar.LENGTH_LONG).show();
    }
}
