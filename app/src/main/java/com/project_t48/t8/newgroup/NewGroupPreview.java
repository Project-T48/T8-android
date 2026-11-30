package com.project_t48.t8.newgroup;

import android.content.Context;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.project_t48.t8.adapter.adapterGroupTag;
import com.project_t48.t8.databinding.ItemGroupBinding;
import com.project_t48.t8.fonction.UserAvatarLoader;
import com.project_t48.t8.fonction.Views;
import com.project_t48.t8.fonction.fonctionDate;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.session.ChatSession;

/**
 * L'aperçu du groupe en cours de création : la ligne qu'il aura dans la liste des groupes, avec le nom et les
 * étiquettes tels que l'utilisateur les saisit. Elle montre l'avatar du créateur et la date du jour ; la date du
 * groupe, elle, est prise à la validation.
 *
 * <p>The card has the glass of the lists ({@link com.project_t48.t8.adapter.GroupCard}).
 */
final class NewGroupPreview {

    @NonNull
    private final ItemGroupBinding row;
    @NonNull
    private final adapterGroupTag tags = new adapterGroupTag();

    NewGroupPreview(@NonNull ItemGroupBinding row, @NonNull Context context, @NonNull ChatSession session) {
        this.row = row;

        // le profil peut ne pas être chargé : l'avatar attend alors, plutôt que de planter le téléchargement
        UserAvatarLoader.load(session.avatars(), row.PhotoUser, session.users().await(fonctionUserPreferences.getIdUserCurrent()), 50);
        row.Date.setText(new fonctionDate(context).convertMilisecond(System.currentTimeMillis(), true));

        // le nom et les étiquettes n'apparaissent qu'avec la saisie ; le bandeau de signalement n'a pas lieu d'être
        row.Connected.setVisibility(View.INVISIBLE);
        // v2 (part 4): the card as in the lists
        com.project_t48.t8.adapter.GroupCard.dress(row);
        Views.setVisible(row.infoReportItemGroup, false);
        row.tags.setVisibility(View.INVISIBLE);
        row.tags.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false));
        row.tags.setAdapter(tags);
    }

    /**
     * Le nom saisi, ou rien tant que le champ est vide.
     */
    void showName(@NonNull CharSequence name) {
        if (name.length() == 0) {
            row.Connected.setVisibility(View.INVISIBLE);
        } else {
            row.Connected.setVisibility(View.VISIBLE);
            row.Connected.setText(name);
        }
    }

    /**
     * Les étiquettes saisies : seules celles que termine un blanc s'affichent en puces, la dernière est encore
     * en cours de saisie.
     */
    void showTags(@NonNull String typed) {
        if (typed.isEmpty()) {
            row.tags.setVisibility(View.GONE);
            tags.setAll(null);
        } else {
            row.tags.setVisibility(View.VISIBLE);
            tags.setAll(NewGroupForm.parseTags(typed, false));
        }
    }
}
