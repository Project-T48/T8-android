package com.project_t48.t8.adapter;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;
import static com.project_t48.t8.model.modelCommonWs.getKnownUser;
import static com.project_t48.t8.model.modelCommonWs.getUserService;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.fonctionLoadUsers;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.fonction.fonctionDate;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.fonction.UserAvatarLoader;
import com.project_t48.t8.fonction.Views;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelRequestGroup;
import com.projectt48.T6.model.modelUserExtra;
import com.projectt48.T6.model.modelUserWs;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

/**
 * La liste des groupes d'un onglet : les groupes publics, protégés ou privés, les groupes suivis, ou
 * les demandes d'adhésion, selon la clé de l'onglet.
 *
 * <p>Les listes ne sont lues et modifiées que sur le fil d'affichage : les méthodes d'ajout
 * préparent leur travail sur un fil secondaire (les profils des auteurs sont peut-être à demander),
 * puis déposent le résultat d'un bloc.
 */
public class adapterGroupT8 extends RecyclerView.Adapter implements fonctionLoadUsers.listener {

    private static final int TYPE_GROUP = 1, TYPE_SUIVI = 0, TYPE_REQUEST = 2;
    /**
     * La taille demandée pour l'avatar d'une ligne (la vue en fait 50) : le double, comme avant, pour
     * rester net sur un écran dense.
     */
    private static final int AVATAR_DP = 100;

    private final GroupRowActions actions;
    private final Activity activity;
    private final enumRefKeyCommon refName;
    @NonNull
    private final ArrayList<modelGroup> modelGroups;
    @NonNull
    private final ArrayList<modelRequestGroup> modelRequestGroupUsers;
    /**
     * Vrai quand l'utilisateur a accepté de voir les contenus signalés.
     */
    private boolean userReadReported;
    /**
     * Le bandeau de la page qui affiche cette liste, ou {@code null} quand aucune page ne l'affiche.
     */
    @Nullable
    private TextView infoReportGroup;

    /**
     * @param activity l'activité qui porte la liste
     * @param host     l'écran qui ouvre un groupe et dit les échecs
     * @param refName  la clé de l'onglet : elle dit ce que la liste montre
     */
    public adapterGroupT8(@NonNull Activity activity, @NonNull GroupRowActions.Host host,
                          @NonNull enumRefKeyCommon refName) {
        this.refName = refName;
        this.activity = activity;
        this.actions = new GroupRowActions(activity, host);
        this.modelGroups = new ArrayList<>();
        this.modelRequestGroupUsers = new ArrayList<>();
        this.userReadReported = readReportedAllowed();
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
        infoReportGroup = banner;
        final boolean allowed = readReportedAllowed();
        if (allowed != userReadReported) {
            userReadReported = allowed;
            notifyItemRangeChanged(0, getItemCount());
        }
        refreshReportBanner();
    }

    /**
     * Libère le bandeau d'une page qui n'est plus affichée : il retient l'activité.
     */
    public void detachReportBanner() {
        infoReportGroup = null;
    }

    /**
     * Décide une fois pour toute la liste si le bandeau « contenus signalés » est affiché : il l'est
     * quand des groupes signalés sont masqués, avec leur nombre.
     */
    private void refreshReportBanner() {
        final TextView banner = infoReportGroup;
        if (banner == null) return;

        int reported = 0;
        if (getItemType() != TYPE_REQUEST) {
            for (modelGroup group : modelGroups) {
                if (group.isReported()) reported++;
            }
        }
        final boolean shown = reported > 0 && !userReadReported;
        if (shown) {
            banner.setText(activity.getString(R.string.groups_reported_banner, reported));
        }
        Views.setVisible(banner, shown);
    }

    /**
     * Gets item group.
     *
     * @param position the position
     * @return the item group
     */
    @Nullable
    public modelGroup getItemGroup(int position) {
        List<modelGroup> list = this.modelGroups;
        if (position >= 0 && position < list.size()) {
            return list.get(position);
        } else return null;
    }

    @Nullable
    public modelRequestGroup getItemRequest(int position) {
        List<modelRequestGroup> list = this.modelRequestGroupUsers;
        if (position >= 0 && position < list.size()) {
            return list.get(position);
        } else return null;
    }

    /**
     * Remplace la demande par sa nouvelle version. Les demandes se reconnaissent à leur groupe et à
     * l'utilisateur qui les a faites : l'objet relu des préférences n'est jamais celui de la liste.
     */
    private void replaceRequest(@NonNull modelRequestGroup request) {
        activity.runOnUiThread(() -> {
            final int index = indexOfRequest(request);
            if (index >= 0) {
                modelRequestGroupUsers.set(index, request);
                notifyItemChanged(index);
            }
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
            final int index = indexOfGroup(group.getIdGroup());
            if (index >= 0) {
                modelGroups.set(index, group);
                notifyItemChanged(index);
                refreshReportBanner();
            }
        });
    }

