package com.project_t48.t8.fonction;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.model.modelCircleRights;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.records.result;

/**
 * Relit les droits de cercle et les points du compte connecté sur HiF, seule source de ces valeurs (POINTS-V2.md §6), et
 * les garde dans les préférences où {@link fonctionCompilCircleRule} et l'en-tête du tiroir les lisent.
 *
 * <p>Relus au démarrage, après un achat, quand le flux annonce un changement de cercle et à chaque flux neuf. Les points
 * suivent les droits : un cercle qui change sans les points affichait le nouveau cercle avec l'ancien solde (défaut D1
 * des tests du 2026-11-23). Un appel bloquant : jamais sur le fil de l'écran. Un échec garde les valeurs déjà connues.
 */
public final class CircleRightsSync {

    private static final String TAG = "CircleRightsSync";

    private CircleRightsSync() {
    }

    /**
     * The rights, then the points: both come from the same computation of HiF.
     *
     * @return vrai si HiF a rendu les droits et qu'ils sont gardés
     */
    public static boolean refresh(@NonNull clientT7 client, @Nullable String idUser) {
        final boolean rights = refreshRights(client, idUser);
        refreshPoints(client, idUser);
        return rights;
    }

    /**
     * The rights alone, for a caller that has just read the points itself (the load that follows the connection).
     *
     * @return vrai si HiF a rendu les droits et qu'ils sont gardés
     */
    public static boolean refreshRights(@NonNull clientT7 client, @Nullable String idUser) {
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

    /**
     * The points alone, as HiF last computed them. HiF announces a change of circle, never a change of points (a vote,
     * a reward): the main screen also reads them at each turn of its timer.
     *
     * @return vrai si HiF a rendu les points et qu'ils sont gardés
     */
    public static boolean refreshPoints(@NonNull clientT7 client, @Nullable String idUser) {
        if (idUser == null || idUser.isEmpty()) return false;
        final result<Double> points = client.users().points(idUser);
        if (!points.successful() || points.value() == null) {
            Log.w(TAG, "points non relus : " + points.reason());
            return false;
        }
        fonctionUserPreferences.setPoints(points.value().floatValue());
        return true;
    }
}
