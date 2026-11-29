package com.project_t48.t8.adapter;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;

import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelRequestGroup;

import java.util.Objects;
import com.projectt48.T7.chat.GroupRows;

/**
 * Comment RecyclerView compare deux publications de la liste des groupes.
 *
 * <p>Deux lignes sont la même quand elles montrent le même groupe (même identifiant) ou la même demande
 * (même groupe, même demandeur). Leur contenu est le même quand elles montrent le même objet à la même
 * révision ({@link GroupRows.Row}) : un groupe relu du serveur est un autre objet, donc sa
 * ligne est redessinée ; un groupe resté le même ne l'est pas, et l'insertion d'un voisin n'agite pas
 * les lignes qui ne bougent pas. Ce que le flux change sur l'objet même d'une ligne — un groupe marqué
 * signalé — se déclare au modèle ({@link GroupRows#touchGroup}), qui passe la ligne à la révision
 * suivante.
 */
final class GroupListDiff extends DiffUtil.ItemCallback<GroupRows.Row> {

    @Override
    public boolean areItemsTheSame(@NonNull GroupRows.Row oldRow, @NonNull GroupRows.Row newRow) {
        if (oldRow.item() instanceof modelGroup oldGroup && newRow.item() instanceof modelGroup newGroup) {
            // the same id on two servers is two groups
            return oldRow.server().equals(newRow.server()) && Objects.equals(oldGroup.getIdGroup(), newGroup.getIdGroup());
        }
        if (oldRow.item() instanceof modelRequestGroup oldRequest && newRow.item() instanceof modelRequestGroup newRequest) {
            return GroupRows.sameRequest(oldRequest, newRequest);
        }
        return false;
    }

    @Override
    public boolean areContentsTheSame(@NonNull GroupRows.Row oldRow, @NonNull GroupRows.Row newRow) {
        return oldRow.equals(newRow);
    }
}
