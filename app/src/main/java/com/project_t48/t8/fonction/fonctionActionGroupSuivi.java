package com.project_t48.t8.fonction;

import java.util.Set;
import com.projectt48.T7.temple.GroupActions;
import com.projectt48.T7.records.result;
import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterInfoUserInGroup;
import com.project_t48.t8.client.t8Call;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.projectt48.T6.enums.enumRefReturnInsertUpdateGroupSuivi;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelRequestGroup;
import com.project_t48.t8.webSocket.webSocketHiF;

import java.util.ArrayList;
import java.util.function.Consumer;

/**
 * Join a group, ban someone from it, accept a request.
 *
 * <p>The server decides, then three things follow depending on the group type: updating the follow kept locally,
 * notifying the other sessions through the WebSocket, and refreshing the displayed list. This class keeps that
 * sequence — it replaces {@code javaCallInsertActionGroupSuivi}, of which only the network part changed.
 */
public final class fonctionActionGroupSuivi {

    private final Context context;
    private final String idUserRequestOrder;
    private final String idUserInserted;
    private final long date;
    private final modelGroup group;
    private final enumRefActionGroupSuivi refActionGroupSuivi;

    @Nullable
    private final adapterInfoUserInGroup adapterInfoUserInGroup;
    @Nullable
    private final fonctionDisposeProgressButton disposeProgressButton;
    /**
     * Called with the updated request when the server has accepted the action on a request: the list of requests
     * replaces the row there. {@code null} outside that list.
     */
    @Nullable
    private final Consumer<modelRequestGroup> onRequestUpdated;
    private final int positionItem;
    /** The server of the group: the main server, or a favourite (its groups share the tabs, owner, 2026-11-17). */
    @NonNull
    private final com.project_t48.t8.chat.ChatServer server;

    /** Told once HiF accepted the action and its effects are applied; on the thread of the answer. */
    @Nullable
    private Runnable onAccepted;

    /** Why, for a ban (HiF BANNISSEMENTS.md); {@code null} without one. */
    @Nullable
    private String reason;

    @NonNull
    public fonctionActionGroupSuivi because(@Nullable String reason) {
        this.reason = reason;
        return this;
    }

    /**
     * What to do once HiF accepted the action: the public card draws itself again (bug of 2026-12-07, owner: « le
     * système n'indique pas que le groupe est suivi »; « Suivre ce groupe » and « Inviter » stayed after following).
     */
    @NonNull
    public fonctionActionGroupSuivi onAccepted(@Nullable Runnable then) {
        this.onAccepted = then;
        return this;
    }

    public fonctionActionGroupSuivi(Context context, String idUserInserted, long time,
                                    modelGroup group, enumRefActionGroupSuivi action,
                                    @Nullable adapterInfoUserInGroup adapterInfoUserInGroup,
                                    @Nullable fonctionDisposeProgressButton disposeProgressButton,
                                    int position, @Nullable Consumer<modelRequestGroup> onRequestUpdated) {
        this.context = context;
        this.server = com.project_t48.t8.chat.ChatServers.of(context);
        // the account's id on that server; never the main server's id for a favourite (it means nothing there)
        final String me = server.idUser();
        this.idUserRequestOrder = me != null ? me
                : server.address().isEmpty() ? fonctionUserPreferences.getIdUserCurrent() : "";
        this.idUserInserted = idUserInserted;
        this.date = time;
        this.group = group;
        this.refActionGroupSuivi = action;
        this.adapterInfoUserInGroup = adapterInfoUserInGroup;
        this.disposeProgressButton = disposeProgressButton;
        this.positionItem = position;
        this.onRequestUpdated = onRequestUpdated;
    }

