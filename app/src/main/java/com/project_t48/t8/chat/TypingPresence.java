package com.project_t48.t8.chat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelMessageGroup;

import java.util.function.Supplier;

/**
 * Ce que la saisie annonce aux autres membres du groupe : « il écrit » puis « il a fini ».
 *
 * <p>L'annonce de saisie est un message sans texte qui porte l'identifiant du message à venir ; le
 * message définitif le remplace chez les destinataires, et la fin de saisie le retire. Cette classe
 * décide de l'annonce et garde cet identifiant ; l'envoi lui-même appartient à l'appelant.
 */
public final class TypingPresence {

    /**
     * L'annonce que la saisie doit faire.
     */
    public enum Signal {
        /**
         * Rien à annoncer.
         */
        NONE,
        /**
         * Annoncer que l'utilisateur écrit.
         */
        TYPING,
        /**
         * Retirer l'indicateur de saisie.
         */
        STOPPED
    }

    private final Supplier<String> ids;
    @Nullable
    private String idMessage;

    /**
     * @param ids fournit un identifiant de message neuf
     */
    public TypingPresence(@NonNull Supplier<String> ids) {
        this.ids = ids;
    }

    /**
     * @param textLength       la longueur du texte de la saisie après le changement
     * @param tagFutureMessage {@link enumWs#presCallMessageWs} tant que l'utilisateur n'a pas d'indicateur
     *                         de saisie affiché ; {@link enumWs#notificationMessageWs} dès qu'il en a un
     *                         (voir {@code adapterMessageGroup.getTagFutureMessage})
     * @return {@link Signal#TYPING} pour un texte non vide sans indicateur, {@link Signal#STOPPED} pour un
     * texte vide avec un indicateur. Effacer un caractère d'un texte qui en garde d'autres ne retire pas
     * l'indicateur.
     */
    @NonNull
    public static Signal signalFor(int textLength, @Nullable enumWs tagFutureMessage) {
        if (textLength > 0 && tagFutureMessage == enumWs.presCallMessageWs) return Signal.TYPING;
        if (textLength == 0 && tagFutureMessage == enumWs.notificationMessageWs) return Signal.STOPPED;
        return Signal.NONE;
    }

    /**
     * L'identifiant du message en cours de rédaction : le même pour l'annonce de saisie et pour le
     * message qui la remplace. Il est créé au premier besoin.
     */
    @NonNull
    public String idMessage() {
        if (idMessage == null) idMessage = ids.get();
        return idMessage;
    }

    /**
     * Le message est parti, ou la saisie est retirée : le suivant aura un autre identifiant.
     */
    public void reset() {
        idMessage = null;
    }

    /**
     * L'annonce telle que le flux la relaie : un message sans texte, sous la clé de présence (ou de fin de
     * présence) du groupe.
     */
    @NonNull
    public static modelMessageGroup announcement(@NonNull String idGroup, @NonNull String idMessage,
                                                 @NonNull String idUser, long date, @NonNull String key) {
        final modelMessageGroup message = new modelMessageGroup();
        message.setIdGroup(idGroup);
        message.setIdMessage(idMessage);
        message.setIdUser(idUser);
        message.setDate(date);
        message.setMessage(null);
        message.setKeyMessage(key);
        return message;
    }
}
