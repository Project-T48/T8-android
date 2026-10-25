package com.project_t48.t8.adapter;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;
import static com.project_t48.t8.model.modelCommonWs.getImageUser;
import static com.project_t48.t8.model.modelCommonWs.getKnownUser;
import static com.project_t48.t8.model.modelCommonWs.getUserService;
import static com.project_t48.t8.model.modelCommonWs.isReady;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityPermission;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.appelReseau.callDownloadImageUserWs;
import com.project_t48.t8.fonction.fonctionActionGroupSuivi;
import com.project_t48.t8.fonction.fonctionLoadUsers;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.fonction.fonctionDate;
import com.project_t48.t8.fonction.fonctionDisposeProgressButton;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionProtectedUser;
import com.project_t48.t8.fonction.fonctionRounted;
import com.project_t48.t8.fonction.fonctionSecureDataForSQL;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.interfaces.interfaceActionGroup;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelRequestGroup;
import com.projectt48.T6.model.modelUserExtra;
import com.projectt48.T6.model.modelUserWs;
import com.project_t48.t8.service.serviceGroup;
import com.project_t48.t8.service.serviceStartWebSocket;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Executors;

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

    private final interfaceActionGroup selectGroup;
    private final fonctionSecureDataForSQL.displayError displayError;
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
     * Instantiates a new Adapter group t 8.
     *
     * @param activity     the activity context
     * @param selectGroup  the select group
     * @param displayError the display error
     * @param refName      the ref name
     */
    public adapterGroupT8(Activity activity, interfaceActionGroup selectGroup,
                          fonctionSecureDataForSQL.displayError displayError,
                          enumRefKeyCommon refName) {
        this.refName = refName;
        this.activity = activity;
        this.selectGroup = selectGroup;
        this.displayError = displayError;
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
        if (reported > 0 && !userReadReported) {
            banner.setText(MessageFormat.format("{0} ({1}) {2}",
                    activity.getString(R.string.media_13_circle_read_false_debut), reported,
                    activity.getString(R.string.media_13_circle_read_false_fin)));
            banner.setVisibility(VISIBLE);
        } else {
            banner.setVisibility(GONE);
        }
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
     * Remplace une demande par sa nouvelle version. Les demandes se reconnaissent à leur groupe et à
     * l'utilisateur qui les a faites : l'objet relu des préférences n'est jamais celui de la liste.
     */
    public void updateItemRequest(@NonNull modelRequestGroup requestGroup, modelRequestGroup actualRequest) {
        activity.runOnUiThread(() -> {
            final int index = indexOfRequest(requestGroup);
            if (index >= 0) {
                modelRequestGroupUsers.set(index, actualRequest);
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
        switch (getItemType()) {
            case TYPE_SUIVI:
                return new groupSuiviView(inflater.inflate(R.layout.item_group_suivi, parent, false));
            case TYPE_REQUEST:
                return new requestGroupView(inflater.inflate(R.layout.item_request_private_group, parent, false));
            default:
                return new groupView(inflater.inflate(R.layout.item_group, parent, false));
        }
    }

    /**
     * On bind view holder.
     *
     * @param holder   the holder
     * @param position the position
     */
    public void onBindViewHolder(@NonNull final RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof groupRowHolder) {
            ((groupRowHolder) holder).bind(getItemGroup(position));
        } else {
            ((requestGroupView) holder).createView(getItemRequest(position));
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
     */
    private void addGroups(@Nullable List<modelGroup> incoming, enumRefKeyCommon keyCommon) {
        if (incoming == null || incoming.isEmpty()) return;
        final ArrayList<modelGroup> snapshot = new ArrayList<>(incoming);

        new Thread(() -> {
            final ArrayList<modelGroup> known = new ArrayList<>();
            final ArrayList<modelGroup> unknown = new ArrayList<>();
            final ArrayList<String> idUsers = new ArrayList<>();
            for (modelGroup group : snapshot) {
                if (group == null || group.getIdUser() == null) continue;
                if (getUserService(group.getIdUser()) == null) {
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
        }).start();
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

    public void addRequest(@Nullable ArrayList<modelRequestGroup> requestGroupUsers) {
        if (requestGroupUsers == null || requestGroupUsers.isEmpty()) return;
        final ArrayList<modelRequestGroup> snapshot = new ArrayList<>(requestGroupUsers);

        new Thread(() -> {
            final ArrayList<modelRequestGroup> known = new ArrayList<>();
            final ArrayList<modelRequestGroup> unknown = new ArrayList<>();
            final ArrayList<String> idUsers = new ArrayList<>();
            for (modelRequestGroup request : snapshot) {
                if (request == null || request.getIdUserRequest() == null) continue;
                if (getUserService(request.getIdUserRequest()) == null) {
                    unknown.add(request);
                    if (!idUsers.contains(request.getIdUserRequest())) idUsers.add(request.getIdUserRequest());
                } else {
                    known.add(request);
                }
            }
            if (!known.isEmpty()) activity.runOnUiThread(() -> insertRequests(known, false));
            if (!idUsers.isEmpty()) new fonctionLoadUsers(activity, this, idUsers, unknown).send();
        }).start();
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
     * Remove item.
     *
     * @param actualPosition the actual position
     */
    public void removeItem(int actualPosition) {
        if (actualPosition < 0) return;

        if (getItemType() == TYPE_REQUEST) {
            if (actualPosition < modelRequestGroupUsers.size()) {
                modelRequestGroupUsers.remove(actualPosition);
                notifyItemRemoved(actualPosition);
            }
        } else {
            if (actualPosition < modelGroups.size()) {
                modelGroups.remove(actualPosition);
                notifyItemRemoved(actualPosition);
                refreshReportBanner();
            }
        }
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
     * L'avatar de l'utilisateur, ou rien tant que son profil n'est pas connu.
     */
    private void showAvatar(@NonNull ImageView image, @Nullable modelUserWs user) {
        if (user == null) {
            image.setImageDrawable(null);
            return;
        }
        final Bitmap bitmap = getImageUser(user.getIdUser());
        if (bitmap != null) {
            new fonctionRounted(bitmap, "#7CB342", activity, image);
        } else {
            // la ligne recyclée ne doit pas garder l'avatar du groupe précédent pendant le téléchargement
            image.setImageDrawable(null);
            final ArrayList<modelUserWs> userWs = new ArrayList<>();
            userWs.add(user);
            new callDownloadImageUserWs(activity, fonctionModificationInterface.convertDpToPx(activity, 100),
                    fonctionModificationInterface.convertDpToPx(activity, 100), true, image, this)
                    .executeOrder(Executors.newSingleThreadExecutor(), userWs);
        }
    }

    /**
     * Ouvre la fiche de l'auteur du groupe, quand les deux profils sont connus.
     */
    private void openAuthorSheet(@NonNull View clicked, @Nullable String idAuthor, @Nullable modelGroup group) {
        final modelUserWs me = getKnownUser(fonctionUserPreferences.getIdUserCurrent());
        final modelUserWs author = getKnownUser(idAuthor);
        if (me == null || author == null) return;
        new fonctionT8Dialog(activity).dialogInfoPublic(clicked.getRootView(), me, author, group, null, null);
    }

    /**
     * Les demandes d'adhésion à un groupe privé.
     */
    class requestGroupView extends RecyclerView.ViewHolder {
        @NonNull
        private final fonctionDisposeProgressButton disposeBannedButton;
        @NonNull
        private final fonctionDisposeProgressButton disposeAcceptButton;
        Button accept, banned;
        TextView titleGroup, titleUser, date;
        CardView card;
        ImageView photoUserRequest;

        public requestGroupView(@NonNull View view) {
            super(view);
            card = view.findViewById(R.id.cardViewGroup);
            accept = view.findViewById(R.id.buttonAccept);
            banned = view.findViewById(R.id.buttonBanned);
            titleGroup = view.findViewById(R.id.Title);
            titleUser = view.findViewById(R.id.Connected);
            date = view.findViewById(R.id.Date);
            photoUserRequest = view.findViewById(R.id.PhotoUser);

            disposeBannedButton = new fonctionDisposeProgressButton(activity.getApplicationContext(), banned, ContextCompat.getColor(activity, R.color.color_Green), 10, 8, true);
            disposeAcceptButton = new fonctionDisposeProgressButton(activity.getApplicationContext(), accept, ContextCompat.getColor(activity, R.color.color_Red_Light), 10, 8, true);

            fonctionUserPreferences.ApplyThemeForCardView(card, -1);
            fonctionUserPreferences.ApplyThemeForView(titleGroup, -1);
            fonctionUserPreferences.ApplyThemeForView(titleUser, -1);
            fonctionUserPreferences.ApplyThemeForView(date, -1);
        }

        public void createView(@Nullable modelRequestGroup requestGroup) {
            // le profil du demandeur ou le groupe peuvent manquer : la ligne est alors vide, et non plantée
            final modelUserWs userRequest = requestGroup != null ? getUserService(requestGroup.getIdUserRequest()) : null;
            final modelGroup group = requestGroup != null
                    ? fonctionUserPreferences.getModelGroupByRequest(requestGroup.getIdGroup(), null) : null;
            if (requestGroup == null || userRequest == null || group == null) {
                photoUserRequest.setImageDrawable(null);
                photoUserRequest.setOnClickListener(null);
                titleGroup.setText("");
                titleUser.setText("");
                banned.setVisibility(GONE);
                accept.setVisibility(GONE);
                return;
            }

            showAvatar(photoUserRequest, userRequest);
            // le visiteur est l'utilisateur courant, la cible le demandeur : le même profil des deux côtés
            // ferait afficher la fiche d'un autre comme celle de son propre profil
            photoUserRequest.setOnClickListener(v -> {
                final modelUserWs me = getKnownUser(fonctionUserPreferences.getIdUserCurrent());
                if (me != null) new fonctionT8Dialog(activity).dialogInfoPublic(v.getRootView(), me, userRequest, null, null, null);
            });
            titleGroup.setText("Demande d'apartenance au group " + group.getName());
            titleUser.setText(userRequest.getName());

            // les boutons sont remontrés quand la ligne recyclée redevient celle d'un propriétaire
            final boolean owner = fonctionUserPreferences.getIdUserCurrent().equals(group.getIdUser())
                    && requestGroup.getRefActionGroupSuivi() == enumRefActionGroupSuivi.request;
            banned.setVisibility(owner ? VISIBLE : GONE);
            accept.setVisibility(owner ? VISIBLE : GONE);
            if (owner) {
                banned.setEnabled(true);
                accept.setEnabled(true);
                banned.setText(R.string.BannedUser);
                accept.setText(R.string.AcceptUser);

                // la position se lit au clic : la liste a pu changer depuis la liaison
                banned.setOnClickListener(v -> {
                    disposeBannedButton.right();
                    new fonctionActionGroupSuivi(activity, userRequest.getIdUser(),
                            System.currentTimeMillis(), group, enumRefActionGroupSuivi.banned,
                            null,
                            disposeBannedButton, getBindingAdapterPosition(), adapterGroupT8.this).send();
                });

                accept.setOnClickListener(v -> {
                    disposeAcceptButton.right();
                    new fonctionActionGroupSuivi(activity, userRequest.getIdUser(),
                            System.currentTimeMillis(), group, enumRefActionGroupSuivi.suivi,
                            null,
                            disposeAcceptButton, getBindingAdapterPosition(), adapterGroupT8.this).send();
                });
            }
        }
    }

    /**
     * Ce que les lignes d'un groupe ont en commun, qu'il soit public ou suivi.
     */
    abstract class groupRowHolder extends RecyclerView.ViewHolder {

        private final TextView dateView;
        private final TextView name_groupe;
        private final ImageView image_user;
        final CardView cardViewGroup;
        private final ConstraintLayout background;
        private final RecyclerView tags;
        private final adapterGroupTag tagsAdapter;
        private final TextView infoReportItemGroup;
        private final FrameLayout frameLayout;
        /**
         * Les paramètres de la ligne affichée, remis quand une ligne masquée est réutilisée.
         */
        @Nullable
        private final ViewGroup.LayoutParams shownParams;
        private boolean rowVisible = true;

        groupRowHolder(@NonNull View itemView) {
            super(itemView);
            cardViewGroup = itemView.findViewById(R.id.cardViewGroup);
            background = itemView.findViewById(R.id.layout_group_item);
            image_user = itemView.findViewById(R.id.PhotoUser);
            name_groupe = itemView.findViewById(R.id.Connected);
            dateView = itemView.findViewById(R.id.Date);
            tags = itemView.findViewById(R.id.tags);
            infoReportItemGroup = itemView.findViewById(R.id.infoReportItemGroup);
            frameLayout = itemView.findViewById(R.id.item_group);
            shownParams = itemView.getLayoutParams();

            // le gestionnaire et l'adaptateur des étiquettes ne changent pas d'une liaison à l'autre
            tagsAdapter = new adapterGroupTag();
            tags.setLayoutManager(new LinearLayoutManager(itemView.getContext(), LinearLayoutManager.HORIZONTAL, false));
            tags.setAdapter(tagsAdapter);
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

            fonctionUserPreferences.ApplyThemeForView(infoReportItemGroup, R.color.color_Red_Light);
            if (reported && userReadReported) {
                infoReportItemGroup.setVisibility(VISIBLE);
                infoReportItemGroup.setText(MessageFormat.format("{0}", activity.getString(R.string.media_13_circle_read_true)));
            } else {
                infoReportItemGroup.setVisibility(GONE);
            }

            frameLayout.setVisibility(VISIBLE);
            background.setVisibility(VISIBLE);
            fonctionUserPreferences.ApplyThemeForCardView(cardViewGroup, -1);
            fonctionUserPreferences.ApplyThemeForView(background, -1);
            fonctionUserPreferences.ApplyThemeForView(name_groupe, 1);
            name_groupe.setText(item.getName());
            dateView.setText(new fonctionDate(activity).convertMilisecond(item.getDate(), false));

            showAvatar(image_user, getUserService(item.getIdUser()));
            image_user.setOnClickListener(v -> openAuthorSheet(v, item.getIdUser(), item));

            final ArrayList<String> itemTags = item.getTags();
            final boolean hasTags = itemTags != null && !itemTags.isEmpty();
            tagsAdapter.setAll(hasTags ? itemTags : null);
            tags.setVisibility(hasTags ? VISIBLE : GONE);

            bindSpecific(item);
        }

        void bindSpecific(@NonNull modelGroup item) {
        }
    }

    /**
     * Un groupe des onglets public, protégé et privé.
     */
    class groupView extends groupRowHolder {
        groupView(@NonNull View itemView) {
            super(itemView);
        }
    }

    /**
     * Un groupe suivi.
     */
    class groupSuiviView extends groupRowHolder {

        private final ImageButton purge;
        private final ImageButton remove;
        private final ImageView authorized;

        groupSuiviView(@NonNull View itemView) {
            super(itemView);
            authorized = itemView.findViewById(R.id.Unregistered);
            purge = itemView.findViewById(R.id.ButtonPurge);
            remove = itemView.findViewById(R.id.buttonRemove);
        }

        @Override
        void bindSpecific(@NonNull modelGroup item) {
            authorized.setVisibility(GONE);

            cardViewGroup.setOnClickListener(v -> {
                // le groupe s'ouvre dans une bulle par-dessus les autres applications : sans cette
                // autorisation, le service renonce. On explique à quoi elle sert au lieu de la
                // réclamer dès le démarrage.
                if (!Settings.canDrawOverlays(activity)) {
                    activityPermission.explainOverlay(activity);
                    return;
                }
                if (fonctionProtectedUser.isMyServiceRunning(serviceStartWebSocket.class, T8Context.getAppContext()) && isReady()) {
                    if (!fonctionProtectedUser.isMyServiceRunning(serviceGroup.class, T8Context.getAppContext())) {
                        Intent display = new Intent(T8Context.getAppContext(), serviceGroup.class);
                        T8Context.getAppContext().startService(display);
                    } else {
                        selectGroup.selectGroupSuivi(item.getIdGroup());
                    }
                }
            });

            purge.setOnClickListener(v -> {
                fonctionUserPreferences.purgeGroup(activity, item.getIdGroup());
                fonctionSnackBarService.make(activity, "purge du groupe terminé", Snackbar.LENGTH_LONG).show();
            });
            // la position se lit au clic : la liste a pu changer depuis la liaison
            remove.setOnClickListener(v -> new fonctionT8Dialog(activity).PopupGroupFirstAction(item,
                    adapterGroupT8.this, getBindingAdapterPosition(), displayError));
        }
    }

}
