package com.project_t48.t8.adapter;

import static android.view.View.GONE;
import static com.project_t48.t8.fonction.fonctionCallHandlerSecure.runOnUiThread;
import static com.project_t48.t8.model.modelCommonWs.getImageUser;
import static com.project_t48.t8.model.modelCommonWs.getUserService;
import static com.project_t48.t8.model.modelCommonWs.isReady;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Environment;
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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.appelReseau.callDownloadImageUserWs;
import com.project_t48.t8.fonction.fonctionActionGroupSuivi;
import com.project_t48.t8.fonction.fonctionLoadUsers;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.fonction.fonctionCompilCircleRule;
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
import com.projectt48.T6.model.modelUserWs;
import com.project_t48.t8.service.serviceGroup;
import com.project_t48.t8.service.serviceStartWebSocket;

import java.io.File;
import java.sql.Timestamp;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.Executors;

/**
 * The type Adapter group t 8.
 */
public class adapterGroupT8 extends RecyclerView.Adapter implements fonctionSecureDataForSQL.CancelForProtected,
        fonctionLoadUsers.listener, fonctionSecureDataForSQL.displayError {
    /**
     * The constant ViewGroup.
     */
    private static final int ViewGroup = 1, /**
     * The View group suivi.
     */
    ViewGroupSuivi = 0, ViewRequestGroupUser = 2;
    /**
     * The constant iReported.
     */
    private static int iReported = 0, /**
     * The J reported.
     */
    jReported = 0;
    /**
     * The Select group.
     */
    private final interfaceActionGroup selectGroup;
    /**
     * The Display error.
     */
    private final fonctionSecureDataForSQL.displayError displayError;
    /**
     * The Context.
     */
    private final Activity activity;
    /**
     * The Circle user.
     */
    private final String CircleUser;
    /**
     * The Map id position.
     */
    private final java.util.Map<String, Integer> mapIdPosition = java.util.Collections.synchronizedMap(new HashMap<>());
    /**
     * The User read reported.
     */
    private final boolean userReadReported;
    /**
     * The Info report group.
     */
    private final TextView infoReportGroup;
/**
 * The Recycler view.
 */
    /**
     * The Ref name.
     */
    private final enumRefKeyCommon refName;
    /**
     * The Model groups.
     */
    @NonNull
    private final ArrayList<modelGroup> modelGroups;
    @NonNull
    private final ArrayList<modelRequestGroup> modelRequestGroupUsers;
    /**
     * The View.
     */
    private View view;
/**
 * The Alert dialog.
 */
    /**
     * Instantiates a new Adapter group t 8.
     *
     * @param activity        the activity context
     * @param selectGroup     the select group
     * @param displayError    the display error
     * @param infoReportGroup the info report group
     * @param refName         the ref name
     */
    public adapterGroupT8(Activity activity, interfaceActionGroup selectGroup,
                          fonctionSecureDataForSQL.displayError displayError,
                          TextView infoReportGroup, enumRefKeyCommon refName) {
        this.infoReportGroup = infoReportGroup;
        this.refName = refName;
        this.activity = activity;
        this.selectGroup = selectGroup;
        this.displayError = displayError;
        this.modelGroups = new ArrayList<>();
        this.modelRequestGroupUsers = new ArrayList<>();
        // sans cercle connu (liste vide, profil pas encore arrivé) il n'y a pas d'identifiant à garder
        final com.projectt48.T6.model.modelCircle actualCircle =
                new fonctionCompilCircleRule(fonctionUserPreferences.getIdUserCurrent(), null).getActualCircle();
        this.CircleUser = actualCircle != null ? actualCircle.getIdCircle() : null;
        final com.projectt48.T6.model.modelUserExtra userExtra =
                fonctionUserPreferences.getUsersExtra(fonctionUserPreferences.getIdUserCurrent());
        this.userReadReported = userExtra != null && userExtra.isRead13Circle();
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
        if (list.size() > 0) {
            return list.get(position);
        } else return null;
    }

    public void updateItemRequest(@NonNull modelRequestGroup requestGroup, modelRequestGroup actualRequest) {
        List<modelRequestGroup> list = this.modelRequestGroupUsers;
        for (int i = 0; i < list.size(); i++) {
            if (requestGroup.equals(list.get(i))) {
                list.set(i, actualRequest);
                int finalI = i;
                activity.runOnUiThread(() -> notifyItemChanged(finalI));
                break;
            }
        }

    }

    /**
     * Gets item type.
     *
     * @return the item type
     */

    public int getItemType() {
        if (refName.equals(enumRefKeyCommon.Suivi)) return ViewGroupSuivi;
        else if (refName.equals(enumRefKeyCommon.RequestPrivateGroup)) return ViewRequestGroupUser;
        else return ViewGroup;
    }

    public void updateItem(@NonNull modelGroup group) {
        for (int i = 0; i < modelGroups.size(); i++) {
            if (group.getIdGroup().equals(modelGroups.get(i).getIdGroup())) {
                modelGroups.set(i, group);
                int finalI = i;
                activity.runOnUiThread(() -> notifyItemChanged(finalI));
                break;
            }
        }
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

        switch (getItemType()) {
            case ViewGroupSuivi:
                view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_group_suivi, parent, false);
                return new groupSuiviView(view);
            case ViewRequestGroupUser:
                view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_request_private_group, parent, false);
                return new requestGroupView(view);
            default:
                view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_group, parent, false);
                return new groupView(view);
        }
    }

    /**
     * On bind view holder.
     *
     * @param holder   the holder
     * @param position the position
     */
    public void onBindViewHolder(@NonNull final RecyclerView.ViewHolder holder, int position) {

        switch (getItemType()) {
            case ViewGroup -> {
                modelGroup item = getItemGroup(position);
                if (item != null) {
                    mapIdPosition.put(item.getIdGroup(), position);
                    ((groupView) holder).customView(activity, item, position, selectGroup, displayError, CircleUser, this);
                    if (item.isReported()) {
                        iReported++;
                        if (!infoReportGroup.isShown()) infoReportGroup.setVisibility(View.VISIBLE);
                        if (!userReadReported) {
                            infoReportGroup.setVisibility(View.VISIBLE);
                            infoReportGroup.setText(MessageFormat.format("{0} ({1}) {2}", activity.getString(R.string.media_13_circle_read_false_debut), iReported, activity.getString(R.string.media_13_circle_read_false_fin)));
                            ((groupView) holder).setVisibility(false);
                        } else {
                            ((groupView) holder).infoReportItemGroup.setVisibility(View.VISIBLE);
                            ((groupView) holder).infoReportItemGroup.setText(MessageFormat.format("{0}", activity.getString(R.string.media_13_circle_read_true)));
                        }
                    } else {
                        infoReportGroup.setVisibility(GONE);
                        ((groupView) holder).infoReportItemGroup.setVisibility(GONE);
                    }
                } else {
                    ((groupView) holder).setVisibility(false);
                }
            }
            case ViewGroupSuivi -> {
                modelGroup itemSuivi = getItemGroup(position);
                if (itemSuivi != null) {
                    if (itemSuivi.isReported()) {
                        jReported++;
                        if (!infoReportGroup.isShown()) infoReportGroup.setVisibility(View.VISIBLE);
                        if (!userReadReported) {
                            infoReportGroup.setText(MessageFormat.format("{0} ({1}) {2}", activity.getString(R.string.media_13_circle_read_false_debut), jReported, activity.getString(R.string.media_13_circle_read_false_fin)));
                            ((groupSuiviView) holder).frameLayout.setVisibility(GONE);
                        } else {
                            ((groupSuiviView) holder).infoReportItemGroup.setVisibility(View.VISIBLE);
                            ((groupSuiviView) holder).infoReportItemGroup.setText(MessageFormat.format("{0}", activity.getString(R.string.media_13_circle_read_true)));
                        }
                    } else {
                        infoReportGroup.setVisibility(GONE);
                        ((groupSuiviView) holder).infoReportItemGroup.setVisibility(GONE);
                    }
                    mapIdPosition.put(itemSuivi.getIdGroup(), position);
                    ((groupSuiviView) holder).customView(activity, itemSuivi, position, selectGroup, displayError, this);
                } else {
                    ((groupSuiviView) holder).setVisibility(false);
                    removeItem(position);
                }
            }
            case ViewRequestGroupUser -> {
                modelRequestGroup itemRequest = getItemRequest(position);
                ((requestGroupView) holder).createView(itemRequest, position);
            }
        }
    }

    /**
     * Add group.
     *
     * @param group     the group
     * @param keyCommon the key common
     */
    public void addGroup(@Nullable modelGroup group, enumRefKeyCommon keyCommon) {
        new Thread(() -> {
            if (group != null) {
                if (getUserService(group.getIdUser()) == null) {
                    ArrayList<modelGroup> groups = new ArrayList();
                    groups.add(group);
                    ArrayList<String> idUserArrayList = new ArrayList<>();

                    idUserArrayList.add(group.getIdUser());

                    new fonctionLoadUsers(activity, this, idUserArrayList, keyCommon, groups).send();

                } else {
                    activity.runOnUiThread(() -> {
                        modelGroups.add(group);
                        notifyItemInserted(modelGroups.size() - 1);
                    });
                }
            }
        }).start();
    }

    public void addRequest(@Nullable modelRequestGroup requestGroupUser) {
        new Thread(() -> {

            if (requestGroupUser != null) {
                if (getUserService(requestGroupUser.getIdUserRequest()) == null) {
                    ArrayList<modelRequestGroup> groups = new ArrayList();
                    groups.add(requestGroupUser);
                    ArrayList<String> idUserArrayList = new ArrayList<>();

                    idUserArrayList.add(requestGroupUser.getIdUserRequest());

                    new fonctionLoadUsers(activity, this, idUserArrayList, groups).send();

                } else {
                    activity.runOnUiThread(() -> {
                        modelRequestGroupUsers.add(requestGroupUser);
                        notifyItemInserted(modelRequestGroupUsers.size() - 1);
                    });
                }
            }
        }).start();
    }

    public void addRequest(@Nullable ArrayList<modelRequestGroup> requestGroupUsers) {
        ArrayList<modelRequestGroup> groupUserArrayList = new ArrayList<>();
        ArrayList<String> idUserArrayList = new ArrayList<>();
        new Thread(() -> {
            if (requestGroupUsers != null && !requestGroupUsers.isEmpty()) {
                for (modelRequestGroup requestGroupUser : requestGroupUsers) {
                    if (requestGroupUser != null && !modelRequestGroupUsers.contains(requestGroupUser)) {
                        if (getUserService(requestGroupUser.getIdUserRequest()) == null) {
                            groupUserArrayList.add(requestGroupUser);
                            if (!idUserArrayList.contains(requestGroupUser.getIdUserRequest())) {
                                idUserArrayList.add(requestGroupUser.getIdUserRequest());
                            }
                        } else {
                            modelRequestGroupUsers.add(requestGroupUser);
                        }
                    }
                }
                runOnUiThread(() -> notifyItemInserted(modelRequestGroupUsers.size() - 1));
                if (!idUserArrayList.isEmpty()) {                    new fonctionLoadUsers(activity, this, idUserArrayList, groupUserArrayList).send();

                }

            }
        }).start();
    }

    /**
     * Add group.
     *
     * @param temposModelGroups the tempos model groups
     */
    public void addGroup(@Nullable ArrayList<modelGroup> temposModelGroups) {

        ArrayList<modelGroup> groupNoRegistered = new ArrayList<>();
        ArrayList<String> idUserArrayList = new ArrayList<>();
        new Thread(() -> {
            if (temposModelGroups != null && !temposModelGroups.isEmpty()) {
                for (modelGroup group : temposModelGroups) {
                    if (group != null && !modelGroups.contains(group)) {
                        if (getUserService(group.getIdUser()) == null) {
                            groupNoRegistered.add(group);
                            if (!idUserArrayList.contains(group.getIdUser())) {
                                idUserArrayList.add(group.getIdUser());
                            }
                        } else {
                            modelGroups.add(group);
                            runOnUiThread(() -> notifyItemInserted(modelGroups.size() - 1));
                        }

                    }
                }
                if (!idUserArrayList.isEmpty()) {                    new fonctionLoadUsers(activity, this, idUserArrayList, refName, groupNoRegistered).send();

                }

            }
        }).start();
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
     * Gets item position by id.
     *
     * @param id the id
     * @return the item position by id
     */
    public int getItemPositionById(String id) {
        // -1 quand le groupe n'a pas (encore) de ligne : la table rendait un Integer nul, dont le
        // déballage levait une exception, et 0 est une position valide
        final Integer position = id != null ? mapIdPosition.get(id) : null;
        return position != null ? position : -1;
    }

    /**
     * Gets item count.
     *
     * @return the item count
     */
    @Override
    public int getItemCount() {
        if (getItemType() == ViewRequestGroupUser) {
            return Math.max(modelRequestGroupUsers.size(), 0);
        } else {
            return Math.max(modelGroups.size(), 0);
        }

    }

    /**
     * Cancel.
     */
    @Override
    public void cancelProtect() {

    }

    /**
     * Remove item.
     *
     * @param actualPosition the actual position
     */
    public void removeItem(int actualPosition) {

        if (getItemType() == ViewRequestGroupUser) {
            if (actualPosition < modelRequestGroupUsers.size()) {
                modelRequestGroupUsers.remove(actualPosition);
                notifyItemRemoved(actualPosition);
                // le second argument est un nombre d'éléments, pas une position de fin : passer la
                // taille entière annonçait des changements au-delà de la liste
                notifyItemRangeChanged(actualPosition, modelRequestGroupUsers.size() - actualPosition);
            }
        } else {
            if (actualPosition < modelGroups.size()) {
                modelGroups.remove(actualPosition);
                notifyItemRemoved(actualPosition);
                notifyItemRangeChanged(actualPosition, modelGroups.size() - actualPosition);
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
    public void FinishedUserForGroup(String idGroup, enumRefKeyCommon keyCommon, @NonNull ArrayList<modelGroup> groups) {

        activity.runOnUiThread(() -> {
            modelGroups.addAll(0, groups);
            // les groupes sont insérés en tête, et la liste s'allonge : c'est une insertion, que
            // notifyItemRangeChanged ne déclare pas. RecyclerView gardait donc un compte périmé.
            notifyItemRangeInserted(0, groups.size());
        });
    }

    @Override
    public void FinishedUserForRequestGroup(@NonNull ArrayList<modelRequestGroup> requestGroupUsers) {
        activity.runOnUiThread(() -> {
            modelRequestGroupUsers.addAll(0, requestGroupUsers);
            notifyItemRangeInserted(0, requestGroupUsers.size());
        });

    }

    /**
     * Display error.
     *
     * @param message    the message
     * @param reload     the reload
     * @param contactDev the contact dev
     */
    @Override
    public void DisplayError(String message) {

    }

    /**
     * The type Group view.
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

            disposeBannedButton = new fonctionDisposeProgressButton(activity.getApplicationContext(), banned, activity.getResources().getColor(R.color.color_Green), 10, 8, true);
            disposeAcceptButton = new fonctionDisposeProgressButton(activity.getApplicationContext(), accept, activity.getResources().getColor(R.color.color_Red_Light), 10, 8, true);

            fonctionUserPreferences.ApplyThemeForCardView(card, -1);
            fonctionUserPreferences.ApplyThemeForView(titleGroup, -1);
            fonctionUserPreferences.ApplyThemeForView(titleUser, -1);
            fonctionUserPreferences.ApplyThemeForView(date, -1);
        }

        public void createView(@NonNull modelRequestGroup requestGroup, int position) {
            // request user
            modelUserWs userRequest = getUserService(requestGroup.getIdUserRequest());

            Bitmap photoUserBitmap = getImageUser(userRequest.getIdUser());

            if (photoUserBitmap != null) {
                new fonctionRounted(photoUserBitmap, "#7CB342", activity, photoUserRequest);
            } else {
                ArrayList<modelUserWs> userWs = new ArrayList<modelUserWs>();
                userWs.add(userRequest);
                new callDownloadImageUserWs(activity, fonctionModificationInterface.convertDpToPx(activity, 100), fonctionModificationInterface.convertDpToPx(activity, 100), true, photoUserRequest, adapterGroupT8.this).executeOrder(Executors.newSingleThreadExecutor(), userWs);
            }

            photoUserRequest.setOnClickListener(v -> new fonctionT8Dialog(activity).dialogInfoPublic(view, userRequest, userRequest, null, null, null));
            enumRefActionGroupSuivi refActionGroupSuivi = requestGroup.getRefActionGroupSuivi();
            modelGroup group = fonctionUserPreferences.getModelGroupByRequest(requestGroup.getIdGroup(), null);
            titleGroup.setText("Demande d'apartenance au group " + group.getName());
            titleUser.setText(userRequest.getName());

            if (fonctionUserPreferences.getIdUserCurrent().equals(group.getIdUser())
                    && refActionGroupSuivi.equals(enumRefActionGroupSuivi.request)) {
                banned.setText(R.string.BannedUser);
                accept.setText(R.string.AcceptUser);

                banned.setOnClickListener(v -> {
                    disposeBannedButton.right();
                    new fonctionActionGroupSuivi(activity, userRequest.getIdUser(),
                            new Timestamp(System.currentTimeMillis()).getTime(), group, enumRefActionGroupSuivi.banned,
                            null,
                            disposeBannedButton, position, adapterGroupT8.this).send();
                });

                accept.setOnClickListener(v -> {
                    disposeAcceptButton.right();
                    new fonctionActionGroupSuivi(activity, userRequest.getIdUser(),
                            new Timestamp(System.currentTimeMillis()).getTime(), group, enumRefActionGroupSuivi.suivi,
                            null,
                            disposeAcceptButton, position, adapterGroupT8.this).send();
                });
            } else {
                banned.setVisibility(View.GONE);
                accept.setVisibility(GONE);
            }
        }
    }

    class groupView extends RecyclerView.ViewHolder {

        /**
         * The Date view.
         */
        private final TextView dateView;
        /**
         * The Name groupe.
         */
        private final TextView name_groupe;
        /**
         * The Image user.
         */
        private final ImageView image_user;
        /**
         * The Card view group.
         */
        private final CardView cardViewGroup;
        /**
         * The Background.
         */
        private final ConstraintLayout background;
        /**
         * The Tags.
         */
        private final RecyclerView tags;
        /**
         * The Info report item group.
         */
        private final TextView infoReportItemGroup;
        /**
         * The Frame layout.
         */
        private final FrameLayout frameLayout;
        /**
         * The Id user.
         */
        String idUser;

        /**
         * Instantiates a new Group view.
         *
         * @param itemView the item view
         */
        groupView(@NonNull View itemView) {
            super(itemView);
            cardViewGroup = itemView.findViewById(R.id.cardViewGroup);
            background = itemView.findViewById(R.id.layout_group_item);
            image_user = itemView.findViewById(R.id.PhotoUser);
            name_groupe = itemView.findViewById(R.id.Connected);
            dateView = itemView.findViewById(R.id.Date);
            tags = itemView.findViewById(R.id.tags);
            infoReportItemGroup = itemView.findViewById(R.id.infoReportItemGroup);
            frameLayout = itemView.findViewById(R.id.item_group);
        }

        /**
         * Sets visibility.
         *
         * @param isVisible the is visible
         */
        public void setVisibility(boolean isVisible) {
            if (isVisible) {
                itemView.setLayoutParams(new RecyclerView.LayoutParams(RecyclerView.LayoutParams.WRAP_CONTENT, RecyclerView.LayoutParams.MATCH_PARENT));
                itemView.setVisibility(View.VISIBLE);
            } else {
                itemView.setVisibility(View.GONE);
                itemView.setLayoutParams(new RecyclerView.LayoutParams(0, 0));
            }
        }

        /**
         * Custom view.
         *
         * @param context        the context
         * @param item           the item
         * @param position       the position
         * @param selectGroup    the select group
         * @param displayError   the display error
         * @param CircleUser     the circle user
         * @param adapterGroupT8 the adapter group t 8
         */
        public void customView(@NonNull Context context, @Nullable modelGroup item, int position, interfaceActionGroup selectGroup, fonctionSecureDataForSQL.displayError displayError, String CircleUser, adapterGroupT8 adapterGroupT8) {
            fonctionUserPreferences.ApplyThemeForView(infoReportItemGroup, R.color.color_Red_Light);

            idUser = fonctionUserPreferences.getIdUserCurrent();
            if (item != null) {
                // on verifie que le group n'appartient pas a l'use

                modelUserWs userService = getUserService(item.getIdUser());
                modelUserWs userZero = getUserService(idUser);
                Bitmap photoUserBitmap = getImageUser(userService.getIdUser());
                if (photoUserBitmap != null) {
                    new fonctionRounted(photoUserBitmap, "#7CB342", context, image_user);
                } else {
                    ArrayList<modelUserWs> userWs = new ArrayList<modelUserWs>();
                    userWs.add(userService);
                    new callDownloadImageUserWs(context, fonctionModificationInterface.convertDpToPx(context, 100), fonctionModificationInterface.convertDpToPx(context, 100), true, image_user, adapterGroupT8.this).executeOrder(Executors.newSingleThreadExecutor(), userWs);

                }
                frameLayout.setVisibility(View.VISIBLE);

                fonctionUserPreferences.ApplyThemeForCardView(cardViewGroup, -1);
                image_user.setOnClickListener(v -> new fonctionT8Dialog(context).dialogInfoPublic(view, userZero, userService, item, null, null));
            }
            String date = new fonctionDate(context).convertMilisecond(item.getDate(), false);
            background.setVisibility(View.VISIBLE);
            fonctionUserPreferences.ApplyThemeForView(background, -1);
            fonctionUserPreferences.ApplyThemeForView(name_groupe, 1);
            name_groupe.setText(item.getName());
            dateView.setText(date);

            if (item.getTags() != null && !item.getTags().isEmpty()) {
                adapterGroupTag groupTag = new adapterGroupTag(activity);
                tags.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false));
                tags.setAdapter(groupTag);
                groupTag.addAll(item.getTags());
            } else tags.setVisibility(GONE);
        }

    }

    /**
     * The type Group suivi view.
     */
    class groupSuiviView extends RecyclerView.ViewHolder {

        /**
         * The Date view.
         */
        private final TextView dateView;
        /**
         * The Name groupe.
         */
        private final TextView name_groupe;
        /**
         * The Purge.
         */
        private final ImageButton purge;
        /**
         * The Remove.
         */
        private final ImageButton remove;
        /**
         * The Image user.
         */
        private final ImageView image_user;
        /**
         * The Card view group.
         */
        private final CardView cardViewGroup;
        /**
         * The Authorized.
         */
        private final ImageView authorized;
        /**
         * The Background.
         */
        private final ConstraintLayout background;
        /**
         * The Tags.
         */
        private final RecyclerView tags;
        /**
         * The Info report item group.
         */
        private final TextView infoReportItemGroup;
        /**
         * The Frame layout.
         */
        private final FrameLayout frameLayout;
        /**
         * The Id user.
         */
        String idUser;

        /**
         * Instantiates a new Group suivi view.
         *
         * @param itemView the item view
         */
        groupSuiviView(@NonNull View itemView) {
            super(itemView);
            cardViewGroup = itemView.findViewById(R.id.cardViewGroup);
            background = itemView.findViewById(R.id.layout_group_item);
            image_user = itemView.findViewById(R.id.PhotoUser);
            name_groupe = itemView.findViewById(R.id.Connected);
            dateView = itemView.findViewById(R.id.Date);
            authorized = itemView.findViewById(R.id.Unregistered);
            purge = itemView.findViewById(R.id.ButtonPurge);
            remove = itemView.findViewById(R.id.buttonRemove);
            tags = itemView.findViewById(R.id.tags);
            infoReportItemGroup = itemView.findViewById(R.id.infoReportItemGroup);
            frameLayout = itemView.findViewById(R.id.item_group);

        }

        /**
         * Sets visibility.
         *
         * @param isVisible the is visible
         */
        public void setVisibility(boolean isVisible) {
            if (isVisible) {
                itemView.setLayoutParams(new RecyclerView.LayoutParams(RecyclerView.LayoutParams.WRAP_CONTENT, RecyclerView.LayoutParams.MATCH_PARENT));
                itemView.setVisibility(View.VISIBLE);
            } else {
                itemView.setVisibility(View.GONE);
                itemView.setLayoutParams(new RecyclerView.LayoutParams(0, 0));
            }
        }

        /**
         * Custom view.
         *
         * @param context        the context
         * @param item           the item
         * @param position       the position
         * @param selectGroup    the select group
         * @param displayError   the display error
         * @param adapterGroupT8 the adapter group t 8
         */
        public void customView(@NonNull Context context, @NonNull modelGroup item, int position, @NonNull interfaceActionGroup selectGroup, fonctionSecureDataForSQL.displayError displayError, adapterGroupT8 adapterGroupT8) {

            fonctionUserPreferences.ApplyThemeForView(infoReportItemGroup, R.color.color_Red_Light);
            idUser = fonctionUserPreferences.getIdUserCurrent();
            modelUserWs userService = getUserService(item.getIdUser());
            modelUserWs userZero = getUserService(idUser);
            if (userService != null && userZero != null) {
                authorized.setVisibility(GONE);
                frameLayout.setVisibility(GONE);

                Bitmap photoUserBitmap = getImageUser(userService.getIdUser());

                if (photoUserBitmap != null) {
                    new fonctionRounted(photoUserBitmap, "#7CB342", context, image_user);
                } else {
                    ArrayList<modelUserWs> userWs = new ArrayList<modelUserWs>();
                    userWs.add(userService);
                    new callDownloadImageUserWs(context, fonctionModificationInterface.convertDpToPx(context, 100), fonctionModificationInterface.convertDpToPx(context, 100), true, image_user, adapterGroupT8.this).executeOrder(Executors.newSingleThreadExecutor(), userWs);
                }
                frameLayout.setVisibility(View.VISIBLE);
                fonctionUserPreferences.ApplyThemeForCardView(cardViewGroup, -1);

                cardViewGroup.setOnClickListener(v -> {
                    if (fonctionProtectedUser.isMyServiceRunning(serviceStartWebSocket.class, T8Context.getAppContext()) && isReady()) {
                        if (!fonctionProtectedUser.isMyServiceRunning(serviceGroup.class, T8Context.getAppContext())) {
                            Intent display = new Intent(T8Context.getAppContext(), serviceGroup.class);
                            T8Context.getAppContext().startService(display);
                        } else {
                            selectGroup.selectGroupSuivi(item.getIdGroup());
                        }
                    }
                });

                image_user.setOnClickListener(v -> new fonctionT8Dialog(context).dialogInfoPublic(view.getRootView(), userZero, userService, item, null, null));

                purge.setOnClickListener(v -> {
                    fonctionUserPreferences.purgeGroup(context, item.getIdGroup());
                    fonctionSnackBarService.make(context, "purge du groupe terminé", Snackbar.LENGTH_LONG).show();
                });
                remove.setOnClickListener(v1 -> new fonctionT8Dialog(context).PopupGroupFirstAction(item, adapterGroupT8, position, displayError));
                String date = new fonctionDate(context).convertMilisecond(item.getDate(), false);
                background.setVisibility(View.VISIBLE);
                fonctionUserPreferences.ApplyThemeForView(background, -1);
                fonctionUserPreferences.ApplyThemeForView(name_groupe, 1);
                name_groupe.setText(item.getName());
                dateView.setText(date);
                if (item.getTags() != null && !item.getTags().isEmpty()) {
                    adapterGroupTag groupTag = new adapterGroupTag(activity);
                    tags.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false));
                    tags.setAdapter(groupTag);
                    groupTag.addAll(item.getTags());
                } else tags.setVisibility(GONE);

            }

        }
    }

}
