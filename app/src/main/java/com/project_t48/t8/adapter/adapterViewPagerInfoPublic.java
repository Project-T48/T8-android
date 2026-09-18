package com.project_t48.t8.adapter;

import static android.view.View.GONE;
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
import com.projectt48.T6.model.modelGroup;
import com.project_t48.t8.model.modelPublicInfo;
import com.projectt48.T6.model.modelUpdateMessage;
import com.project_t48.t8.webSocket.webSocketHiF;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Date;

public class adapterViewPagerInfoPublic extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static fonctionT8Dialog.ListenerActionButtonChat listenerActionButtonChat;
    private final Context context;
    private final ArrayList<modelPublicInfo> infos;

    public adapterViewPagerInfoPublic(Context context, ArrayList<modelPublicInfo> infos, fonctionT8Dialog.ListenerActionButtonChat listenerActionButtonChat) {

        this.context = context;
        this.infos = infos;
        adapterViewPagerInfoPublic.listenerActionButtonChat = listenerActionButtonChat;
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
                return new itemMessage(view, context, getInfos(modelPublicInfo.Message));
            default:
                return null;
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

            circleName = new fonctionCompilCircleRule(info.getUserInfo().getIdUser(), null).getActualCircle().getName();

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

            if (info.getUserInfo().getIdUser().equals(info.getUserInfo().getIdUser())) {
                signalUser.setText(R.string.report_user_disabled_autor);
                signalUser.setClickable(false);
                signalUser.setEnabled(false);
                signalUser.setVisibility(View.GONE);
            } else if (isUserReported24h(info.getUserInfo().getIdUser())) {
                signalUser.setText(R.string.report_user_disabled_true_request);
                signalUser.setClickable(false);
                signalUser.setEnabled(false);
            } else {
                signalUser.setText(R.string.report_user_enable);
                signalUser.setClickable(true);
                signalUser.setEnabled(true);
                signalUser.setOnClickListener(v -> {
                    new fonctionT8Dialog(context, null).actionReport(info);
                    signalUser.setText(R.string.report_user_enable);
                    signalUser.setClickable(true);
                    signalUser.setEnabled(true);
                });
            }

        }
    }

    private static class itemGroup extends RecyclerView.ViewHolder {
        private final Context context;
        private final modelPublicInfo info;
        private final TextView titleGroup;
        private final TextView descriptifGroup, isReported, nbMessage, nbUser, idGroup, date, status;
        private final RecyclerView tagGroup;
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
            disposeProgressButton = new fonctionDisposeProgressButton(context, requestGroup, context.getResources().getColor(R.color.color_Green), 10, 8, true);
            disposeInviteButton = new fonctionDisposeProgressButton(context, inviteGroup, context.getResources().getColor(R.color.color_Green), 10, 8, true);

            isReported = view.findViewById(R.id.isReportedInfoGroup);
            nbMessage = view.findViewById(R.id.nbMessageInfoGroup);
            nbUser = view.findViewById(R.id.nbUserInfoGroup);
            idGroup = view.findViewById(R.id.idInfoGroup);
            date = view.findViewById(R.id.dateInfoGroup);
            status = view.findViewById(R.id.statusInfoGroup);
            tagGroup = view.findViewById(R.id.listTagGroup);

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

            titleGroup.setText(context.getResources().getTextArray(R.array.value_group_descriptif)[5] + " " + info.getGroup().getName());
            descriptifGroup.setText(context.getResources().getTextArray(R.array.value_group_descriptif)[6] + " " + info.getGroup().getDescriptif());
            idGroup.setText(String.format("%s %s", context.getResources().getTextArray(R.array.value_group_descriptif)[10], info.getGroup().getIdGroup()));
            date.setText(String.format("%s %s", context.getResources().getTextArray(R.array.value_group_descriptif)[7], new Date(info.getGroup().getDate())));

            if (fonctionUserPreferences.getModelGroupByRequest(info.getGroup().getIdGroup(), null) == null) {
                nbUser.setVisibility(GONE);
                nbMessage.setVisibility(GONE);
                status.setText(context.getResources().getText(R.string.Group_Statut));
                if (info.getGroup().getTypeGroup().equals(enumTypeGroup.Public) || (info.getGroup().getTypeGroup().equals(enumTypeGroup.Protected) && new fonctionCompilCircleRule(info.getUserWs().getIdUser(), null).getLawnLevel() == new fonctionCompilCircleRule(info.getUserInfo().getIdUser(), null).getLawnLevel()) || (info.getGroup().getTypeGroup().equals(enumTypeGroup.Private) && fonctionUserPreferences.getModelGroupByRequest(info.getGroup().getIdGroup(), enumRefActionGroupSuivi.suivi) != null)) {
                    status.setText(String.format("%s%s", status.getText().toString(), context.getResources().getText(R.string.Group_public)));
                } else if (info.getGroup().getTypeGroup().equals(enumTypeGroup.Protected) && new fonctionCompilCircleRule(info.getUserWs().getIdUser(), null).getLawnLevel() != new fonctionCompilCircleRule(info.getUserInfo().getIdUser(), null).getLawnLevel()) {
                    status.setText(String.format("%s%s", status.getText().toString(), context.getResources().getText(R.string.Group_protected)));
                } else if (info.getGroup().getTypeGroup().equals(enumTypeGroup.Private) && fonctionUserPreferences.getModelGroupByRequest(info.getGroup().getIdGroup(), enumRefActionGroupSuivi.suivi) == null) {
                    status.setText(status.getText().toString() + context.getResources().getText(R.string.Group_private));
                }
            } else {
                status.setVisibility(GONE);
                nbUser.setText(String.format(Locale.getDefault(), "%s %d", context.getResources().getTextArray(R.array.value_group_descriptif)[9], info.getGroup().getInfoUser().getNbUser()));

                if (info.getGroup().getInfoMessage().getNbMessage() > 0) {
                    nbMessage.setText(context.getResources().getText(R.string.Error_load_Message_title));
                } else {
                    nbMessage.setText(String.format(Locale.getDefault(), "%s %d", context.getResources().getTextArray(R.array.value_group_descriptif)[8], info.getGroup().getInfoMessage().getNbMessage()));
                }
            }
            if (info.getGroup().isReported()) {
                if (fonctionUserPreferences.getUsersExtra(fonctionUserPreferences.getIdUserCurrent()).isRead13Circle())
                    isReported.setText(context.getResources().getText(R.string.media_13_circle_read_true));
                else if (!fonctionUserPreferences.getUsersExtra(fonctionUserPreferences.getIdUserCurrent()).isRead13Circle())
                    isReported.setText(context.getResources().getText(R.string.media_13_circle_read_false_alternativeOne));

            } else isReported.setVisibility(View.GONE);

            if (info.getGroup().getTags() != null && !info.getGroup().getTags().isEmpty()) {
                adapterGroupTag groupTag = new adapterGroupTag(context);
                tagGroup.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false));
                tagGroup.setAdapter(groupTag);
                groupTag.addAll(info.getGroup().getTags());
            } else tagGroup.setVisibility(GONE);

            favGroup.setBackground(context.getResources().getDrawable(R.drawable.favorite, null));
            fonctionUserPreferences.ApplyThemeForView(favGroup, R.color.color_Light_Green);
            if (!info.getUserInfo().getIdUser().equals(info.getUserWs().getIdUser())) {
                if (info.getGroup().getTypeGroup().equals(enumTypeGroup.Private)) {
                    inviteGroup.setVisibility(GONE);
                    if (fonctionUserPreferences.getModelGroupByRequest(info.getGroup().getIdGroup(), null) != null) {
                        requestGroup.setVisibility(GONE);
                        fonctionUserPreferences.ApplyThemeForView(favGroup, R.color.color_Red_Light);
                    } else {
                        favGroup.setVisibility(GONE);
                        requestGroup.setText(R.string.requestPrivateGroup);
                        requestGroup.setOnClickListener(view -> {
                            disposeProgressButton.left();
                            new fonctionActionGroupSuivi(context, fonctionUserPreferences.getIdUserCurrent(), new Timestamp(System.currentTimeMillis()).getTime(), info.getGroup(), enumRefActionGroupSuivi.request, null, disposeProgressButton, position, null).send();
                        });
                    }
                } else if (info.getGroup().getTypeGroup().equals(enumTypeGroup.Protected)) {
                    inviteGroup.setVisibility(GONE);
                    requestGroup.setVisibility(GONE);
                    if (new fonctionCompilCircleRule(info.getUserInfo().getIdUser(), null).getLawnLevel() == new fonctionCompilCircleRule(info.getUserWs().getIdUser(), null).getLawnLevel()) {
                        if (fonctionUserPreferences.getModelGroupByRequest(info.getGroup().getIdGroup(), enumRefActionGroupSuivi.suivi) == null) {
                            favGroup.setOnClickListener(view -> new fonctionActionGroupSuivi(context, fonctionUserPreferences.getIdUserCurrent(), new Timestamp(System.currentTimeMillis()).getTime(), info.getGroup(), enumRefActionGroupSuivi.suivi, null, null, position, null).send());
                        } else {
                            fonctionUserPreferences.ApplyThemeForView(favGroup, R.color.color_Red_Light);
                            inviteGroup.setVisibility(GONE);
                        }
                    }
                } else if (info.getGroup().getTypeGroup().equals(enumTypeGroup.Public)) {
                    requestGroup.setVisibility(GONE);
                    inviteGroup.setText(R.string.inviteGroup);
                    if (fonctionUserPreferences.getModelGroupByRequest(info.getGroup().getIdGroup(), null) == null) {

                        favGroup.setOnClickListener(view -> {
                            disposeProgressButton.center();
                            new fonctionActionGroupSuivi(context, fonctionUserPreferences.getIdUserCurrent(), new Timestamp(System.currentTimeMillis()).getTime(), info.getGroup(), enumRefActionGroupSuivi.suivi, null, disposeProgressButton, position, null).send();
                        });
                        inviteGroup.setOnClickListener(view -> {
                            disposeInviteButton.right();
                            if (isReady()) {
                                fonctionSnackBarService.make(context, context.getString(R.string.group_connect_invit), Snackbar.LENGTH_SHORT).show();
                                ArrayList<modelGroup> groupArrayList = new ArrayList<modelGroup>();
                                groupArrayList.add(info.getGroup());
                                webSocketHiF.sendMsgRegisteredGroup(groupArrayList);
                            }
                            disposeInviteButton.GoneAndDisable();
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
                if (info.getUserInfo().getIdUser().equals(info.getUserWs().getIdUser())) {
                    signalGroup.setText(R.string.report_group_disabled_autor);
                    signalGroup.setClickable(false);
                    signalGroup.setEnabled(false);
                } else {
                    if (info.getGroup().isReported()) {
                        signalGroup.setText(R.string.report_group_disabled_friend_request);
                        signalGroup.setClickable(false);
                        signalGroup.setEnabled(false);
                    } else {
                        signalGroup.setText(R.string.report_group_enable);
                        signalGroup.setClickable(true);
                        signalGroup.setEnabled(true);
                        signalGroup.setOnClickListener(v -> {
                            new fonctionT8Dialog(context, null).actionReport(info);
                            signalGroup.setText(R.string.report_group_disabled_friend_request);
                            signalGroup.setClickable(false);
                            signalGroup.setEnabled(false);
                        });
                    }
                }
            } else {
                signalGroup.setClickable(false);
                signalGroup.setEnabled(false);
                signalGroup.setVisibility(View.GONE);
            }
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
            listUser.setBackground(context.getResources().getDrawable(R.drawable.shadow_type2, null));

            fonctionUserPreferences.ApplyThemeForView(infoList, -1);
            fonctionUserPreferences.ApplyThemeForView(listUser, -1);
            fonctionUserPreferences.ApplyThemeForView(view.findViewById(R.id.layoutBackgroudGroupList), -1);

        }

        public void createView() {
            listUser.setLayoutManager(new LinearLayoutManager(context));
            listUser.setAdapter(new adapterInfoUserInGroup(context, info));
        }
    }

    private static class itemMessage extends RecyclerView.ViewHolder {
        private final Context context;
        private final modelPublicInfo info;
        private final TextView vote;
        private final TextView infoListUpdateMessageGroup;
        private final View include_in_dialog;
        private final EditText messageEditText;
        private final Button signalMessage;
        private final Button send_new_value;
        private final ImageButton addVote;
        private final RecyclerView listUpdateMessage;

        public itemMessage(@NonNull View view, Context context, modelPublicInfo info) {
            super(view);
            this.context = context;
            this.info = info;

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

        public void createView() {

            infoListUpdateMessageGroup.setVisibility(View.VISIBLE);
            infoListUpdateMessageGroup.setText(context.getResources().getString(R.string.info_list_update_message_group));
            listUpdateMessage.setAdapter(new adapterUpdateMessage(context, listUpdateMessage, info.getMessageGroup().getIdGroup(), info.getMessageGroup().getIdMessage()));
            listUpdateMessage.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, true));
            if (info.getMessageGroup() != null && info.getMessageGroup().getIdUser().equals(info.getUserWs().getIdUser())) {

                include_in_dialog.setVisibility(View.VISIBLE);
                messageEditText.setText(info.getMessageGroup().getMessage());
                send_new_value.setOnClickListener(v1 -> {
                    modelPublicInfo temporarilyInfo = info;
                    modelUpdateMessage updateMessage = new modelUpdateMessage();
                    updateMessage.setIdUser(info.getMessageGroup().getIdUser());
                    updateMessage.setNewMessage(messageEditText.getText().toString());
                    updateMessage.setDate(new Timestamp(System.currentTimeMillis()).getTime());
                    temporarilyInfo.getMessageGroup().setUpdate(updateMessage);
                    messageEditText.setText("");
                    if (listenerActionButtonChat != null)
                        listenerActionButtonChat.onActionMessage(temporarilyInfo, enumWs.notificationUpdateMessageWs);
                });
            } else {
                include_in_dialog.setVisibility(View.GONE);
                messageEditText.setText("");

            }

            if (info.getMessageGroup().getIdUser().equals(info.getUserWs().getIdUser())) {
                vote.setText(R.string.vote_disabled_autor);
                signalMessage.setText(R.string.report_disabled_autor);
                addVote.setClickable(false);
                addVote.setEnabled(false);
                addVote.setVisibility(View.GONE);
                vote.setVisibility(View.GONE);
                signalMessage.setVisibility(View.GONE);
            } else {
                if (info.getMessageGroup().isUserVoted()) {
                    vote.setText(R.string.vote_disabled_friend_true_request);
                    addVote.setClickable(false);
                    addVote.setEnabled(false);
                } else {
                    vote.setText(R.string.vote_enabled);
                    addVote.setClickable(true);
                    addVote.setEnabled(true);
                    addVote.setOnClickListener(v -> {
                        listenerActionButtonChat.onActionMessage(info, enumWs.notificationPointMessageAddWs);
                        vote.setText(R.string.vote_disabled_friend_true_request);
                        addVote.setClickable(false);
                        addVote.setEnabled(false);
                        addVote.setVisibility(View.GONE);
                    });

                }
                if (info.getMessageGroup().isUserReported()) {
                    signalMessage.setText(R.string.report_disabled_friend_true_request);
                    signalMessage.setClickable(false);
                    signalMessage.setEnabled(false);
                } else {
                    signalMessage.setText(R.string.report_message_enable);
                    signalMessage.setClickable(true);
                    signalMessage.setEnabled(true);
                    signalMessage.setOnClickListener(v -> {
                        new fonctionT8Dialog(context, null).actionReport(info);
                        signalMessage.setText(R.string.report_disabled_friend_true_request);
                        signalMessage.setClickable(false);
                        signalMessage.setEnabled(false);
                    });

                }
            }
        }
    }
}