    /**
     * Sends the action and applies its consequences. Returns immediately. The call and the reading of HiF's answer,
     * then what the accepted action entails, are T7's ({@link GroupActions}, phase 6 of HiF T8-VERS-T7.md).
     */
    public void send() {
        server.call(client -> result.success(GroupActions.membership(client, group.getIdGroup(), idUserInserted,
                        idUserRequestOrder, refActionGroupSuivi, date, reason)),
                new t8Call.onResult<enumRefReturnInsertUpdateGroupSuivi>() {

                    @Override
                    public void onSuccess(enumRefReturnInsertUpdateGroupSuivi outcome) {
                        apply(outcome);
                    }

                    @Override
                    public void onFailure(@Nullable String raison) {
                        apply(enumRefReturnInsertUpdateGroupSuivi.neverLand);
                    }
                });
    }

    private void apply(@NonNull enumRefReturnInsertUpdateGroupSuivi outcome) {
        if (outcome != enumRefReturnInsertUpdateGroupSuivi.ok) {
            refuse(outcome);
            return;
        }
        // a favourite's group: nothing of the main server's stream or of the groups kept for it changes
        final Set<GroupActions.Effect> effects = GroupActions.effects(group, refActionGroupSuivi, idUserRequestOrder,
                idUserInserted, server.address().isEmpty());
        if (effects.contains(GroupActions.Effect.SHRINE_TIE)) {
            // the account's own tie there changes with its own action (a card shows « en attente » after a request)
            com.project_t48.t8.instances.InstanceSessions.tie(server.address(), group.getIdGroup(), refActionGroupSuivi);
        }
        if (effects.contains(GroupActions.Effect.SHRINE_JOINED)) {
            // the account itself joined there: its stream connects the group and the « Suivi » tab shows it
            fonctionSnackBarService.make(context, context.getString(R.string.group_connect_invit),
                    Snackbar.LENGTH_SHORT).show();
            com.project_t48.t8.instances.FavouriteGroups.joined(server.address(), group);
        }
        if (effects.contains(GroupActions.Effect.ANNOUNCE_JOIN)) announceJoin();
        // a request, or an acceptance, a ban or a removal of another account (defect D3)
        if (effects.contains(GroupActions.Effect.ANNOUNCE_PRIVATE_ACTION)) announcePrivateAction();
        // defect D10 (tests of 2026-11-24): the account's own request joins its « Demandes », waiting for the answer
        if (effects.contains(GroupActions.Effect.OWN_REQUEST_WAITS)) {
            webSocketHiF.requestSent(group, idUserInserted, date);
        }
        // defect D11: the creator following their own private group connects it on the stream
        if (effects.contains(GroupActions.Effect.CONNECT_OWN_PRIVATE_GROUP)) {
            webSocketHiF.sendMsgRegisteredGroup(new ArrayList<>(java.util.List.of(group)));
        }
        // G7 and D17: a group the account left goes from the session and the bubble, and comes back to its type tab
        if (effects.contains(GroupActions.Effect.LEFT)) {
            final String left = group.getIdGroup();
            com.project_t48.t8.fonction.UiExecutors.io().execute(() -> webSocketHiF.groupLeft(left));
        }
        refreshDisplay();
        if (onAccepted != null) onAccepted.run();
    }

    /**
     * Records the follow and makes the new member known.
     *
     * <p>Bug of 2026-12-06 (« les groupes publics ne peuvent pas être suivis, uniquement invité »): the row was written
     * over every other kept request, the group was not added to the groups kept on the device (the bubble registers
     * only those: closed then opened again, it lost the group), and the message said « en tant qu'invité ».
     */
    private void announceJoin() {
        fonctionUserPreferences.setRequestGroup(RequestRows.withJoin(fonctionUserPreferences.getRequestGroup(null),
                GroupActions.joinRow(group, date)));
        fonctionUserPreferences.setGroupByType(new ArrayList<>(java.util.List.of(group)),
                com.project_t48.t8.enumClass.enumRefKeyCommon.All);
        android.util.Log.i(com.project_t48.t8.bubble.GroupRefusals.TAG, "groupe " + group.getIdGroup() + " ("
                + group.getTypeGroup() + ") suivi : gardé sur l'appareil, la bulle l'inscrira à chaque ouverture");

        fonctionSnackBarService.make(context, context.getString(R.string.group_followed_now),
                Snackbar.LENGTH_SHORT).show();

        webSocketHiF.sendMsgRegisteredGroup(new ArrayList<>(java.util.List.of(GroupActions.joinAnnouncement(group, date))));
    }

