package com.project_t48.t8.design;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.View;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;

import com.project_t48.t8.R;

/**
 * A glass card that unfolds when its header is touched (HiF INTERFACE-V2-PARTIES.md, part 9; owner, 2026-12-01:
 * « Cartes + étapes cochées », each long path « déplié au toucher »): the chevron of the header turns, TalkBack says what
 * a touch will do.
 */
public final class FoldCard {

    private FoldCard() {
    }

    /** The header unfolds or folds {@code body}; it starts {@code open} or not. */
    public static void wire(@NonNull View header, @NonNull View body, @NonNull ImageView chevron, boolean open) {
        final Look look = Look.of(header.getContext());
        header.setBackground(look.pressable(new ColorDrawable(Color.TRANSPARENT)));
        chevron.setImageTintList(ColorStateList.valueOf(look.color(R.color.v2_text)));
        header.setOnClickListener(v -> set(header, body, chevron, body.getVisibility() != View.VISIBLE));
        set(header, body, chevron, open);
    }

    /** Unfolds or folds the card. */
    public static void set(@NonNull View header, @NonNull View body, @NonNull ImageView chevron, boolean open) {
        body.setVisibility(open ? View.VISIBLE : View.GONE);
        chevron.setImageResource(open ? R.drawable.expand_less : R.drawable.expand_more);
        ViewCompat.setStateDescription(header, header.getContext().getString(open ? R.string.servers_fold
                : R.string.servers_unfold));
    }
}
