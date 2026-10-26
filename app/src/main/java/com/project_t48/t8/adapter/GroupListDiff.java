package com.project_t48.t8.adapter;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;

import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelRequestGroup;

import java.util.Objects;

/**
 * Comment RecyclerView compare deux publications de la liste des groupes.
 *
 * <p>Deux lignes sont la même quand elles montrent le même groupe (même identifiant) ou la même demande
 * (même groupe, même demandeur). Leur contenu est le même quand c'est le même objet : un groupe relu du
 * serveur est un autre objet, donc sa ligne est redessinée ; un groupe resté le même ne l'est pas, et
 * l'insertion d'un voisin n'agite pas les lignes qui ne bougent pas. Ce que le flux change sur l'objet
 * même d'une ligne — un groupe marqué signalé — échappe à cette comparaison, et l'adaptateur le
 * redessine à la demande.
 */
final class GroupListDiff extends DiffUtil.ItemCallback<Object> {

    @Override
    public boolean areItemsTheSame(@NonNull Object oldItem, @NonNull Object newItem) {
        if (oldItem instanceof modelGroup oldGroup && newItem instanceof modelGroup newGroup) {
            return Objects.equals(oldGroup.getIdGroup(), newGroup.getIdGroup());
        }
        if (oldItem instanceof modelRequestGroup oldRequest && newItem instanceof modelRequestGroup newRequest) {
            return GroupListModel.sameRequest(oldRequest, newRequest);
        }
        return false;
    }

    @Override
    public boolean areContentsTheSame(@NonNull Object oldItem, @NonNull Object newItem) {
        return oldItem == newItem;
    }
}
