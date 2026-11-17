package com.project_t48.t8.fonction;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.model.modelCircleRights;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.records.result;

/**
 * Relit les droits de cercle du compte connecté sur HiF, seule source de ces valeurs (POINTS-V2.md §6), et les garde
 * dans les préférences où {@link fonctionCompilCircleRule} les lit.
 *
 * <p>Relus au démarrage, après un achat et quand le flux annonce un changement de cercle. Un appel bloquant : jamais sur
 * le fil de l'écran. Un échec garde les droits déjà connus.
 */
public final class CircleRightsSync {

    private static final String TAG = "CircleRightsSync";

    private CircleRightsSync() {
    }

    /**
     * @return vrai si HiF a rendu les droits et qu'ils sont gardés
     */
    public static boolean refresh(@NonNull clientT7 client, @Nullable String idUser) {
        if (idUser == null || idUser.isEmpty()) return false;
        final result<modelCircleRights> rights = client.server().rights(idUser);
        if (!rights.successful() || rights.value() == null) {
            Log.w(TAG, "droits de cercle non relus : " + rights.reason());
            return false;
        }
        fonctionUserPreferences.setCircleRights(rights.value());
        // the real-time connections follow the circle: fewer leaves the last favourites on HTTP
        com.project_t48.t8.instances.InstanceStreams.sync(null);
        return true;
    }
}
