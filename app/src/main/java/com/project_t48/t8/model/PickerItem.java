package com.project_t48.t8.model;

import androidx.annotation.NonNull;

import com.projectt48.T6.model.modelMedia;

/**
 * Un média du téléphone proposé par le sélecteur : le média lui-même, un identifiant qui le désigne dans la
 * table des éléments choisis, et son état de sélection.
 *
 * <p>L'identifiant est exigé à la construction : la table est indexée par lui, et un élément sans identifiant
 * (les vidéos n'en recevaient pas) faisait échouer le choix. L'état de sélection change depuis les fils du
 * sélecteur et se lit sur le fil d'affichage, d'où {@code volatile}.
 */
public final class PickerItem {

    @NonNull
    private final modelMedia media;
    @NonNull
    private final String idItem;
    private volatile boolean selected;

    public PickerItem(@NonNull modelMedia media, @NonNull String idItem) {
        this.media = media;
        this.idItem = idItem;
    }

    @NonNull
    public modelMedia getMedia() {
        return media;
    }

    @NonNull
    public String getIdItem() {
        return idItem;
    }

    public boolean isSelected() {
        return selected;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }
}
