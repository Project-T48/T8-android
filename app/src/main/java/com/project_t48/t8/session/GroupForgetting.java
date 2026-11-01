package com.project_t48.t8.session;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelKeyGroupUser;
import com.projectt48.T6.model.modelRequestGroup;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Ce que l'application garde d'un groupe que son créateur a supprimé : la même règle pour chaque liste
 * conservée sur le téléphone (les listes de groupes, les demandes d'adhésion, les clés), sans rien
 * d'Android. {@code fonctionUserPreferences.forgetGroup} lit chaque liste, l'applique, et ne réécrit que
 * celles qui ont changé.
 *
 * <p>Chaque fonction rend la liste sans le groupe, ou {@code null} quand elle ne le contenait pas : c'est
 * ce que {@code modifyGroupList} comprend comme « rien à écrire ». La liste reçue n'est pas modifiée.
 */
public final class GroupForgetting {

    private GroupForgetting() {
    }

    /**
     * Les groupes d'une liste, moins celui-ci.
     */
    @Nullable
    public static ArrayList<modelGroup> withoutGroup(@Nullable List<modelGroup> groups, @Nullable String idGroup) {
        return without(groups, idGroup, group -> group != null ? group.getIdGroup() : null);
    }

    /**
     * Les demandes d'adhésion, moins celles qui visaient ce groupe — de n'importe quel utilisateur.
     */
    @Nullable
    public static ArrayList<modelRequestGroup> withoutRequests(@Nullable List<modelRequestGroup> requests,
                                                                @Nullable String idGroup) {
        return without(requests, idGroup, request -> request != null ? request.getIdGroup() : null);
    }

    /**
     * Les clés des groupes, moins celle de ce groupe.
     */
    @Nullable
    public static ArrayList<modelKeyGroupUser> withoutKey(@Nullable List<modelKeyGroupUser> keys,
                                                           @Nullable String idGroup) {
        return without(keys, idGroup, key -> key != null ? key.getIdGroup() : null);
    }

    @Nullable
    private static <T> ArrayList<T> without(@Nullable List<T> items, @Nullable String idGroup,
                                            @NonNull Function<T, String> groupOf) {
        if (items == null || idGroup == null) return null;

        final ArrayList<T> kept = new ArrayList<>(items.size());
        boolean found = false;
        for (T item : items) {
            if (idGroup.equals(groupOf.apply(item))) {
                found = true;
            } else {
                kept.add(item);
            }
        }
        return found ? kept : null;
    }
}
