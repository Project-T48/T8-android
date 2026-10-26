package com.project_t48.t8.chat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.model.modelMessageGroup;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Ce que le chargement des anciens messages garde de la réponse du serveur.
 *
 * <p>Le serveur rend tous les messages du groupe, pas une page : la liste affichée n'en prend que ceux
 * qu'elle n'a pas, sans quoi chaque rechargement la doublait. Les trois fonctions ne touchent ni
 * l'écran ni le réseau, et se jugent sur des listes.
 */
final class MessageMerge {

    private MessageMerge() {
    }

    /**
     * Les identifiants des messages de la liste. La liste est lue sous son verrou : les fils du flux y
     * écrivent sous ce même verrou. Les lignes d'attente ({@code null}) et les messages sans
     * identifiant n'en ont pas.
     */
    @NonNull
    static Set<String> idsOf(@NonNull List<modelMessageGroup> messages) {
        final Set<String> ids = new HashSet<>();
        synchronized (messages) {
            for (modelMessageGroup message : messages) {
                if (message != null && message.getIdMessage() != null) ids.add(message.getIdMessage());
            }
        }
        return ids;
    }

    /**
     * Les messages reçus que {@code known} n'a pas, dans l'ordre de la réponse, chacun une fois : un
     * message répété dans la réponse n'est gardé qu'à sa première place.
     */
    @NonNull
    static ArrayList<modelMessageGroup> missing(@NonNull Collection<String> known,
                                                @NonNull List<modelMessageGroup> received) {
        final Set<String> seen = new HashSet<>(known);
        final ArrayList<modelMessageGroup> missing = new ArrayList<>();
        for (modelMessageGroup message : received) {
            if (message != null && message.getIdMessage() != null && seen.add(message.getIdMessage())) {
                missing.add(message);
            }
        }
        return missing;
    }

    /**
     * Les auteurs de ces messages, chacun une fois, dans l'ordre où ils apparaissent : ce sont leurs
     * profils que l'écran demande.
     */
    @NonNull
    static ArrayList<String> authorsOf(@Nullable List<modelMessageGroup> messages) {
        final ArrayList<String> authors = new ArrayList<>();
        if (messages == null) return authors;
        for (modelMessageGroup message : messages) {
            if (message != null && message.getIdUser() != null && !authors.contains(message.getIdUser())) {
                authors.add(message.getIdUser());
            }
        }
        return authors;
    }
}
