package com.project_t48.t8.adapter;

import static com.project_t48.t8.model.modelCommonWs.getKnownUser;
import static com.project_t48.t8.model.modelCommonWs.getUserService;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.fonctionLoadUsers;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelRequestGroup;
import com.projectt48.T6.model.modelUserExtra;
import com.projectt48.T6.model.modelUserWs;

import java.util.ArrayList;
import java.util.List;

/**
 * La liste des groupes d'un onglet : les groupes publics, protégés ou privés, les groupes suivis, ou
 * les demandes d'adhésion, selon la clé de l'onglet.
 *
 * <p>Les listes ne sont lues et modifiées que sur le fil d'affichage : les méthodes d'ajout
 * préparent leur travail sur un fil secondaire (les profils des auteurs sont peut-être à demander),
 * puis déposent le résultat d'un bloc.
 */
public class GroupListAdapter extends RecyclerView.Adapter implements fonctionLoadUsers.listener {

    private static final int TYPE_GROUP = 1, TYPE_SUIVI = 0, TYPE_REQUEST = 2;

    private final GroupRowActions actions;
    private final Activity activity;
    private final enumRefKeyCommon refName;
    /**
     * Les groupes ou les demandes de l'onglet. Lue et modifiée sur le fil d'affichage seulement.
     */
    @NonNull
    private final GroupListModel model = new GroupListModel();
    /**
     * Le bandeau des groupes signalés masqués, décidé pour toute la liste.
     */
    @NonNull
    private final ReportBannerController reportBanner = new ReportBannerController(GroupListAdapter::readReportedAllowed);

    /**
     * @param activity l'activité qui porte la liste
     * @param host     l'écran qui ouvre un groupe et dit les échecs
     * @param refName  la clé de l'onglet : elle dit ce que la liste montre
     */
    public GroupListAdapter(@NonNull Activity activity, @NonNull GroupRowActions.Host host,
                          @NonNull enumRefKeyCommon refName) {
        this.refName = refName;
        this.activity = activity;
        this.actions = new GroupRowActions(activity, host);
    }

    private static boolean readReportedAllowed() {
        final modelUserExtra userExtra =
                fonctionUserPreferences.getUsersExtra(fonctionUserPreferences.getIdUserCurrent());
        return userExtra != null && userExtra.isRead13Circle();
    }

    /**
     * Rattache la liste au bandeau de la page qui l'affiche. À appeler sur le fil d'affichage.
     *
     * <p>Le réglage « lire les contenus signalés » a pu changer depuis le dernier affichage : la liste
     * est alors redessinée.
     */
    public void attachReportBanner(@NonNull TextView banner) {
        reportBanner.attach(banner);
        if (reportBanner.refreshSetting()) notifyItemRangeChanged(0, getItemCount());
        refreshReportBanner();
    }

    /**
     * Libère le bandeau d'une page qui n'est plus affichée : il retient l'activité.
     */
    public void detachReportBanner() {
        reportBanner.detach();
    }

    /**
     * Redécide le bandeau « contenus signalés » pour toute la liste, après chaque changement d'elle.
     */
    private void refreshReportBanner() {
        reportBanner.update(getItemType() != TYPE_REQUEST ? model.reportedCount() : 0);
    }

    /**
     * Gets item group.
     *
     * @param position the position
     * @return the item group
     */
    @Nullable
    public modelGroup getItemGroup(int position) {
        return model.groupAt(position);
    }

    @Nullable
    public modelRequestGroup getItemRequest(int position) {
        return model.requestAt(position);
    }

    /**
     * Remplace la demande par sa nouvelle version. Les demandes se reconnaissent à leur groupe et à
     * l'utilisateur qui les a faites : l'objet relu des préférences n'est jamais celui de la liste.
     */
    private void replaceRequest(@NonNull modelRequestGroup request) {
        activity.runOnUiThread(() -> {
            final int index = model.replaceRequest(request);
            if (index >= 0) notifyItemChanged(index);
        });
    }

    /**
     * Gets item type.
     *
     * @return the item type
     */
    public int getItemType() {
        if (refName.equals(enumRefKeyCommon.Suivi)) return TYPE_SUIVI;
        else if (refName.equals(enumRefKeyCommon.RequestPrivateGroup)) return TYPE_REQUEST;
        else return TYPE_GROUP;
    }

