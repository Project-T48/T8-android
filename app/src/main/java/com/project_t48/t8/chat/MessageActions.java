package com.project_t48.t8.chat;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.model.modelPublicInfo;
import com.project_t48.t8.webSocket.webSocketHiF;
import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;

import java.util.function.Supplier;

/**
 * Ce que l'utilisateur fait d'un message : voter pour lui, le modifier, et enregistrer ceux qu'il écrit.
 *
 * <p>La fiche d'un message (dialogue) prévient cette classe par {@link #onActionMessage}. Un vote ou une
 * modification n'est annoncé aux autres membres par le flux qu'une fois accepté par le serveur ;
 * l'enregistrement d'un message écrit ({@link #record}) vient après son annonce, qui part avant.
 */
public final class MessageActions implements fonctionT8Dialog.ListenerActionButtonChat {

    private final Supplier<modelGroup> currentGroup;
    /**
     * Lu par les rappels réseau, rendu sur le fil d'affichage.
     */
    @Nullable
    private volatile Context context;

    /**
     * @param currentGroup le groupe affiché, ou {@code null}
     */
    public MessageActions(@NonNull Context context, @NonNull Supplier<modelGroup> currentGroup) {
        this.context = context;
        this.currentGroup = currentGroup;
    }

    /**
     * Rend le contexte : la réponse d'un appel qui se termine après ne touche plus l'écran.
     */
    public void release() {
        context = null;
    }

    /**
     * Vrai quand la réponse du serveur à un vote veut dire « vote enregistré ». « exist » : déjà
     * compté ; « author » : son propre message. Seul un vote nouvellement enregistré s'annonce, sans
     * quoi chaque membre connecté compterait un point de plus.
     */
    static boolean announcesVote(@Nullable String code) {
        return "ok".equals(code);
    }

    /**
     * L'annonce d'un vote telle que le flux la relaie. La clé du message (celle du groupe) est posée
     * par l'appelant, une fois le groupe affiché relu.
     */
    @NonNull
    static modelMessageGroup voteAnnouncement(@NonNull modelMessageGroup voted, long date) {
        final modelMessageGroup announcement = new modelMessageGroup();
        announcement.setIdGroup(voted.getIdGroup());
        announcement.setIdMessage(voted.getIdMessage());
        announcement.setDate(date);
        announcement.setIdUser(voted.getIdUser()); // l'id de l'user qui envoie la requete
        announcement.setMessage(null);
        return announcement;
    }

    @Override
    public void onActionMessage(@NonNull modelPublicInfo info, @NonNull enumWs action) {
        final Context ctx = context;
        if (ctx == null) return;

        new Thread(() -> {
            if (info.getMessageGroup() != null) {
                if (action.equals(enumWs.notificationPointMessageAddWs)) {
                    final modelMessageGroup messageAddOrLess = voteAnnouncement(info.getMessageGroup(), System.currentTimeMillis());

                    fonctionCallHandlerSecure.runOnUiThread(() -> {
                        final modelGroup group = currentGroup.get();
                        messageAddOrLess.setKeyMessage(fonctionUserPreferences.getCommonKey(group.getIdGroup()).getAddKey());
                        t8Call.run(() -> t8Client.get(ctx).messages().togglePoint(
                                        group.getIdGroup(), messageAddOrLess.getIdMessage(),
                                        info.getUserInfo().getIdUser(), info.getUserWs().getIdUser()),
                                new t8Call.onResult<String>() {

                                    @Override
                                    public void onSuccess(String code) {
                                        // un vote est définitif : il est retenu ici quelle que soit la réponse
                                        info.getMessageGroup().setUserVoted(true);
                                        if (announcesVote(code)) webSocketHiF.sendMsgMessage(messageAddOrLess);
                                    }

                                    @Override
                                    public void onFailure(@Nullable String raison) {
                                        showError(R.string.error_chat_other, Snackbar.LENGTH_SHORT);
                                    }
                                });
                    });
                } else if (action.equals(enumWs.notificationUpdateMessageWs)) {

                    info.getMessageGroup().setKeyMessage(fonctionUserPreferences.getCommonKey(info.getMessageGroup().getIdGroup()).getUpdateMessageKey());
                    t8Call.run(() -> t8Client.get(ctx).messages().update(
                                    info.getMessageGroup().getIdGroup(), info.getMessageGroup().getIdMessage(),
                                    info.getMessageGroup().getMessage(), info.getMessageGroup().getDate()),
                            new t8Call.onResult<String>() {

                                @Override
                                public void onSuccess(String code) {
                                    // la modification n'est diffusée aux autres membres qu'une fois
                                    // acceptée par le serveur
                                    webSocketHiF.sendMsgMessage(info.getMessageGroup());
                                }

                                @Override
                                public void onFailure(@Nullable String raison) {
                                    showError(R.string.error_chat_other, Snackbar.LENGTH_SHORT);
                                }
                            });
                }

            }
        }).start();
    }

    /**
     * Dépose le message sur le serveur.
     *
     * <p>Le message est déjà parti par le WebSocket quand cet appel commence : cet enregistrement
     * le rend durable, il ne conditionne pas son affichage. Seul son échec intéresse l'écran.
     */
    public void record(String idGroup, String idUser, String idMessage, String message,
                       boolean mediaContent, int duration) {
        final Context ctx = context;
        if (ctx == null) return;

        final long date = System.currentTimeMillis();
        t8Call.run(() -> t8Client.get(ctx).messages()
                        .send(idGroup, idUser, idMessage, message, mediaContent, date),
                new t8Call.onResult<String>() {

                    @Override
                    public void onSuccess(String code) {
                    }

                    @Override
                    public void onFailure(@Nullable String raison) {
                        showError(R.string.error_text_insert_message, duration);
                    }
                });
    }

    /**
     * Dit un échec dans le bandeau, si l'écran existe encore.
     */
    private void showError(int text, int duration) {
        final Context ctx = context;
        if (ctx == null) return;
        fonctionSnackBarService.make(ctx, ctx.getResources().getString(text), duration).show();
    }
}