    private int indexOfGroup(@Nullable String idGroup) {
        if (idGroup == null) return -1;
        for (int i = 0; i < modelGroups.size(); i++) {
            if (idGroup.equals(modelGroups.get(i).getIdGroup())) return i;
        }
        return -1;
    }

    private static boolean sameRequest(@NonNull modelRequestGroup a, @NonNull modelRequestGroup b) {
        return a == b || (Objects.equals(a.getIdGroup(), b.getIdGroup())
                && Objects.equals(a.getIdUserRequest(), b.getIdUserRequest()));
    }

    private int indexOfRequest(@NonNull modelRequestGroup request) {
        for (int i = 0; i < modelRequestGroupUsers.size(); i++) {
            if (sameRequest(request, modelRequestGroupUsers.get(i))) return i;
        }
        return -1;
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
        return new GroupRowHolder(inflater.inflate(R.layout.item_group, parent, false), type == TYPE_SUIVI);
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
        final HashSet<String> present = new HashSet<>();
        for (modelGroup group : modelGroups) present.add(group.getIdGroup());

        final ArrayList<modelGroup> fresh = new ArrayList<>();
        for (modelGroup group : toAdd) {
            if (group != null && group.getIdGroup() != null && present.add(group.getIdGroup())) {
                fresh.add(group);
            }
        }
        if (fresh.isEmpty()) return;

        final int start = atStart ? 0 : modelGroups.size();
        modelGroups.addAll(start, fresh);
        notifyItemRangeInserted(start, fresh.size());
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
        final ArrayList<modelRequestGroup> fresh = new ArrayList<>();
        for (modelRequestGroup request : toAdd) {
            if (request == null || indexOfRequest(request) >= 0) continue;
            boolean duplicate = false;
            for (modelRequestGroup other : fresh) {
                if (sameRequest(request, other)) {
                    duplicate = true;
                    break;
                }
            }
            if (!duplicate) fresh.add(request);
        }
        if (fresh.isEmpty()) return;

        final int start = atStart ? 0 : modelRequestGroupUsers.size();
        modelRequestGroupUsers.addAll(start, fresh);
        notifyItemRangeInserted(start, fresh.size());
    }

    /**
     * Gets item id.
     *
     * @param position the position
     * @return the item id
     */
    public long getItemId(int position) {
        return position;
    }

    /**
     * La position du groupe dans la liste, ou -1 quand il n'y figure pas. À appeler sur le fil
     * d'affichage : la position se lit dans la liste elle-même, qui change à chaque insertion.
     *
     * @param id the id
     * @return the item position by id
     */
    public int getItemPositionById(String id) {
        return indexOfGroup(id);
    }

