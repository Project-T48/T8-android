package com.project_t48.t8.design;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.widget.CompoundButton;

import androidx.annotation.NonNull;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.core.widget.TextViewCompat;

import com.project_t48.t8.R;

/**
 * A box to tick dressed as a chip (HiF INTERFACE-V2-PARTIES.md, part 4; owner, 2026-11-30: « les contenus permis en
 * micro-cartes à cocher »): a round micro-card, touched by the ambiance once ticked; a tick in front of the label says
 * it too, never the colour alone. The box keeps its state and its listeners: only its look changes.
 */
public final class CheckChip {

    /** The side of the tick, in dp. */
    private static final int TICK_DP = 18;

    private CheckChip() {
    }

    public static void dress(@NonNull CompoundButton box) {
        final Context context = box.getContext();
        final Look look = Look.of(context);
        final int[] checked = {android.R.attr.state_checked};

        final StateListDrawable surface = new StateListDrawable();
        surface.addState(checked, look.chip());
        surface.addState(new int[]{}, look.micro(true));
        box.setButtonDrawable(null);
        box.setBackground(look.pressable(surface));

        // the tick, or a space of its size: the label does not move when the box is ticked
        final int side = Math.round(TICK_DP * context.getResources().getDisplayMetrics().density);
        final Drawable icon = AppCompatResources.getDrawable(context, R.drawable.check);
        // its bounds are set below: each state's drawable takes them, so both are the same size
        final StateListDrawable tick = new StateListDrawable();
        if (icon != null) {
            final Drawable tinted = DrawableCompat.wrap(icon.mutate());
            DrawableCompat.setTint(tinted, look.color(R.color.v2_text));
            tick.addState(checked, tinted);
        }
        final ColorDrawable empty = new ColorDrawable(Color.TRANSPARENT);
        tick.addState(new int[]{}, empty);
        tick.setBounds(0, 0, side, side);
        box.setCompoundDrawablesRelative(tick, null, null, null);
        box.setCompoundDrawablePadding(context.getResources().getDimensionPixelSize(R.dimen.v2_space_xs));

        TextViewCompat.setTextAppearance(box, R.style.TextAppearance_T8_V2_Small);
        box.setTextColor(ColorStateList.valueOf(look.color(R.color.v2_text)));
        box.setGravity(Gravity.CENTER_VERTICAL);
        final int horizontal = context.getResources().getDimensionPixelSize(R.dimen.v2_space_m);
        final int vertical = context.getResources().getDimensionPixelSize(R.dimen.v2_space_xs);
        box.setPadding(horizontal, vertical, horizontal, vertical);
        box.setMinHeight(context.getResources().getDimensionPixelSize(R.dimen.v2_touch));
        box.setMinimumHeight(context.getResources().getDimensionPixelSize(R.dimen.v2_touch));
    }
}
