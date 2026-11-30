package com.project_t48.t8.adapter;

import android.content.res.ColorStateList;

import androidx.annotation.NonNull;
import androidx.core.widget.ImageViewCompat;

import com.project_t48.t8.R;
import com.project_t48.t8.databinding.ItemGroupBinding;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;

/**
 * The glass of a group's card (HiF INTERFACE-V2-PARTIES.md, part 4; owner, 2026-11-30: « Carte unique + menu ⋯ »), for
 * the lists ({@link GroupRowHolder}) and the preview of the creation of a group: the card answering the touch, the round
 * avatar on its micro-card, « ⋯ » in the secondary text colour, the label of the thirteenth circle bordered by the
 * error colour.
 */
public final class GroupCard {

    private GroupCard() {
    }

    public static void dress(@NonNull ItemGroupBinding views) {
        final Look look = Look.of(views.getRoot().getContext());
        views.getRoot().setBackground(look.pressable(look.card(false)));
        Look.round(views.PhotoUser);
        views.PhotoUser.setBackground(look.micro(true));
        ImageViewCompat.setImageTintList(views.groupMore, ColorStateList.valueOf(look.color(R.color.v2_text_secondary)));
        views.infoReportItemGroup.setBackground(look.action(WaveWindow.Kind.DESTRUCTIVE));
    }
}
