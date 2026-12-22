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
 * What the application does with the alerts of the alerts channel. An alert is only read when signed with the key of
 * its type (among the private keys received at connection), and only once per identifier.
 *
 * <ul>
 *   <li>{@code circleChange} (weak): the circle held and the display time of the accounts cited replace those of
 *       the known profiles, and the remembered display times are forgotten;</li>
 *   <li>{@code rightsChange} (strong): the account reads its rights from HiF again, then the profile screen is
 *       rewritten;</li>
 *   <li>{@code eventReminder} (weak): an event the account is an accepted registrant of starts within the hour, shown
 *       as a notification (HiF CARTE.md §4);</li>
 *   <li>{@code eventRequest} (weak): a member asks to register to an event of the account, likewise;</li>
 *   <li>{@code eventDecision} (weak): the organiser accepted or refused the account's registration, likewise;</li>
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

    /** The identifiers already handled, the oldest forgotten first. */
    private static final Set<String> SEEN = Collections.newSetFromMap(Collections.synchronizedMap(
            new LinkedHashMap<String, Boolean>() {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest) {
                    return size() > SEEN_MAX;
                }
            }));

    private AlertHandler() {
    }

    /** Handles an alert received through the stream. */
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
                    // the rights are HiF's: read again before the screen displays them again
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
     * True the first time this identifier is seen (an alert without an identifier always passes). An alert of a
     * favourite instance is seen by (address, id).
     */
    public static boolean firstTime(@Nullable String id) {
        return id == null || id.isEmpty() || SEEN.add(id);
    }

    /**
     * Carries over the circle held and the display time computed by HiF to the profiles already known; an account the
     * application does not know yet will receive them with its profile.
     *
     * @return the number of profiles updated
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
