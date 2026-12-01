package com.project_t48.t8.adapter.publicinfo;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.ImageViewCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterUpdateMessage;
import com.project_t48.t8.databinding.ItemPublicMessageBinding;
import com.project_t48.t8.databinding.SendMessageDivBinding;
import com.project_t48.t8.design.ActionButton;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.Views;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.model.modelPublicInfo;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelUpdateMessage;

import java.util.ArrayList;

/**
 * La page « message » de la fiche : l'historique de ses modifications, la modification par son auteur, et
 * pour les autres le vote et le signalement.
 */
final class PublicInfoMessageHolder extends PublicInfoHolder {

    @NonNull
    private final ItemPublicMessageBinding views;
    /**
     * L'écouteur des actions sur le message, ou {@code null} quand la fiche ne vient pas d'un chat.
     */
    @Nullable
    private final fonctionT8Dialog.ListenerActionButtonChat listener;
    /**
     * La session de chat : l'avatar de l'auteur des modifications.
     */
    @NonNull
    private final ChatSession session;

    PublicInfoMessageHolder(@NonNull ItemPublicMessageBinding views,
                                   @Nullable fonctionT8Dialog.ListenerActionButtonChat listener,
                                   @NonNull ChatSession session) {
        super(views.getRoot());
        this.views = views;
        this.listener = listener;
        this.session = session;
        // v2 (part 4): the changes in a glass card, the vote in a micro-card with its « + » in the ambiance, « Signaler »
        // in the error colour; the editor is the input capsule of the discussion (part 5), without « + »
        final Look look = Look.of(itemView.getContext());
        com.project_t48.t8.chat.ComposerCapsule.dress(views.includeInDialog.getRoot(), false);
        views.cardMessagePublic.setBackground(look.card(false));
        views.voteMessage.setBackground(look.micro(false));
        views.friendPlusForMediaContent.setBackground(look.pressable(look.action(WaveWindow.Kind.MAIN)));
        ImageViewCompat.setImageTintList(views.friendPlusForMediaContent,
                ColorStateList.valueOf(look.color(R.color.v2_text)));
        ActionButton.dress(views.buttonSignal, WaveWindow.Kind.DESTRUCTIVE);
    }

    @NonNull
    static PublicInfoMessageHolder create(@NonNull ViewGroup parent,
                                                 @Nullable fonctionT8Dialog.ListenerActionButtonChat listener,
                                                 @NonNull ChatSession session) {
        return new PublicInfoMessageHolder(
                ItemPublicMessageBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false), listener, session);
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

    @Override
    public void bind(@NonNull modelPublicInfo info) {
        // le message est testé avant d'être lu, et le gestionnaire est posé avant l'adaptateur
        final modelMessageGroup message = info.getMessageGroup();
        if (message == null) return;
        final Context context = itemView.getContext();

        Views.setVisible(views.infoUpdateMessageInfoPublic, true);
        views.infoUpdateMessageInfoPublic.setText(R.string.info_list_update_message_group);
        views.listUpdateMessqageInfoPublic.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, true));
        final adapterUpdateMessage history = new adapterUpdateMessage(context, session, message);
        views.listUpdateMessqageInfoPublic.setAdapter(history);

        final boolean own = message.getIdUser().equals(info.getUserWs().getIdUser());
        bindEditor(info, message, history, own);
        bindVoteAndReport(info, message, own);
    }

    /**
     * Le champ de modification, réservé à l'auteur du message.
     */
    private void bindEditor(@NonNull modelPublicInfo info, @NonNull modelMessageGroup message,
                            @NonNull adapterUpdateMessage history, boolean own) {
        final SendMessageDivBinding editor = views.includeInDialog;
        Views.setVisible(editor.getRoot(), own);
        if (!own) {
            editor.messageUser.setText("");
            return;
        }
        // le champ propose le texte actuel : celui d'origine, plus ancien dès qu'une modification existe,
        // aurait défait la dernière à l'envoi
        editor.messageUser.setText(currentText(message));
        editor.sendMessage.setOnClickListener(v -> {
            // un texte vide, ou identique au texte actuel, n'a rien à modifier
            final String newText = editor.messageUser.getText().toString().trim();
            if (newText.isEmpty() || newText.equals(currentText(message))) return;

            final modelUpdateMessage update = new modelUpdateMessage();
            update.setIdUser(message.getIdUser());
            update.setNewMessage(newText);
            update.setDate(System.currentTimeMillis());
            message.setUpdate(update);
            // l'historique affiché suit la modification
            history.notifyItemInserted(history.getItemCount() - 1);
            editor.messageUser.setText("");
            if (listener != null) listener.onActionMessage(info, enumWs.notificationUpdateMessageWs);
        });
    }

    /**
     * Le vote et le signalement : l'auteur du message n'a ni l'un ni l'autre.
     */
    private void bindVoteAndReport(@NonNull modelPublicInfo info, @NonNull modelMessageGroup message, boolean own) {
        final PublicInfoAccess.Report report = PublicInfoAccess.report(own, message.isUserReported());
        if (report == PublicInfoAccess.Report.OWN) {
            views.voteMessage.setText(R.string.vote_disabled_autor);
            views.buttonSignal.setText(R.string.report_disabled_autor);
            views.friendPlusForMediaContent.setEnabled(false);
            Views.setVisible(views.friendPlusForMediaContent, false);
            Views.setVisible(views.voteMessage, false);
            Views.setVisible(views.buttonSignal, false);
            return;
        }

        Views.setVisible(views.voteMessage, true);
        Views.setVisible(views.friendPlusForMediaContent, true);
        Views.setVisible(views.buttonSignal, true);
        if (message.isUserVoted()) {
            views.voteMessage.setText(R.string.vote_disabled_friend_true_request);
            views.friendPlusForMediaContent.setEnabled(false);
        } else {
            // a vote costs the voter (HiF APRES-TESTS.md §10): said on the button when HiF gave the cost
            final double cost = com.projectt48.T7.account.PointCosts.of(
                    // the cost on the server of the message (a favourite sets its own circles)
                    com.project_t48.t8.chat.ChatServers.of(itemView.getContext()).rights(),
                    com.projectt48.T7.account.PointCosts.VOTE);
            if (cost >= 0) {
                views.voteMessage.setText(itemView.getContext().getString(R.string.vote_enabled_cost,
                        com.project_t48.t8.fonction.PointsText.number(itemView.getContext().getResources(), cost)));
            } else {
                views.voteMessage.setText(R.string.vote_enabled);
            }
            views.friendPlusForMediaContent.setEnabled(true);
            views.friendPlusForMediaContent.setOnClickListener(v -> {
                if (listener != null) listener.onActionMessage(info, enumWs.notificationPointMessageAddWs);
                views.voteMessage.setText(R.string.vote_disabled_friend_true_request);
                views.friendPlusForMediaContent.setEnabled(false);
                Views.setVisible(views.friendPlusForMediaContent, false);
            });
        }
        if (report == PublicInfoAccess.Report.ALREADY) {
            disable(views.buttonSignal, R.string.report_disabled_friend_true_request);
        } else {
            enable(views.buttonSignal, R.string.report_message_enable);
            views.buttonSignal.setOnClickListener(v -> {
                new fonctionT8Dialog(itemView.getContext(), null).actionReport(info);
                disable(views.buttonSignal, R.string.report_disabled_friend_true_request);
            });
        }
    }
}
