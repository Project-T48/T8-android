package com.project_t48.t8.webSocket;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.T8Context;
import com.projectt48.T7.chat.MessageExpiry;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.interfaces.interfaceNotifyCircleUserChange;
import com.projectt48.T6.model.modelAlert;
import com.projectt48.T6.model.modelCircleChange;
import com.projectt48.T6.model.modelKeyPrivateUser;
import com.projectt48.T6.model.modelUserWs;
import com.projectt48.T7.api.alerts;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import com.projectt48.T7.chat.UserDirectory;

/**
 * Ce que l'application fait des alertes du canal des alertes. Une alerte n'est lue que signée avec la clé de son type
 * (parmi les clés privées reçues à la connexion), et une seule fois par identifiant.
 *
 * <ul>
 *   <li>{@code circleChange} (faible) : le cercle tenu et la durée d'affichage des comptes cités remplacent ceux des
 *       profils connus, et les durées d'affichage retenues sont oubliées ;</li>
 *   <li>{@code rightsChange} (forte) : le compte relit ses droits sur HiF, puis l'écran du profil se réécrit ;</li>
 *   <li>{@code eventReminder} (weak): an event the account is an accepted registrant of starts within the hour, shown
 *       as a notification (HiF CARTE.md §4) ;</li>
 *   <li>{@code eventRequest} (weak): a member asks to register to an event of the account, likewise ;</li>
 *   <li>{@code eventDecision} (weak): the organiser accepted or refused the account's registration, likewise ;</li>
 *   <li>{@code maintenance} (strong): the administration of HiF announces a maintenance, moves it or calls it off,
 *       shown as one notification the next replaces (HiF APRES-TESTS.md §13).</li>
 * </ul>
 *
 * <p>The events and maintenance alerts are also filed in the Alerts section ({@code alerts.AppAlertInbox}), one page
 * per kind (owner, 2026-11-16).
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
                    com.project_t48.t8.client.AppAccount.state().refresh(t8Client.get(app), idCurrent);
                    if (screen != null) screen.notifyCircleChange();
                });
            }
            case eventReminder -> com.project_t48.t8.event.EventNotifications.show(context, alerts.eventReminder(alert, keys));
            case eventRequest -> com.project_t48.t8.event.EventNotifications.showRequest(context, alerts.eventRequest(alert, keys));
            case eventDecision -> com.project_t48.t8.event.EventNotifications.showDecision(context, alerts.eventDecision(alert, keys));
            case maintenance -> com.project_t48.t8.client.MaintenanceNotice.show(context, alerts.maintenance(alert, keys));
            // a request to talk, or its acceptance (HiF CONVERSATIONS.md): shown in Groupes > Demandes, not in Alerts
            case conversationRequest -> com.project_t48.t8.conversation.ConversationNotices.handle(context,
                    alerts.conversationRequest(alert, keys));
            // the people (HiF SUIVIS-ESPACES.md): requests to follow and invitations go to Groupes > Demandes, the new
            // groups of the accounts followed are also filed in Alerts
            case followRequest -> com.project_t48.t8.people.PeopleNotices.follow(context, alerts.followRequest(alert, keys));
            case groupInvitation -> com.project_t48.t8.people.PeopleNotices.invitation(context,
                    alerts.groupInvitation(alert, keys));
            case followedGroup -> com.project_t48.t8.people.PeopleNotices.followedGroup(context,
                    alerts.followedGroup(alert, keys));
            case groupDeleted -> {
                // nothing more: a connected member was already told by the short message of the bubble
                // (notificationDeleteGroupWs); the alert is filed in the Alerts section below
            }
        }
        com.project_t48.t8.alerts.AppAlertInbox.file(alert);
    }

    /**
     * Vrai la première fois qu'on voit cet identifiant (une alerte sans identifiant passe toujours). An alert of a
     * favourite instance is seen by (address, id).
     */
    public static boolean firstTime(@Nullable String id) {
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