    /**
     * Updates the kept request, then notifies the only two sessions concerned.
     */
    private void announcePrivateAction() {
        // every kept row stays: only the « suivi » rows of this group change (bug of 2026-12-06, the others were lost)
        fonctionUserPreferences.setRequestGroup(RequestRows.withAction(fonctionUserPreferences.getRequestGroup(null),
                group.getIdGroup(), refActionGroupSuivi));

        webSocketHiF.sendActionSpecialGroup(GroupActions.privateAction(group.getIdGroup(), idUserRequestOrder,
                idUserInserted, refActionGroupSuivi,
                fonctionUserPreferences.getPrivateKeyUser().getKeyActionUserPrivateGroup()));
    }

    private void refreshDisplay() {
        if (adapterInfoUserInGroup != null) {
            // The member's status changes in the sheet before it is redrawn: the row was read again with the old
            // status and showed again the « bannir » or « accepter » buttons of an action already done.
            final java.util.Map<String, enumRefActionGroupSuivi> statuses =
                    group.getInfoUser() != null ? group.getInfoUser().getMapUserAndStatus() : null;
            if (statuses != null && idUserInserted != null) {
                try {
                    statuses.put(idUserInserted, refActionGroupSuivi);
                } catch (UnsupportedOperationException ignored) {
                    // a frozen table: the row keeps the old status until the next opening
                }
            }
            adapterInfoUserInGroup.notifyItemChanged(positionItem);
        } else if (onRequestUpdated != null) {
            // the main server keeps its requests; a favourite's are only in the tab
            final boolean main = server.address().isEmpty();
            final modelRequestGroup requestGroup = main
                    ? fonctionUserPreferences.getModelRequest(group.getIdGroup(), idUserInserted) : answered();
            if (requestGroup != null) {
                requestGroup.setRefActionGroupSuivi(refActionGroupSuivi);
                if (main) fonctionUserPreferences.updateRequestGroup(requestGroup);
                onRequestUpdated.accept(requestGroup);
            }
        }
        if (disposeProgressButton != null) disposeProgressButton.GoneAndDisable();
    }

    /** The request this action answered, as the tab of a favourite's requests knows it (its group and requester). */
    @NonNull
    private modelRequestGroup answered() {
        final modelRequestGroup request = new modelRequestGroup();
        request.setIdGroup(group.getIdGroup());
        request.setIdUserRequest(idUserInserted);
        request.setDateRequest(date);
        return request;
    }

    /**
     * Says why the server refused, and gives the button back.
     */
    private void refuse(@NonNull enumRefReturnInsertUpdateGroupSuivi outcome) {
        final int message = switch (outcome) {
            case lawnLevel -> R.string.group_action_refused_law_level;
            case userNo -> R.string.group_action_refused_no_access;
            case numberConversRulesMax -> R.string.group_action_refused_max_users;
            case countNo -> R.string.group_action_refused_count;
            case requestNo -> R.string.group_action_refused_not_allowed;
            case circle13 -> R.string.circle13_refused;
            case groupFrozen -> R.string.group_frozen_refused;
            default -> R.string.group_action_refused_unknown;
        };
        // the message was created without being shown: the server's refusal said nothing
        fonctionSnackBarService.make(context, context.getString(message), Snackbar.LENGTH_SHORT).show();

        if (disposeProgressButton != null) disposeProgressButton.Dispose();
    }
}
