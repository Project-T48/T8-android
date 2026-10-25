package com.project_t48.t8.adapter;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;
import static com.project_t48.t8.model.modelCommonWs.getMapMessageGroups;
import static com.project_t48.t8.model.modelCommonWs.isReady;
import static com.project_t48.t8.model.modelCommonWs.isUserReported24h;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.fonction.fonctionActionGroupSuivi;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.projectt48.T6.enums.enumTypeGroup;
import com.projectt48.T6.enums.enumWs;
import com.project_t48.t8.fonction.fonctionCompilCircleRule;
import com.project_t48.t8.fonction.fonctionDisposeProgressButton;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.model.modelCircle;
import com.projectt48.T6.model.modelExtraGroupMessage;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;
import com.project_t48.t8.model.modelPublicInfo;
import com.projectt48.T6.model.modelUpdateMessage;
import com.projectt48.T6.model.modelUserExtra;
import com.project_t48.t8.webSocket.webSocketHiF;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Date;

public class adapterViewPagerInfoPublic extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private final Context context;
    private final ArrayList<modelPublicInfo> infos;
    /**
     * L'écouteur des actions sur le message. Il était statique : le dernier dialogue ouvert le
     * remplaçait, et il survivait à la fermeture du dialogue en retenant le chat.
     */
    @Nullable
    private final fonctionT8Dialog.ListenerActionButtonChat listenerActionButtonChat;

    public adapterViewPagerInfoPublic(Context context, ArrayList<modelPublicInfo> infos, @Nullable fonctionT8Dialog.ListenerActionButtonChat listenerActionButtonChat) {

        this.context = context;
        this.infos = infos;
        this.listenerActionButtonChat = listenerActionButtonChat;
    }

    @Override
    public int getItemViewType(int position) {
        return infos.get(position).getType();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view;

        switch (viewType) {
            case modelPublicInfo.User:
                view = LayoutInflater.from(context).inflate(R.layout.item_public_user, parent, false);
                return new itemUser(view, context, getInfos(modelPublicInfo.User));
            case modelPublicInfo.Group:
                view = LayoutInflater.from(context).inflate(R.layout.item_public_group, parent, false);
                return new itemGroup(view, context, getInfos(modelPublicInfo.Group));
            case modelPublicInfo.UserGroup:
                view = LayoutInflater.from(context).inflate(R.layout.fragment_group_list, parent, false);
                return new itemUserGroup(view, context, getInfos(modelPublicInfo.UserGroup));
            case modelPublicInfo.Message:
                view = LayoutInflater.from(context).inflate(R.layout.item_public_message, parent, false);
                return new itemMessage(view, context, getInfos(modelPublicInfo.Message), listenerActionButtonChat);
            default:
                // un onCreateViewHolder ne rend jamais null : RecyclerView lève sinon une erreur sans cause
                throw new IllegalArgumentException("viewType " + viewType);
        }

    }

    @Nullable
    public modelPublicInfo getInfos(int Type) {
        modelPublicInfo publicInfo = null;
        for (modelPublicInfo info : infos) {
            if (info.getType() == Type) {
                publicInfo = info;
                break;
            }
        }

        return publicInfo;
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {

        switch (getItemViewType(position)) {
            case modelPublicInfo.User:
                ((itemUser) holder).createView();
                break;
            case modelPublicInfo.Group:
                ((itemGroup) holder).createView(position);
                break;
            case modelPublicInfo.UserGroup:
                ((itemUserGroup) holder).createView();
                break;
            case modelPublicInfo.Message:
                ((itemMessage) holder).createView();
                break;
            default:
        }
    }

    @Override
    public int getItemCount() {
        return infos.size();
    }

    /**
     * Un bouton inerte avec son libellé : {@code setEnabled(false)} suffit à le rendre inerte.
     */
    private static void disable(@NonNull Button button, @StringRes int text) {
        button.setText(text);
        button.setEnabled(false);
    }

    private static void enable(@NonNull Button button, @StringRes int text) {
        button.setText(text);
        button.setEnabled(true);
    }

    private static class itemUser extends RecyclerView.ViewHolder {
        private final Context context;
        private final TextView titleUser;
        private final TextView cercleUser;
        private final TextView nbMessageUser;
        private final TextView signatureUser;
        private final Button signalUser;
        private final modelPublicInfo info;
        private final String circleName;

        public itemUser(@NonNull View view, Context context, @NonNull modelPublicInfo info) {
            super(view);
            this.context = context;
            this.info = info;

            // un utilisateur sans cercle connu n'a pas de nom de cercle
            final modelCircle circle = new fonctionCompilCircleRule(info.getUserInfo().getIdUser(), null).getActualCircle();
            circleName = circle != null ? circle.getName() : "—";

            titleUser = view.findViewById(R.id.titleInfoUser);
            cercleUser = view.findViewById(R.id.CercleUser);
            nbMessageUser = view.findViewById(R.id.nbMessageUser);
            signatureUser = view.findViewById(R.id.SignatureUser);
            signalUser = view.findViewById(R.id.button_signal_user);

            fonctionUserPreferences.ApplyThemeForView(signatureUser, -1);
            fonctionUserPreferences.ApplyThemeForView(nbMessageUser, -1);
            fonctionUserPreferences.ApplyThemeForView(cercleUser, -1);
            fonctionUserPreferences.ApplyThemeForView(view.findViewById(R.id.layoutUserPublic), -1);
            fonctionUserPreferences.ApplyThemeForView(titleUser, -1);

        }

        public void createView() {

            titleUser.setText(info.getUserInfo().getName());
            cercleUser.setText(String.format("%s\n%s", context.getResources().getTextArray(R.array.value_group_descriptif)[0], circleName));
            nbMessageUser.setText(String.format(Locale.getDefault(), "%s %d %s", context.getResources().getTextArray(R.array.value_group_descriptif)[3], info.getUserInfo().getNbMessageDay(), context.getResources().getTextArray(R.array.value_group_descriptif)[4]));
            signatureUser.setText(String.format("%s\n%s", info.getUserInfo().getSignature(), context.getResources().getTextArray(R.array.value_group_descriptif)[1]));

            // on ne se signale pas soi-même : la cible de la fiche est comparée au visiteur, et non à elle-même
            if (info.getUserInfo().getIdUser().equals(info.getUserWs().getIdUser())) {
                disable(signalUser, R.string.report_user_disabled_autor);
                signalUser.setVisibility(GONE);
            } else {
                signalUser.setVisibility(VISIBLE);
                if (isUserReported24h(info.getUserInfo().getIdUser())) {
                    disable(signalUser, R.string.report_user_disabled_true_request);
                } else {
                    enable(signalUser, R.string.report_user_enable);
                    signalUser.setOnClickListener(v -> {
                        new fonctionT8Dialog(context, null).actionReport(info);
                        // l'utilisateur est signalé : le bouton ne peut plus resservir
                        disable(signalUser, R.string.report_user_disabled_true_request);
                    });
                }
            }

        }
    }

    private static class itemGroup extends RecyclerView.ViewHolder {
        private final Context context;
        private final modelPublicInfo info;
        private final TextView titleGroup;
        private final TextView descriptifGroup, isReported, nbMessage, nbUser, idGroup, date, status;
        private final RecyclerView tagGroup;
        private final adapterGroupTag groupTag;
        private final Button signalGroup, inviteGroup, requestGroup;
        private final ImageButton favGroup;
        @NonNull
        private final fonctionDisposeProgressButton disposeProgressButton;
        @NonNull
        private final fonctionDisposeProgressButton disposeInviteButton;

        public itemGroup(@NonNull View view, @NonNull Context context, modelPublicInfo info) {
            super(view);
            this.context = context;
            this.info = info;

            titleGroup = view.findViewById(R.id.TitleInfoGroup);
            descriptifGroup = view.findViewById(R.id.DescriptifInfoGroupUser);
            signalGroup = view.findViewById(R.id.button_signal_group);
            favGroup = view.findViewById(R.id.favgroup);
            inviteGroup = view.findViewById(R.id.buttonInvitGroup);
            requestGroup = view.findViewById(R.id.buttonRequestGroup);
            disposeProgressButton = new fonctionDisposeProgressButton(context, requestGroup, ContextCompat.getColor(context, R.color.color_Green), 10, 8, true);
            disposeInviteButton = new fonctionDisposeProgressButton(context, inviteGroup, ContextCompat.getColor(context, R.color.color_Green), 10, 8, true);

            isReported = view.findViewById(R.id.isReportedInfoGroup);
            nbMessage = view.findViewById(R.id.nbMessageInfoGroup);
            nbUser = view.findViewById(R.id.nbUserInfoGroup);
            idGroup = view.findViewById(R.id.idInfoGroup);
            date = view.findViewById(R.id.dateInfoGroup);
            status = view.findViewById(R.id.statusInfoGroup);
            tagGroup = view.findViewById(R.id.listTagGroup);

            // le gestionnaire et l'adaptateur des étiquettes ne changent pas d'une liaison à l'autre
            groupTag = new adapterGroupTag();
            tagGroup.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false));
            tagGroup.setAdapter(groupTag);

            fonctionUserPreferences.ApplyThemeForView(titleGroup, -1);
            fonctionUserPreferences.ApplyThemeForView(descriptifGroup, -1);
            fonctionUserPreferences.ApplyThemeForView(view.findViewById(R.id.layoutGroupPublic), -1);

            fonctionUserPreferences.ApplyThemeForView(isReported, -1);
            fonctionUserPreferences.ApplyThemeForView(nbMessage, -1);
            fonctionUserPreferences.ApplyThemeForView(nbUser, -1);

            fonctionUserPreferences.ApplyThemeForView(idGroup, -1);
            fonctionUserPreferences.ApplyThemeForView(date, -1);
            fonctionUserPreferences.ApplyThemeForView(status, -1);
            fonctionUserPreferences.ApplyThemeForView(tagGroup, -1);

        }

        public void createView(int position) {

            final enumTypeGroup type = info.getGroup().getTypeGroup();
            titleGroup.setText(context.getResources().getTextArray(R.array.value_group_descriptif)[5] + " " + info.getGroup().getName());
            descriptifGroup.setText(context.getResources().getTextArray(R.array.value_group_descriptif)[6] + " " + info.getGroup().getDescriptif());
            idGroup.setText(String.format("%s %s", context.getResources().getTextArray(R.array.value_group_descriptif)[10], info.getGroup().getIdGroup()));
            date.setText(String.format("%s %s", context.getResources().getTextArray(R.array.value_group_descriptif)[7], new Date(info.getGroup().getDate())));

            if (fonctionUserPreferences.getModelGroupByRequest(info.getGroup().getIdGroup(), null) == null) {
                nbUser.setVisibility(GONE);
                nbMessage.setVisibility(GONE);
                status.setVisibility(VISIBLE);
                status.setText(context.getResources().getText(R.string.Group_Statut));
                if (type == enumTypeGroup.Public || (type == enumTypeGroup.Protected && new fonctionCompilCircleRule(info.getUserWs().getIdUser(), null).getLawnLevel() == new fonctionCompilCircleRule(info.getUserInfo().getIdUser(), null).getLawnLevel()) || (type == enumTypeGroup.Private && fonctionUserPreferences.getModelGroupByRequest(info.getGroup().getIdGroup(), enumRefActionGroupSuivi.suivi) != null)) {
                    status.setText(String.format("%s%s", status.getText().toString(), context.getResources().getText(R.string.Group_public)));
                } else if (type == enumTypeGroup.Protected && new fonctionCompilCircleRule(info.getUserWs().getIdUser(), null).getLawnLevel() != new fonctionCompilCircleRule(info.getUserInfo().getIdUser(), null).getLawnLevel()) {
                    status.setText(String.format("%s%s", status.getText().toString(), context.getResources().getText(R.string.Group_protected)));
                } else if (type == enumTypeGroup.Private && fonctionUserPreferences.getModelGroupByRequest(info.getGroup().getIdGroup(), enumRefActionGroupSuivi.suivi) == null) {
                    status.setText(status.getText().toString() + context.getResources().getText(R.string.Group_private));
                }
            } else {
                status.setVisibility(GONE);
                nbUser.setVisibility(VISIBLE);
                nbMessage.setVisibility(VISIBLE);
                final int users = info.getGroup().getInfoUser() != null ? info.getGroup().getInfoUser().getNbUser() : 0;
                nbUser.setText(String.format(Locale.getDefault(), "%s %d", context.getResources().getTextArray(R.array.value_group_descriptif)[9], users));

                // le titre d'erreur « messages non chargés » s'affichait quand il y avait des messages, et le
                // compteur quand il n'y en avait pas : le compteur est toujours affiché, le total annoncé par le
                // serveur ou, s'il est plus grand, les messages déjà reçus
                nbMessage.setText(String.format(Locale.getDefault(), "%s %d", context.getResources().getTextArray(R.array.value_group_descriptif)[8], countMessages()));
            }
            if (info.getGroup().isReported()) {
                isReported.setVisibility(VISIBLE);
                final modelUserExtra userExtra = fonctionUserPreferences.getUsersExtra(fonctionUserPreferences.getIdUserCurrent());
                isReported.setText(userExtra != null && userExtra.isRead13Circle()
                        ? context.getResources().getText(R.string.media_13_circle_read_true)
                        : context.getResources().getText(R.string.media_13_circle_read_false_alternativeOne));

            } else isReported.setVisibility(View.GONE);

            final boolean hasTags = info.getGroup().getTags() != null && !info.getGroup().getTags().isEmpty();
            groupTag.setAll(hasTags ? info.getGroup().getTags() : null);
            tagGroup.setVisibility(hasTags ? VISIBLE : GONE);

            // une vue réutilisée repart de l'état par défaut : les boutons sont remontrés, puis masqués selon le groupe
            requestGroup.setVisibility(VISIBLE);
            inviteGroup.setVisibility(VISIBLE);
            favGroup.setVisibility(VISIBLE);
            favGroup.setBackground(ContextCompat.getDrawable(context, R.drawable.favorite));
            fonctionUserPreferences.ApplyThemeForView(favGroup, R.color.color_Light_Green);
            if (!info.getUserInfo().getIdUser().equals(info.getUserWs().getIdUser())) {
                if (type == enumTypeGroup.Private) {
                    inviteGroup.setVisibility(GONE);
                    if (fonctionUserPreferences.getModelGroupByRequest(info.getGroup().getIdGroup(), null) != null) {
                        requestGroup.setVisibility(GONE);
                        fonctionUserPreferences.ApplyThemeForView(favGroup, R.color.color_Red_Light);
                    } else {
                        favGroup.setVisibility(GONE);
                        requestGroup.setText(R.string.requestPrivateGroup);
                        requestGroup.setOnClickListener(view -> {
                            disposeProgressButton.left();
                            new fonctionActionGroupSuivi(context, fonctionUserPreferences.getIdUserCurrent(), System.currentTimeMillis(), info.getGroup(), enumRefActionGroupSuivi.request, null, disposeProgressButton, position, null).send();
                        });
                    }
                } else if (type == enumTypeGroup.Protected) {
                    inviteGroup.setVisibility(GONE);
                    requestGroup.setVisibility(GONE);
                    if (new fonctionCompilCircleRule(info.getUserInfo().getIdUser(), null).getLawnLevel() == new fonctionCompilCircleRule(info.getUserWs().getIdUser(), null).getLawnLevel()) {
                        if (fonctionUserPreferences.getModelGroupByRequest(info.getGroup().getIdGroup(), enumRefActionGroupSuivi.suivi) == null) {
                            favGroup.setOnClickListener(view -> new fonctionActionGroupSuivi(context, fonctionUserPreferences.getIdUserCurrent(), System.currentTimeMillis(), info.getGroup(), enumRefActionGroupSuivi.suivi, null, null, position, null).send());
                        } else {
                            fonctionUserPreferences.ApplyThemeForView(favGroup, R.color.color_Red_Light);
                            inviteGroup.setVisibility(GONE);
                        }
                    }
                } else if (type == enumTypeGroup.Public) {
                    requestGroup.setVisibility(GONE);
                    inviteGroup.setText(R.string.inviteGroup);
                    if (fonctionUserPreferences.getModelGroupByRequest(info.getGroup().getIdGroup(), null) == null) {

                        favGroup.setOnClickListener(view -> {
                            disposeProgressButton.center();
                            new fonctionActionGroupSuivi(context, fonctionUserPreferences.getIdUserCurrent(), System.currentTimeMillis(), info.getGroup(), enumRefActionGroupSuivi.suivi, null, disposeProgressButton, position, null).send();
                        });
                        inviteGroup.setOnClickListener(view -> {
                            disposeInviteButton.right();
                            if (isReady()) {
                                fonctionSnackBarService.make(context, context.getString(R.string.group_connect_invit), Snackbar.LENGTH_SHORT).show();
                                ArrayList<modelGroup> groupArrayList = new ArrayList<modelGroup>();
                                groupArrayList.add(info.getGroup());
                                webSocketHiF.sendMsgRegisteredGroup(groupArrayList);
                                disposeInviteButton.GoneAndDisable();
                            } else {
                                // le flux est fermé : rien n'est parti, le bouton ne disparaît pas comme si c'était fait
                                fonctionSnackBarService.make(context, context.getString(R.string.error_text_url_server), Snackbar.LENGTH_SHORT).show();
                                disposeInviteButton.Dispose();
                            }
                        });
                    } else {
                        fonctionUserPreferences.ApplyThemeForView(favGroup, R.color.color_Red_Light);
                        inviteGroup.setVisibility(GONE);
                    }
                }
            } else {
                requestGroup.setVisibility(GONE);
                inviteGroup.setVisibility(GONE);
                favGroup.setVisibility(GONE);
            }

            if (info.getGroup() != null && info.getGroup().getIdUser() != null) {
                signalGroup.setVisibility(VISIBLE);
                if (info.getUserInfo().getIdUser().equals(info.getUserWs().getIdUser())) {
                    disable(signalGroup, R.string.report_group_disabled_autor);
                } else {
                    if (info.getGroup().isReported()) {
                        disable(signalGroup, R.string.report_group_disabled_friend_request);
                    } else {
                        enable(signalGroup, R.string.report_group_enable);
                        signalGroup.setOnClickListener(v -> {
                            new fonctionT8Dialog(context, null).actionReport(info);
                            disable(signalGroup, R.string.report_group_disabled_friend_request);
                        });
                    }
                }
            } else {
                signalGroup.setEnabled(false);
                signalGroup.setVisibility(View.GONE);
            }
        }

        /**
         * Le nombre de messages du groupe : le total annoncé par le serveur, ou les messages déjà reçus
         * quand ils sont plus nombreux.
         */
        private int countMessages() {
            final modelExtraGroupMessage infoMessage = info.getGroup().getInfoMessage();
            int count = infoMessage != null ? infoMessage.getNbMessage() : 0;
            final ArrayList<modelMessageGroup> received = getMapMessageGroups(info.getGroup().getIdGroup());
            if (received != null) {
                int local = 0;
                synchronized (received) {
                    // la ligne d'attente d'un rechargement est un null dans la liste
                    for (modelMessageGroup message : received) {
                        if (message != null) local++;
                    }
                }
                count = Math.max(count, local);
            }
            return count;
        }
    }

    private static class itemUserGroup extends RecyclerView.ViewHolder {
        private final TextView infoList;
        @NonNull
        private final Context context;
        private final modelPublicInfo info;
        private final RecyclerView listUser;

        public itemUserGroup(@NonNull View view, @NonNull Context context, modelPublicInfo info) {
            super(view);
            infoList = view.findViewById(R.id.infoReportGroup);
            this.context = context;
            this.info = info;
            infoList.setText(R.string.listUserGroup);
            listUser = view.findViewById(R.id.dynamic);
            listUser.setBackground(ContextCompat.getDrawable(context, R.drawable.shadow_type2));

            fonctionUserPreferences.ApplyThemeForView(infoList, -1);
            fonctionUserPreferences.ApplyThemeForView(listUser, -1);
            fonctionUserPreferences.ApplyThemeForView(view.findViewById(R.id.layoutBackgroudGroupList), -1);

            // la liste des membres ne dépend que de la fiche : gestionnaire et adaptateur sont posés une fois
            listUser.setLayoutManager(new LinearLayoutManager(context));
            listUser.setAdapter(new adapterInfoUserInGroup(context, info));
        }

        public void createView() {
        }
    }

    private static class itemMessage extends RecyclerView.ViewHolder {
        private final Context context;
        private final modelPublicInfo info;
        @Nullable
        private final fonctionT8Dialog.ListenerActionButtonChat listenerActionButtonChat;
        private final TextView vote;
        private final TextView infoListUpdateMessageGroup;
        private final View include_in_dialog;
        private final EditText messageEditText;
        private final Button signalMessage;
        private final ImageButton send_new_value;
        private final ImageButton addVote;
        private final RecyclerView listUpdateMessage;

        public itemMessage(@NonNull View view, Context context, modelPublicInfo info,
                           @Nullable fonctionT8Dialog.ListenerActionButtonChat listenerActionButtonChat) {
            super(view);
            this.context = context;
            this.info = info;
            this.listenerActionButtonChat = listenerActionButtonChat;

            listUpdateMessage = view.findViewById(R.id.listUpdateMessqageInfoPublic);
            infoListUpdateMessageGroup = view.findViewById(R.id.infoUpdateMessageInfoPublic);
            vote = view.findViewById(R.id.vote_message);
            addVote = view.findViewById(R.id.friend_plus_for_media_content);
            signalMessage = view.findViewById(R.id.button_signal);
            include_in_dialog = view.findViewById(R.id.include_in_dialog);
            send_new_value = include_in_dialog.findViewById(R.id.send_message);
            messageEditText = include_in_dialog.findViewById(R.id.message_user);

            fonctionUserPreferences.ApplyThemeForView(listUpdateMessage, -1);
            fonctionUserPreferences.ApplyThemeForView(infoListUpdateMessageGroup, -1);
            fonctionUserPreferences.ApplyThemeForView(vote, -1);
            fonctionUserPreferences.ApplyThemeForView(view.findViewById(R.id.layoutMessagePublic), -1);

            fonctionUserPreferences.ApplyThemeForView(addVote, -1);
            fonctionUserPreferences.ApplyThemeForView(signalMessage, -1);

            fonctionUserPreferences.ApplyThemeForView(messageEditText, -1);

        }

        /**
         * Le texte actuel du message : sa dernière modification, ou son texte d'origine.
         */
        @Nullable
        private static String currentText(@NonNull modelMessageGroup message) {
            final ArrayList<modelUpdateMessage> updates = message.getUpdates();
            if (updates != null && !updates.isEmpty()) return updates.get(updates.size() - 1).getNewMessage();
            return message.getMessage();
        }

        public void createView() {

            // le message est testé avant d'être lu, et le gestionnaire est posé avant l'adaptateur
            final modelMessageGroup message = info.getMessageGroup();
            if (message == null) return;

            infoListUpdateMessageGroup.setVisibility(View.VISIBLE);
            infoListUpdateMessageGroup.setText(context.getResources().getString(R.string.info_list_update_message_group));
            listUpdateMessage.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, true));
            final adapterUpdateMessage historyAdapter = new adapterUpdateMessage(context, message);
            listUpdateMessage.setAdapter(historyAdapter);
            if (message.getIdUser().equals(info.getUserWs().getIdUser())) {

                include_in_dialog.setVisibility(View.VISIBLE);
                messageEditText.setText(message.getMessage());
                send_new_value.setOnClickListener(v1 -> {
                    // un texte vide, ou identique au texte actuel, n'a rien à modifier
                    final String newText = messageEditText.getText().toString().trim();
                    if (newText.isEmpty() || newText.equals(currentText(message))) return;

                    modelUpdateMessage updateMessage = new modelUpdateMessage();
                    updateMessage.setIdUser(message.getIdUser());
                    updateMessage.setNewMessage(newText);
                    updateMessage.setDate(System.currentTimeMillis());
                    message.setUpdate(updateMessage);
                    // l'historique affiché suit la modification
                    historyAdapter.notifyItemInserted(historyAdapter.getItemCount() - 1);
                    messageEditText.setText("");
                    if (listenerActionButtonChat != null)
                        listenerActionButtonChat.onActionMessage(info, enumWs.notificationUpdateMessageWs);
                });
            } else {
                include_in_dialog.setVisibility(View.GONE);
                messageEditText.setText("");

            }

            if (message.getIdUser().equals(info.getUserWs().getIdUser())) {
                vote.setText(R.string.vote_disabled_autor);
                signalMessage.setText(R.string.report_disabled_autor);
                addVote.setEnabled(false);
                addVote.setVisibility(View.GONE);
                vote.setVisibility(View.GONE);
                signalMessage.setVisibility(View.GONE);
            } else {
                vote.setVisibility(View.VISIBLE);
                addVote.setVisibility(View.VISIBLE);
                signalMessage.setVisibility(View.VISIBLE);
                if (message.isUserVoted()) {
                    vote.setText(R.string.vote_disabled_friend_true_request);
                    addVote.setEnabled(false);
                } else {
                    vote.setText(R.string.vote_enabled);
                    addVote.setEnabled(true);
                    addVote.setOnClickListener(v -> {
                        if (listenerActionButtonChat != null)
                            listenerActionButtonChat.onActionMessage(info, enumWs.notificationPointMessageAddWs);
                        vote.setText(R.string.vote_disabled_friend_true_request);
                        addVote.setEnabled(false);
                        addVote.setVisibility(View.GONE);
                    });

                }
                if (message.isUserReported()) {
                    disable(signalMessage, R.string.report_disabled_friend_true_request);
                } else {
                    enable(signalMessage, R.string.report_message_enable);
                    signalMessage.setOnClickListener(v -> {
                        new fonctionT8Dialog(context, null).actionReport(info);
                        disable(signalMessage, R.string.report_disabled_friend_true_request);
                    });

                }
            }
        }
    }
}
