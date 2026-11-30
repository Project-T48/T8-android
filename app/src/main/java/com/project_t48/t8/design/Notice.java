package com.project_t48.t8.design;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.drawable.RippleDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.fonction.ReadableText;

/**
 * The look of the v2 short message (HiF INTERFACE-V2-PARTIES.md, part 1): the one short message of T8, shown by
 * {@code fonctionSnackBarService} in a screen or over other applications, takes the glass here. A card of strong glass
 * with its grain and its hairline, an opaque text, the action a micro-card of the ambiance; no shadow (« pas de halo », §5).
 *
 * <p>The behaviour stays Material's: the queue, the swipe to dismiss, the time on screen, what screen readers say. Only
 * the look changes. The {@code Toast} that remains the last way out (no screen, no overlay permission) is drawn by
 * Android and cannot take it.
 */
public final class Notice {

    /** A short message stays short: past this many lines, its text is cut (Material cuts at two). */
    static final int MAX_LINES = 4;

    private Notice() {
    }

    /**
     * Dresses {@code snackbar} in the v2 glass of {@code context} (its mode and its ambiance).
     */
    public static void dress(@NonNull Snackbar snackbar, @NonNull Context context) {
        final Look look = Look.of(context);
        final View view = snackbar.getView();
        // Material tints its own background: the tint would cover the glass, its grain and its hairline
        ViewCompat.setBackgroundTintList(view, null);
        view.setBackground(look.notice());
        view.setElevation(0f);
        final TextView text = view.findViewById(com.google.android.material.R.id.snackbar_text);
        if (text != null) {
            text.setTextColor(look.color(R.color.v2_text));
            text.setMaxLines(MAX_LINES);
        }
        dressAction(view.findViewById(com.google.android.material.R.id.snackbar_action), look, context);
        snackbar.setActionTextColor(look.color(R.color.v2_text));
        final ViewGroup.LayoutParams params = view.getLayoutParams();
        if (params instanceof ViewGroup.MarginLayoutParams margins) {
            final int side = context.getResources().getDimensionPixelSize(R.dimen.v2_space_m);
            margins.leftMargin = side;
            margins.rightMargin = side;
            margins.bottomMargin = side;
            view.setLayoutParams(margins);
        }
    }

    /**
     * The action of a short message is the main action of a window: a micro-card tinted and bordered by the ambiance,
     * its text opaque (the ambiance itself only reaches 3:1, too little for a small text). Material's button keeps its
     * own background, so it is dressed through its attributes; the plain button of the overlay takes the micro-card.
     */
    private static void dressAction(@Nullable View action, @NonNull Look look, @NonNull Context context) {
        if (!(action instanceof Button button)) return;
        final Ambiance.Tokens ambiance = look.ambiance();
        final ColorStateList ripple = ColorStateList.valueOf(Ambiance.withAlpha(ambiance.accent(), 0x40));
        final Resources resources = context.getResources();
        if (button instanceof MaterialButton material) {
            material.setBackgroundTintList(ColorStateList.valueOf(ReadableText.over(ambiance.glassTint(),
                    ambiance.glassTint() >>> 24, look.color(R.color.v2_micro))));
            material.setStrokeColor(ColorStateList.valueOf(ambiance.hairline()));
            material.setStrokeWidth(resources.getDimensionPixelSize(R.dimen.v2_hairline));
            material.setCornerRadius(resources.getDimensionPixelSize(R.dimen.v2_radius_micro));
            material.setRippleColor(ripple);
        } else {
            button.setBackground(new RippleDrawable(ripple, look.action(WaveWindow.Kind.MAIN), null));
        }
        button.setAllCaps(false);
    }
}
