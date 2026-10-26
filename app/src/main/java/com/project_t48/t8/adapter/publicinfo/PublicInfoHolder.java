package com.project_t48.t8.adapter.publicinfo;

import android.view.View;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.model.modelPublicInfo;

/**
 * Une page de la fiche publique : l'utilisateur, le groupe, ses membres ou un message. Chacune lit la même
 * {@link modelPublicInfo} (le visiteur, la cible, et le groupe ou le message selon la page) et pose ses vues
 * à chaque liaison.
 */
public abstract class PublicInfoHolder extends RecyclerView.ViewHolder {

    PublicInfoHolder(@NonNull View root) {
        super(root);
    }

    /**
     * Pose la page d'après la fiche. Une vue réutilisée repart de l'état par défaut : tout ce qu'une
     * liaison cache ou désactive, la suivante le rétablit.
     */
    public abstract void bind(@NonNull modelPublicInfo info);

    /**
     * Un bouton inerte avec son libellé : {@code setEnabled(false)} suffit à le rendre inerte.
     */
    static void disable(@NonNull Button button, @StringRes int text) {
        button.setText(text);
        button.setEnabled(false);
    }

    /**
     * Un bouton actif avec son libellé.
     */
    static void enable(@NonNull Button button, @StringRes int text) {
        button.setText(text);
        button.setEnabled(true);
    }
}
