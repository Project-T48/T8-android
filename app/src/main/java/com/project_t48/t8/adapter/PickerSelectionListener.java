package com.project_t48.t8.adapter;

import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;

import com.projectt48.T6.model.modelMedia;

/**
 * Ce que le sélecteur de médias annonce quand on touche une tuile : le média, sa place dans la grille, et
 * les deux vues que la sélection colore (la carte et le badge de taille ou de durée).
 */
public interface PickerSelectionListener {

    /**
     * Une tuile du sélecteur vient d'être touchée.
     *
     * @param item     le média de la tuile
     * @param position sa place dans la grille au moment du toucher
     * @param tile     la carte de la tuile
     * @param badge    le badge de taille ou de durée
     */
    void onMediaClicked(@NonNull modelMedia item, int position, @NonNull CardView tile, @NonNull TextView badge);
}