    /**
     * Remplace le groupe de même identifiant, s'il figure dans la liste.
     */
    public void updateItem(@NonNull modelGroup group) {
        activity.runOnUiThread(() -> {
            final int index = model.replaceGroup(group);
            if (index >= 0) {
                notifyItemChanged(index);
                refreshReportBanner();
            }
        });
    }

    /**
     * On create view holder recycler view . view holder.
     *
     * @param parent   the parent
     * @param viewType the view type
     * @return the recycler view . view holder
     */
    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        final LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        final int type = getItemType();
        if (type == TYPE_REQUEST) return UserRequestRowHolder.inflate(inflater, parent);
        return GroupRowHolder.inflate(inflater, parent, type == TYPE_SUIVI, actions,
                reportBanner::isReadAllowed, this::removeById);
    }

    /**
     * On bind view holder.
     *
     * @param holder   the holder
     * @param position the position
     */
    public void onBindViewHolder(@NonNull final RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof GroupRowHolder) {
            ((GroupRowHolder) holder).bind(getItemGroup(position));
        } else {
            bindRequest((UserRequestRowHolder) holder, getItemRequest(position));
        }
    }

    /**
     * Ajoute un groupe, rangé sous la clé donnée.
     *
     * @param group     the group
     * @param keyCommon the key common
     */
    public void addGroup(@Nullable modelGroup group, enumRefKeyCommon keyCommon) {
        if (group == null) return;
        final ArrayList<modelGroup> one = new ArrayList<>();
        one.add(group);
        addGroups(one, keyCommon);
    }

    /**
     * Ajoute des groupes, rangés sous la clé de la liste.
     *
     * @param temposModelGroups the tempos model groups
     */
    public void addGroup(@Nullable ArrayList<modelGroup> temposModelGroups) {
        addGroups(temposModelGroups, refName);
    }

    /**
     * Les groupes dont l'auteur est connu entrent aussitôt dans la liste ; les autres attendent le
     * profil de leur auteur, une seule demande pour tous.
     *
     * <p>Rien n'attend ici : {@code getUserService} patientait jusqu'à 5 s par auteur inconnu, ce qui
     * obligeait à un fil par appel. Le tri se fait sur ce que la mémoire sait déjà
     * ({@code getKnownUser}), et les profils qui manquent sont demandés d'un coup à
     * {@link fonctionLoadUsers}, qui a son propre fil. Un groupe dont l'auteur est inconnu entre donc
     * en tête de liste à l'arrivée du profil, comme le faisait déjà celui dont l'auteur n'avait pas
     * répondu dans le délai.
     */
    private void addGroups(@Nullable List<modelGroup> incoming, enumRefKeyCommon keyCommon) {
        if (incoming == null || incoming.isEmpty()) return;

        final ArrayList<modelGroup> known = new ArrayList<>();
        final ArrayList<modelGroup> unknown = new ArrayList<>();
        final ArrayList<String> idUsers = new ArrayList<>();
        for (modelGroup group : incoming) {
            if (group == null || group.getIdUser() == null) continue;
            if (getKnownUser(group.getIdUser()) == null) {
                unknown.add(group);
                if (!idUsers.contains(group.getIdUser())) idUsers.add(group.getIdUser());
            } else {
                known.add(group);
            }
        }
        if (!known.isEmpty()) activity.runOnUiThread(() -> insertGroups(known, false));
        if (!idUsers.isEmpty()) {
            new fonctionLoadUsers(activity, this, idUsers, keyCommon, unknown).send();
        }
    }

    /**
     * Insère d'un bloc, sur le fil d'affichage, les groupes que la liste ne contient pas déjà. Les
     * groupes se comparent par identifiant : le flux réémet des groupes déjà reçus.
     */
    private void insertGroups(@NonNull List<modelGroup> toAdd, boolean atStart) {
        final GroupListModel.Range range = model.insertGroups(toAdd, atStart);
        if (range == null) return;
        notifyItemRangeInserted(range.start, range.count);
        refreshReportBanner();
    }

    public void addRequest(@Nullable modelRequestGroup requestGroupUser) {
        if (requestGroupUser == null) return;
        final ArrayList<modelRequestGroup> one = new ArrayList<>();
        one.add(requestGroupUser);
        addRequest(one);
    }

    /**
     * Même tri que {@link #addGroups} pour les demandes : celles dont le demandeur est connu entrent
     * aussitôt, les autres à l'arrivée des profils.
     */
    public void addRequest(@Nullable ArrayList<modelRequestGroup> requestGroupUsers) {
        if (requestGroupUsers == null || requestGroupUsers.isEmpty()) return;

        final ArrayList<modelRequestGroup> known = new ArrayList<>();
        final ArrayList<modelRequestGroup> unknown = new ArrayList<>();
        final ArrayList<String> idUsers = new ArrayList<>();
        for (modelRequestGroup request : requestGroupUsers) {
            if (request == null || request.getIdUserRequest() == null) continue;
            if (getKnownUser(request.getIdUserRequest()) == null) {
                unknown.add(request);
                if (!idUsers.contains(request.getIdUserRequest())) idUsers.add(request.getIdUserRequest());
            } else {
                known.add(request);
            }
        }
        if (!known.isEmpty()) activity.runOnUiThread(() -> insertRequests(known, false));
        if (!idUsers.isEmpty()) new fonctionLoadUsers(activity, this, idUsers, unknown).send();
    }

    private void insertRequests(@NonNull List<modelRequestGroup> toAdd, boolean atStart) {
        final GroupListModel.Range range = model.insertRequests(toAdd, atStart);
        if (range != null) notifyItemRangeInserted(range.start, range.count);
    }

    /**
     * Redessine la ligne du groupe, si la liste en a une. Peut être appelée depuis n'importe quel fil.
     */
    public void notifyGroupChanged(@Nullable String idGroup) {
        activity.runOnUiThread(() -> {
            final int index = model.indexOfGroup(idGroup);
            if (index >= 0) notifyItemChanged(index);
        });
    }

    /**
     * Gets item count.
     *
     * @return the item count
     */
    @Override
    public int getItemCount() {
        return getItemType() == TYPE_REQUEST ? model.requestCount() : model.groupCount();
    }

    /**
     * Retire de la liste le groupe de cet identifiant, s'il y figure. Peut être appelée depuis
     * n'importe quel fil.
     *
     * <p>La ligne se retrouve par son identifiant au moment du retrait : la position qu'elle avait
     * quand on a touché « quitter » a pu changer pendant que le serveur répondait.
     */
    public void removeById(@Nullable String idGroup) {
        activity.runOnUiThread(() -> {
            final int index = model.removeGroup(idGroup);
            if (index < 0) return;
            notifyItemRemoved(index);
            refreshReportBanner();
        });
    }

    /**
     * Finished user for group.
     *
     * @param idGroup   the id group
     * @param keyCommon the key common
     * @param groups    the groups
     */
    @Override
    public void FinishedUserForGroup(String idGroup, enumRefKeyCommon keyCommon, @Nullable ArrayList<modelGroup> groups) {
        if (groups == null) return;
        activity.runOnUiThread(() -> insertGroups(groups, true));
    }

    @Override
    public void FinishedUserForRequestGroup(@Nullable ArrayList<modelRequestGroup> requestGroupUsers) {
        if (requestGroupUsers == null) return;
        activity.runOnUiThread(() -> insertRequests(requestGroupUsers, true));
    }

    /**
     * Lie la ligne d'une demande d'adhésion à un groupe privé.
     */
    private void bindRequest(@NonNull UserRequestRowHolder row, @Nullable modelRequestGroup requestGroup) {
        // le profil du demandeur ou le groupe peuvent manquer : la ligne est alors vide, et non plantée
        final modelUserWs userRequest = requestGroup != null ? getUserService(requestGroup.getIdUserRequest()) : null;
        final modelGroup group = requestGroup != null
                ? fonctionUserPreferences.getModelGroupByRequest(requestGroup.getIdGroup(), null) : null;
        if (requestGroup == null || userRequest == null || group == null) {
            row.clear(null);
            return;
        }

        row.bind(userRequest, activity.getString(R.string.group_request_title, group.getName()), userRequest.getName(),
                v -> UserRequestRowHolder.openProfile(activity, v.getRootView(), userRequest));

        // les boutons sont remontrés quand la ligne recyclée redevient celle d'un propriétaire
        final boolean owner = fonctionUserPreferences.getIdUserCurrent().equals(group.getIdUser())
                && requestGroup.getRefActionGroupSuivi() == enumRefActionGroupSuivi.request;
        row.setActions(owner, owner,
                (progress, position) -> actions.answer(group, userRequest, enumRefActionGroupSuivi.banned,
                        progress, position, this::replaceRequest),
                (progress, position) -> actions.answer(group, userRequest, enumRefActionGroupSuivi.suivi,
                        progress, position, this::replaceRequest));
    }

}
