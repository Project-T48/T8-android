package com.project_t48.t8.webSocket;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.chat.MessageExpiry;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.CircleRightsSync;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.interfaces.interfaceNotifyCircleUserChange;
import com.project_t48.t8.session.UserDirectory;
import com.projectt48.T6.model.modelAlert;
import com.projectt48.T6.model.modelCircleChange;
import com.projectt48.T6.model.modelKeyPrivateUser;
import com.projectt48.T6.model.modelUserWs;
import com.projectt48.T7.api.alerts;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Ce que l'application fait des alertes du canal des alertes. Une alerte n'est lue que signée avec la clé de son type
 * (parmi les clés privées reçues à la connexion), et une seule fois par identifiant.
 *
 * <ul>
 *   <li>{@code circleChange} (faible) : le cercle tenu et la durée d'affichage des comptes cités remplacent ceux des
 *       profils connus, et les durées d'affichage retenues sont oubliées ;</li>
 *   <li>{@code rightsChange} (forte) : le compte relit ses droits sur HiF, puis l'écran du profil se réécrit ;</li>
 *   <li>{@code eventReminder} (weak): an event the account answered starts soon, shown as a notification
 *       (HiF APRES-TESTS.md §1) ;</li>
 *   <li>{@code eventPlace} (weak): the account waited for a place in an event and now has it, likewise.</li>
 *   <li>{@code position} (weak): a member of a group shares their position, moves or stops; the map of the
 *   group follows (HiF beta-33).</li>
 * </ul>
 */
public final class AlertHandler {

    private static final String TAG = "AlertHandler";
    private static final int SEEN_MAX = 256;

    /** Les identifiants déjà traités, les plus anciens oubliés d'abord. */
    private static final Set<String> SEEN = Collections.newSetFromMap(Collections.synchronizedMap(
            new LinkedHashMap<String, Boolean>() {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest) {
                    return size() > SEEN_MAX;
                }
            }));

    private AlertHandler() {
    }

    /** Traite une alerte reçue par le flux. */
    static void handle(@Nullable modelAlert alert, @NonNull Context context, @Nullable interfaceNotifyCircleUserChange screen) {
        final modelKeyPrivateUser keys = fonctionUserPreferences.getPrivateKeyUser();
        if (!alerts.verified(alert, keys)) {
            Log.w(TAG, "alerte ignorée : signature absente ou fausse");
            return;
        }
        if (!firstTime(alert.id())) return;
        switch (alert.type()) {
            case circleChange -> {
                if (apply(alerts.circleChange(alert, keys), T8Context.session().users()) > 0) MessageExpiry.rulesChanged();
            }
            case rightsChange -> {
                final String idCurrent = fonctionUserPreferences.getIdUserCurrent();
                final Context app = context.getApplicationContext();
                t8Call.run(() -> {
                    // les droits sont ceux de HiF : relus avant que l'écran ne les réaffiche
                    CircleRightsSync.refresh(t8Client.get(app), idCurrent);
                    if (screen != null) screen.notifyCircleChange();
                });
            }
            case eventReminder -> com.project_t48.t8.event.EventNotifications.show(context, alerts.eventReminder(alert, keys));
            case eventPlace -> com.project_t48.t8.event.EventNotifications.showPlace(context, alerts.eventPlace(alert, keys));
            // a member of a group shares, moves or stops (HiF beta-33): the open map of the group follows
            case position -> com.project_t48.t8.position.SharedPositionsCache.apply(alerts.position(alert, keys));
        }
    }

    /** Vrai la première fois qu'on voit cet identifiant (une alerte sans identifiant passe toujours). */
    static boolean firstTime(@Nullable String id) {
        return id == null || id.isEmpty() || SEEN.add(id);
    }

    /**
     * Reporte le cercle tenu et la durée d'affichage calculés par HiF sur les profils déjà connus ; un compte que
     * l'application ne connaît pas encore les recevra avec son profil.
     *
     * @return le nombre de profils mis à jour
     */
    static int apply(@Nullable modelCircleChange change, @NonNull UserDirectory users) {
        if (change == null || change.changes() == null) return 0;
        int updated = 0;
        for (modelCircleChange.Entry entry : change.changes()) {
            final modelUserWs user = entry != null ? users.peek(entry.idUser()) : null;
            if (user == null) continue;
            user.setIdCircle(entry.idCircle());
            user.setTimeDisplay(entry.timeDisplay());
            updated++;
        }
        return updated;
    }
}
