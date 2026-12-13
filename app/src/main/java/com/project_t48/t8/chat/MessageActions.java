package com.project_t48.t8.chat;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.model.modelPublicInfo;
import com.projectt48.T6.enums.enumGroupContent;
import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelKeyGroupUser;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelUpdateMessage;

import java.util.function.Supplier;

/**
 * Ce que l'utilisateur fait d'un message : voter pour lui, le modifier, et enregistrer ceux qu'il écrit.
 *
 * <p>La fiche d'un message (dialogue) prévient cette classe par {@link #onActionMessage}. Un vote ou une
 * modification n'est annoncé aux autres membres par le flux qu'une fois accepté par le serveur ;
 * l'enregistrement d'un message de pièces jointes ({@link #record}) vient après son annonce, qui part avant.
 * A text goes through the offline send queue (Limbo de T7, T8 beta55), which keeps it until HiF records it.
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
    public MessageActions(@NonNull Context context, @NonNull Supplier<modelGroup> currentGroup,
                          @NonNull Supplier<ChatServer> server) {
        this.context = context;
        this.currentGroup = currentGroup;
        this.server = server;
    }

    /** The server of the group shown (HiF DISCUSSION.md): votes, edits and records go to it. */
    @NonNull
    private final Supplier<ChatServer> server;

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
     * La modification à enregistrer : la dernière de l'historique du message, si elle porte un texte.
     */
    @Nullable
    static modelUpdateMessage latestEdit(@NonNull modelMessageGroup message) {
        final java.util.List<modelUpdateMessage> updates = message.getUpdates();
        if (updates == null || updates.isEmpty()) return null;
        final modelUpdateMessage latest = updates.get(updates.size() - 1);
        return latest != null && latest.getNewMessage() != null && !latest.getNewMessage().isEmpty() ? latest : null;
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

    /**
     * Un vote ou une modification demandés sur un message, depuis l'écran. Sans clé du groupe (pas encore reçue,
     * groupe quitté) ou sans groupe affiché, l'action est refusée par un bandeau : ces cas levaient une
     * {@code NullPointerException}, sur le fil d'affichage ou sur un fil brut, et l'application tombait.
     */
    @Override
    public void onActionMessage(@NonNull modelPublicInfo info, @NonNull enumWs action) {
        final Context ctx = context;
        final modelMessageGroup target = info.getMessageGroup();
        if (ctx == null || target == null) return;

        if (action == enumWs.notificationPointMessageAddWs) {
            final modelGroup group = currentGroup.get();
            final ChatServer here = server.get();
            final modelKeyGroupUser key = group != null && group.getIdGroup() != null
                    ? here.groupKey(group.getIdGroup()) : null;
            if (key == null || info.getUserInfo() == null || info.getUserWs() == null) {
                showError(R.string.error_chat_other, Snackbar.LENGTH_SHORT);
                return;
            }
            final modelMessageGroup vote = voteAnnouncement(target, System.currentTimeMillis());
            vote.setKeyMessage(key.getAddKey());
            final String idGroup = group.getIdGroup();
            final String voter = info.getUserInfo().getIdUser();
            final String author = info.getUserWs().getIdUser();
            here.call(client -> client.messages().togglePoint(idGroup, vote.getIdMessage(), voter, author),
                    new t8Call.onResult<String>() {

                        @Override
                        public void onSuccess(String code) {
                            // un vote est définitif : il est retenu ici quelle que soit la réponse
                            target.setUserVoted(true);
                            if (announcesVote(code)) here.relay(vote);
                        }

                        @Override
                        public void onFailure(@Nullable String raison) {
                            // not enough spendable points (HiF APRES-TESTS.md §10): nothing was given
                            // the thirteenth circle keeps the voter and the author apart (HiF APRES-TESTS.md §11)
                            showError("points".equals(raison) ? R.string.vote_refused_points
                                            : "circle13".equals(raison) ? R.string.circle13_refused : R.string.error_chat_other,
                                    Snackbar.LENGTH_LONG);
                        }
                    });

        } else if (action == enumWs.notificationUpdateMessageWs) {
            final ChatServer here = server.get();
            final modelKeyGroupUser key = target.getIdGroup() != null ? here.groupKey(target.getIdGroup()) : null;
            // la modification est la dernière de l'historique du message, que la fiche vient d'y ajouter
            final modelUpdateMessage edit = latestEdit(target);
            if (key == null || edit == null) {
                if (edit != null) target.getUpdates().remove(edit);
                showError(R.string.error_chat_other, Snackbar.LENGTH_SHORT);
                return;
            }
            // the content restriction of the group (HiF APRES-TESTS.md §3): an edit cannot add what it forbids
            final enumGroupContent refused = GroupContentRules.refusedText(currentGroup.get(), edit.getNewMessage());
            if (refused != null) {
                target.getUpdates().remove(edit);
                showError(GroupContentRules.refusal(refused), Snackbar.LENGTH_LONG);
                return;
            }
            target.setKeyMessage(key.getUpdateMessageKey());
            // Le texte et la date envoyés sont ceux de la modification. C'étaient ceux du message d'origine : le
            // serveur enregistrait l'ancien texte comme modification, et elle disparaissait au rechargement du groupe.
            here.call(client -> client.messages().update(
                            target.getIdGroup(), target.getIdMessage(), edit.getNewMessage(), edit.getDate()),
                    new t8Call.onResult<String>() {

                        @Override
                        public void onSuccess(String code) {
                            // la modification n'est diffusée aux autres membres qu'une fois acceptée par le serveur
                            here.relay(target);
                        }

                        @Override
                        public void onFailure(@Nullable String raison) {
                            // refusée, la modification ne reste pas affichée comme si elle avait été enregistrée
                            target.getUpdates().remove(edit);
                            final int groupRefusal = GroupContentRules.refusalOf(raison);
                            showError(groupRefusal != 0 ? groupRefusal : R.string.error_chat_other, Snackbar.LENGTH_SHORT);
                        }
                    });
        }
    }

    /**
     * Dépose le message sur le serveur.
     *
     * <p>Le message est déjà parti par le WebSocket quand cet appel commence : cet enregistrement
     * le rend durable, il ne conditionne pas son affichage. Seul son échec intéresse l'écran.
     */
    public void record(String idGroup, String idUser, String idMessage, String message,
                       java.util.List<com.projectt48.T6.enums.enumRefMedia> media,
                       @Nullable com.projectt48.T6.model.format.modelMessageFormat format, int duration) {
        final Context ctx = context;
        if (ctx == null) return;

        final long date = System.currentTimeMillis();
        server.get().call(client -> client.messages()
                        .send(idGroup, idUser, idMessage, message, media, format, date),
                new t8Call.onResult<String>() {

                    @Override
                    public void onSuccess(String code) {
                    }

                    @Override
                    public void onFailure(@Nullable String raison) {
                        final int groupRefusal = GroupContentRules.refusalOf(raison);
                        if (com.projectt48.T7.api.messages.REASON_FORMAT.equals(raison)) {
                            showError(R.string.format_refused, duration);
                            return;
                        }
                        showError(groupRefusal != 0 ? groupRefusal : R.string.error_text_insert_message, duration);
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