    /**
     * Redessine la ligne du groupe, si la liste en a une. Peut être appelée depuis n'importe quel fil.
     */
    public void notifyGroupChanged(@Nullable String idGroup) {
        activity.runOnUiThread(() -> {
            final int index = indexOfGroup(idGroup);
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
        if (getItemType() == TYPE_REQUEST) {
            return modelRequestGroupUsers.size();
        } else {
            return modelGroups.size();
        }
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
            final int index = indexOfGroup(idGroup);
            if (index < 0) return;
            modelGroups.remove(index);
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
     * L'avatar de l'utilisateur, ou rien tant que son profil n'est pas connu. La ligne recyclée ne
     * garde pas l'avatar du groupe précédent pendant le téléchargement, et chaque ligne recharge le
     * sien : le rafraîchissement des autres lignes du même auteur n'est plus nécessaire.
     */
    private void showAvatar(@NonNull ImageView image, @Nullable modelUserWs user) {
        UserAvatarLoader.load(image, user, AVATAR_DP);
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

    /**
     * La ligne d'un groupe, pour tous les onglets. Dans l'onglet des groupes suivis, elle ouvre le
     * groupe au clic et montre les boutons « purger » et « quitter » ; ailleurs ces deux boutons restent
     * masqués et la ligne n'a que l'avatar de l'auteur comme action.
     */
    class GroupRowHolder extends RecyclerView.ViewHolder {

        private final TextView dateView;
        private final TextView name_groupe;
        private final ImageView image_user;
        final CardView cardViewGroup;
        private final ConstraintLayout background;
        private final RecyclerView tags;
        private final adapterGroupTag tagsAdapter;
        private final TextView infoReportItemGroup;
        private final FrameLayout frameLayout;
        private final ImageButton purge;
        private final ImageButton remove;
        /**
         * Vrai pour la ligne d'un groupe suivi.
         */
        private final boolean followed;
        /**
         * Les paramètres de la ligne affichée, remis quand une ligne masquée est réutilisée.
         */
        @Nullable
        private final ViewGroup.LayoutParams shownParams;
        private boolean rowVisible = true;

        GroupRowHolder(@NonNull View itemView, boolean followed) {
            super(itemView);
            this.followed = followed;
            cardViewGroup = itemView.findViewById(R.id.cardViewGroup);
            background = itemView.findViewById(R.id.layout_group_item);
            image_user = itemView.findViewById(R.id.PhotoUser);
            name_groupe = itemView.findViewById(R.id.Connected);
            dateView = itemView.findViewById(R.id.Date);
            tags = itemView.findViewById(R.id.tags);
            infoReportItemGroup = itemView.findViewById(R.id.infoReportItemGroup);
            frameLayout = itemView.findViewById(R.id.item_group);
            purge = itemView.findViewById(R.id.ButtonPurge);
            remove = itemView.findViewById(R.id.buttonRemove);
            shownParams = itemView.getLayoutParams();

            // seul le nom prend la couleur choisie par l'utilisateur, une fois à la création : les fonds de la
            // carte et de la ligne sont dans le layout
            fonctionUserPreferences.tintAccent(name_groupe);

            // un holder garde le même type de ligne toute sa vie : les boutons se posent une fois
            Views.setVisible(purge, followed);
            Views.setVisible(remove, followed);
            if (followed) {
                // les boutons occupent déjà le haut de la ligne suivie : sa carte est plus serrée
                removeTopMargin(name_groupe);
                removeTopMargin(tags);
            }

            // le gestionnaire et l'adaptateur des étiquettes ne changent pas d'une liaison à l'autre
            tagsAdapter = new adapterGroupTag();
            tags.setLayoutManager(new LinearLayoutManager(itemView.getContext(), LinearLayoutManager.HORIZONTAL, false));
            tags.setAdapter(tagsAdapter);
        }

        private void removeTopMargin(@NonNull View view) {
            ((ViewGroup.MarginLayoutParams) view.getLayoutParams()).topMargin = 0;
        }

        /**
         * Montre ou masque toute la ligne. Une ligne masquée l'est aussi dans sa taille : GONE seul
         * laisserait la liste lui réserver sa hauteur.
         */
        void setRowVisible(boolean visible) {
            if (visible == rowVisible) return;
            rowVisible = visible;
            if (visible) {
                itemView.setLayoutParams(shownParams != null ? shownParams
                        : new RecyclerView.LayoutParams(RecyclerView.LayoutParams.MATCH_PARENT, RecyclerView.LayoutParams.WRAP_CONTENT));
                itemView.setVisibility(VISIBLE);
            } else {
                itemView.setVisibility(GONE);
                itemView.setLayoutParams(new RecyclerView.LayoutParams(0, 0));
            }
        }

        /**
         * Lie la ligne à un groupe. Toute vue qu'une liaison précédente a pu masquer est remontrée.
         */
        void bind(@Nullable modelGroup item) {
            if (item == null) {
                setRowVisible(false);
                return;
            }

            // un groupe signalé reste caché tant que l'utilisateur n'a pas accepté de lire ces contenus
            final boolean reported = item.isReported();
            setRowVisible(!(reported && !userReadReported));

            final boolean reportShown = reported && userReadReported;
            if (reportShown) {
                infoReportItemGroup.setText(R.string.media_13_circle_read_true);
            }
            Views.setVisible(infoReportItemGroup, reportShown);

            frameLayout.setVisibility(VISIBLE);
            background.setVisibility(VISIBLE);
            name_groupe.setText(item.getName());
            dateView.setText(new fonctionDate(activity).convertMilisecond(item.getDate(), false));

            showAvatar(image_user, getUserService(item.getIdUser()));
            image_user.setOnClickListener(v -> actions.openAuthorSheet(v, item.getIdUser(), item));

            final ArrayList<String> itemTags = item.getTags();
            final boolean hasTags = itemTags != null && !itemTags.isEmpty();
            tagsAdapter.setAll(hasTags ? itemTags : null);
            Views.setVisible(tags, hasTags);

            if (followed) bindFollowed(item);
        }

        /**
         * Ce que seule la ligne d'un groupe suivi fait : ouvrir le groupe, le purger, le quitter.
         */
        private void bindFollowed(@NonNull modelGroup item) {
            cardViewGroup.setOnClickListener(v -> actions.open(item));
            purge.setOnClickListener(v -> actions.purge(item));
            // la ligne se retire par l'identifiant du groupe : sa position a pu changer depuis le clic
            remove.setOnClickListener(v -> actions.leave(item, () -> removeById(item.getIdGroup())));
        }
    }

}
