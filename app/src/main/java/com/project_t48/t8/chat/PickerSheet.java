package com.project_t48.t8.chat;

import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import androidx.annotation.NonNull;

import com.project_t48.t8.R;
import com.project_t48.t8.design.ActionButton;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;

/**
 * The look of the gallery ({@code include_picker_media_content}, UI v2 part 5, owner 2026-12-01: « Panneau du bas en
 * verre »): a sheet of strong glass rising from the bottom, the screen above it dimmed; its title in a pill and
 * « Fermer » as a neutral action. A touch on the dimmed part closes it, as « Fermer » does.
 *
 * <p>The sheet covers {@link #SHARE} of the place it is given when that place is tall (the discussion, the creation of
 * a group); in a short place (the 250 dp of the creation of an account) it takes it all.
 */
public final class PickerSheet {

    /** The part of a tall place the sheet covers. */
    static final float SHARE = 0.55f;
    /** Below this height, in dp, the place is short and the sheet takes it all. */
    static final int TALL_DP = 420;

    private PickerSheet() {
    }

    /** Lays the glass on the gallery whose root is {@code root}, once; a second call changes nothing. */
    public static void dress(@NonNull View root) {
        if (root.getTag(R.id.picker_sheet) != null) return;
        root.setTag(R.id.picker_sheet, Boolean.TRUE);
        final Look look = Look.of(root.getContext());
        final View sheet = root.findViewById(R.id.picker_sheet);
        sheet.setBackground(look.window());
        root.findViewById(R.id.picker_title).setBackground(look.micro(true));
        final Button close = root.findViewById(R.id.close_picker);
        ActionButton.dress(close, WaveWindow.Kind.NEUTRAL);
        root.findViewById(R.id.picker_scrim).setOnClickListener(v -> close.performClick());
        // the height follows the place: a turn of the screen or the keyboard changes it
        root.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            final int wanted = height(bottom - top, v.getResources().getDisplayMetrics().density);
            final ViewGroup.LayoutParams params = sheet.getLayoutParams();
            if (params.height != wanted) {
                params.height = wanted;
                sheet.post(sheet::requestLayout);
            }
        });
    }

    /** The height of the sheet in a place of {@code placePx} pixels: {@link #SHARE} of a tall one, all of a short one. */
    static int height(int placePx, float density) {
        if (placePx <= 0 || placePx < TALL_DP * density) return ViewGroup.LayoutParams.MATCH_PARENT;
        return Math.round(placePx * SHARE);
    }
}
