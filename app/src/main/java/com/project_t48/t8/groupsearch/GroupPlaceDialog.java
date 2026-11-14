package com.project_t48.t8.groupsearch;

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
import com.projectt48.T6.model.modelMapZone;
import com.projectt48.T7.api.maps;
import com.projectt48.T7.records.result;

import java.util.function.Supplier;

/**
 * The creator places their group on the map, or takes it off (HiF APRES-TESTS.md §1: the place is optional; approached
 * from the city of the IP unless the creator places it precisely).
 */
public final class GroupPlaceDialog {

    private GroupPlaceDialog() {
    }

    /** Offers the three choices: the precise position, the city, no place. */
    public static void show(@NonNull Context context, @NonNull String idGroup) {
        final String[] choices = {context.getString(R.string.group_place_precise), context.getString(R.string.group_place_city),
                context.getString(R.string.group_place_remove)};
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.group_place)
                .setItems(choices, (dialog, which) -> {
                    switch (which) {
                        case 0 -> precise(context, idGroup);
                        case 1 -> city(context, idGroup);
                        default -> send(context, () -> t8Client.get(context).maps()
                                .removeGroupPlace(fonctionUserPreferences.getIdUserCurrent(), idGroup), R.string.group_place_removed);
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static void precise(@NonNull Context context, @NonNull String idGroup) {
        if (!PreciseLocation.granted(context)) {
            // asked here; the creator chooses again once allowed
            if (context instanceof Activity activity) {
                ActivityCompat.requestPermissions(activity, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 0);
            }
            snack(context, context.getString(R.string.group_place_allow_then_retry));
            return;
        }
        snack(context, context.getString(R.string.event_place_waiting));
        PreciseLocation.current(context, location -> {
            if (location == null) {
                snack(context, context.getString(R.string.event_place_failed));
                return;
            }
            final double latitude = location.getLatitude();
            final double longitude = location.getLongitude();
            send(context, () -> t8Client.get(context).maps().placeGroup(fonctionUserPreferences.getIdUserCurrent(),
                    idGroup, latitude, longitude), R.string.group_place_done);
        });
    }

    private static void city(@NonNull Context context, @NonNull String idGroup) {
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        t8Call.run(() -> t8Client.get(context).maps().zone(idUser), new t8Call.onResult<>() {
            @Override
            public void onSuccess(modelMapZone zone) {
                if (!zone.isLocated()) {
                    snack(context, context.getString(R.string.event_place_city_unknown));
                    return;
                }
                send(context, () -> t8Client.get(context).maps().placeGroup(idUser, idGroup, zone.getLatitude(),
                        zone.getLongitude()), R.string.group_place_done);
            }

            @Override
            public void onFailure(@Nullable String reason) {
                snack(context, CallFailureText.of(context.getResources(), reason, null));
            }
        });
    }

    private static void send(@NonNull Context context, @NonNull Supplier<result<Boolean>> call,
                             int done) {
        t8Call.run(call, new t8Call.onResult<>() {
            @Override
            public void onSuccess(Boolean value) {
                snack(context, context.getString(done));
            }

            @Override
            public void onFailure(@Nullable String reason) {
                snack(context, maps.REASON_CREATOR.equals(reason) ? context.getString(R.string.group_place_refused_creator)
                        : com.project_t48.t8.fonction.InstanceContents.REASON_DISABLED.equals(reason)
                        ? context.getString(R.string.map_disabled)
                        : CallFailureText.of(context.getResources(), reason, null));
            }
        });
    }

    private static void snack(@NonNull Context context, @NonNull String message) {
        fonctionSnackBarService.make(context, message, Snackbar.LENGTH_LONG).show();
    }
}
