package com.project_t48.t8.chat;

import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelMessageGroup;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Les lignes et les listes que fabriquent les tests de {@link MessageListModel}.
 */
final class MessageRows {

    private MessageRows() {
    }

    static modelMessageGroup message(String idMessage, String idUser, enumWs tag) {
        final modelMessageGroup message = new modelMessageGroup();
        message.setIdMessage(idMessage);
        message.setIdUser(idUser);
        message.setTagMessage(tag);
        return message;
    }

    /**
     * Un vrai message.
     */
    static modelMessageGroup text(String idMessage, String idUser) {
        return message(idMessage, idUser, enumWs.notificationMessageWs);
    }

    /**
     * L'annonce « il écrit ».
     */
    static modelMessageGroup typing(String idMessage, String idUser) {
        return message(idMessage, idUser, enumWs.presCallMessageWs);
    }

    /**
     * La fin de saisie.
     */
    static modelMessageGroup stopped(String idMessage, String idUser) {
        return message(idMessage, idUser, enumWs.removePresCallMessageWs);
    }

    static List<modelMessageGroup> list(modelMessageGroup... rows) {
        return new ArrayList<>(Arrays.asList(rows));
    }

    static List<MessageListModel.Change> changes(MessageListModel.Change... changes) {
        return Arrays.asList(changes);
    }

    static MessageListModel.Change inserted(int position, int count) {
        return MessageListModel.Change.inserted(position, count);
    }

    static MessageListModel.Change inserted(int position) {
        return MessageListModel.Change.inserted(position, 1);
    }

    static MessageListModel.Change removed(int position) {
        return MessageListModel.Change.removed(position);
    }

    static MessageListModel.Change changed(int position) {
        return MessageListModel.Change.changed(position);
    }

    static MessageListModel.Change refreshed(int position) {
        return MessageListModel.Change.refreshed(position);
    }

    static MessageListModel.Change waitRowRemoved(int position) {
        return MessageListModel.Change.waitRowRemoved(position);
    }

    /**
     * Les identifiants des lignes, {@code null} pour la ligne d'attente.
     */
    static List<String> ids(List<modelMessageGroup> list) {
        final List<String> ids = new ArrayList<>();
        for (modelMessageGroup row : list) ids.add(row == null ? null : row.getIdMessage());
        return ids;
    }
}
