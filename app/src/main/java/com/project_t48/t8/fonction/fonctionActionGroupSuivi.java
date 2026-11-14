package com.project_t48.t8.fonction;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterInfoUserInGroup;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.projectt48.T6.enums.enumRefReturnInsertUpdateGroupSuivi;
import com.projectt48.T6.enums.enumTypeGroup;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelRequestGroup;
import com.projectt48.T6.model.modelRequestGroupUserWs;
import com.project_t48.t8.webSocket.webSocketHiF;

import java.util.ArrayList;
import java.util.function.Consumer;

/**
 * Rejoindre un groupe, en bannir quelqu'un, accepter une demande.
 *
 * <p>Le serveur tranche, puis trois choses en découlent selon le type de groupe : la mise à jour du
 * suivi conservé localement, la notification des autres sessions par le WebSocket, et le
 * rafraîchissement de la liste affichée. Cette classe garde cet enchaînement — elle remplace
 * {@code javaCallInsertActionGroupSuivi}, dont seule la partie réseau a changé.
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
     * Appelé avec la demande mise à jour quand le serveur a accepté l'action sur une demande : la liste
     * des demandes y remplace la ligne. {@code null} hors de cette liste.
     */
    @Nullable
    private final Consumer<modelRequestGroup> onRequestUpdated;
    private final int positionItem;

    public fonctionActionGroupSuivi(Context context, String idUserInserted, long time,
                                    modelGroup group, enumRefActionGroupSuivi action,
                                    @Nullable adapterInfoUserInGroup adapterInfoUserInGroup,
                                    @Nullable fonctionDisposeProgressButton disposeProgressButton,
                                    int position, @Nullable Consumer<modelRequestGroup> onRequestUpdated) {
        this.context = context;
        this.idUserRequestOrder = fonctionUserPreferences.getIdUserCurrent();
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
     * Envoie l'action et applique sa suite. Rend la main immédiatement.
     */
    public void send() {
        t8Call.run(() -> t8Client.get(context).groups().membershipAction(
                        group.getIdGroup(), idUserInserted, idUserRequestOrder, refActionGroupSuivi, date),
                new t8Call.onResult<String>() {

                    @Override
                    public void onSuccess(String code) {
                        apply(read(code));
                    }

                    @Override
                    public void onFailure(@Nullable String raison) {
                        apply(enumRefReturnInsertUpdateGroupSuivi.neverLand);
                    }
                });
    }

    /**
     * Le serveur rend le nom d'une valeur de {@link enumRefReturnInsertUpdateGroupSuivi} ; un nom
     * inconnu vaut {@code neverLand}, le refus par défaut.
     */
    @NonNull
    private static enumRefReturnInsertUpdateGroupSuivi read(@Nullable String code) {
        if (code == null) return enumRefReturnInsertUpdateGroupSuivi.neverLand;
        try {
            return enumRefReturnInsertUpdateGroupSuivi.valueOf(code);
        } catch (IllegalArgumentException e) {
            return enumRefReturnInsertUpdateGroupSuivi.neverLand;
        }
    }

    private void apply(@NonNull enumRefReturnInsertUpdateGroupSuivi outcome) {
        if (outcome != enumRefReturnInsertUpdateGroupSuivi.ok) {
            refuse(outcome);
            return;
        }

        // un suivi de groupe ouvert se signale aux autres sessions ; une action sur un groupe privé
        // ne concerne que son créateur et l'utilisateur visé
        if (refActionGroupSuivi == enumRefActionGroupSuivi.suivi
                && (group.getTypeGroup() == enumTypeGroup.Public
                || group.getTypeGroup() == enumTypeGroup.Protected)) {
            announceJoin();
        } else if (group.getTypeGroup() == enumTypeGroup.Private
                && ((idUserInserted.equals(group.getIdUser())
                && refActionGroupSuivi == enumRefActionGroupSuivi.banned)
                || (idUserInserted.equals(group.getIdUser())
                && refActionGroupSuivi == enumRefActionGroupSuivi.suivi)
                || refActionGroupSuivi == enumRefActionGroupSuivi.request)) {
            announcePrivateAction();
        }

        refreshDisplay();
    }

    /**
     * Enregistre le suivi et fait connaître le nouveau membre.
     */
    private void announceJoin() {
        final modelRequestGroup model = new modelRequestGroup();
        model.setIdUserRequest(group.getIdUser());
        model.setIdGroup(group.getIdGroup());
        model.setRefActionGroupSuivi(enumRefActionGroupSuivi.suivi);
        model.setDateRequest(date);

        final ArrayList<modelRequestGroup> suivis =
                fonctionUserPreferences.getRequestGroup(enumRefActionGroupSuivi.suivi);
        suivis.add(model);
        fonctionUserPreferences.setRequestGroup(suivis);

        fonctionSnackBarService.make(context, context.getString(R.string.group_connect_invit),
                Snackbar.LENGTH_SHORT).show();

        final modelGroup groupForWs = new modelGroup();
        groupForWs.setIdUser(group.getIdUser());
        groupForWs.setIdGroup(group.getIdGroup());
        groupForWs.setName(group.getName());
        groupForWs.getInfoUser().setNbUser(group.getInfoUser().getNbUser() + 1);
        groupForWs.setTypeGroup(group.getTypeGroup());
        groupForWs.setBackground(group.getBackground());
        groupForWs.setDate(date);

        final ArrayList<modelGroup> groups = new ArrayList<>();
        groups.add(groupForWs);
        webSocketHiF.sendMsgRegisteredGroup(groups);
    }

    /**
     * Met à jour la demande conservée, puis prévient les deux seules sessions concernées.
     */
    private void announcePrivateAction() {
        final ArrayList<modelRequestGroup> suivis =
                fonctionUserPreferences.getRequestGroup(enumRefActionGroupSuivi.suivi);
        for (modelRequestGroup suivi : suivis) {
            if (group.getIdGroup() != null && group.getIdGroup().equals(suivi.getIdGroup())) {
                suivi.setRefActionGroupSuivi(refActionGroupSuivi);
            }
        }
        fonctionUserPreferences.setRequestGroup(suivis);

        final modelRequestGroupUserWs requestGroupUserWs = new modelRequestGroupUserWs();
        requestGroupUserWs.setIdGroup(group.getIdGroup());
        requestGroupUserWs.setIdUserCreatorRequest(idUserRequestOrder);
        requestGroupUserWs.setIdUserInsert(idUserInserted);
        requestGroupUserWs.setRefActionGroupSuivi(refActionGroupSuivi);
        requestGroupUserWs.setKeyRequestGroupUserWs(
                fonctionUserPreferences.getPrivateKeyUser().getKeyActionUserPrivateGroup());
        webSocketHiF.sendActionSpecialGroup(requestGroupUserWs);
    }

    private void refreshDisplay() {
        if (adapterInfoUserInGroup != null) {
            // Le statut du membre change dans la fiche avant de la redessiner : la ligne se relisait avec
            // l'ancien statut et remontrait les boutons « bannir » ou « accepter » d'une action déjà faite.
            final java.util.Map<String, enumRefActionGroupSuivi> statuses =
                    group.getInfoUser() != null ? group.getInfoUser().getMapUserAndStatus() : null;
            if (statuses != null && idUserInserted != null) {
                try {
                    statuses.put(idUserInserted, refActionGroupSuivi);
                } catch (UnsupportedOperationException ignored) {
                    // une table figée : la ligne garde l'ancien statut jusqu'à la prochaine ouverture
                }
            }
            adapterInfoUserInGroup.notifyItemChanged(positionItem);
        } else if (onRequestUpdated != null) {
            final modelRequestGroup requestGroup =
                    fonctionUserPreferences.getModelRequest(group.getIdGroup(), idUserInserted);
            if (requestGroup != null) {
                requestGroup.setRefActionGroupSuivi(refActionGroupSuivi);
                fonctionUserPreferences.updateRequestGroup(requestGroup);
                onRequestUpdated.accept(requestGroup);
            }
        }
        if (disposeProgressButton != null) disposeProgressButton.GoneAndDisable();
    }

    /**
     * Dit pourquoi le serveur a refusé, et rend le bouton.
     */
    private void refuse(@NonNull enumRefReturnInsertUpdateGroupSuivi outcome) {
        final int message = switch (outcome) {
            case lawnLevel -> R.string.group_action_refused_law_level;
            case userNo -> R.string.group_action_refused_no_access;
            case numberConversRulesMax -> R.string.group_action_refused_max_users;
            case countNo -> R.string.group_action_refused_count;
            case requestNo -> R.string.group_action_refused_not_allowed;
            case circle13 -> R.string.circle13_refused;
            default -> R.string.group_action_refused_unknown;
        };
        // le message se créait sans être montré : le refus du serveur ne disait rien
        fonctionSnackBarService.make(context, context.getString(message), Snackbar.LENGTH_SHORT).show();

        if (disposeProgressButton != null) disposeProgressButton.Dispose();
    }
}
