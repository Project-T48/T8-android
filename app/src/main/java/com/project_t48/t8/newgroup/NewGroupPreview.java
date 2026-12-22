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
 * The preview of the group being created: the row it will have in the group list, with the name and labels as the
 * user types them. It shows the creator's avatar and today's date; the group's date is taken on confirmation.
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

        // the profile may not be loaded: the avatar then waits, rather than crashing the download
        UserAvatarLoader.load(session.avatars(), row.PhotoUser, session.users().await(fonctionUserPreferences.getIdUserCurrent()), 50);
        row.Date.setText(new fonctionDate(context).text(System.currentTimeMillis(), false));

        // the name and the labels only appear with the input; the report banner has no reason to be there
        row.Connected.setVisibility(View.INVISIBLE);
        // v2 (part 4): the card as in the lists
        com.project_t48.t8.adapter.GroupCard.dress(row);
        Views.setVisible(row.infoReportItemGroup, false);
        row.tags.setVisibility(View.INVISIBLE);
        row.tags.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false));
        row.tags.setAdapter(tags);
    }

    /**
     * The name entered, or nothing as long as the field is empty.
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
     * The labels entered: only those ended by a blank are displayed as chips, the last one is still being typed.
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
