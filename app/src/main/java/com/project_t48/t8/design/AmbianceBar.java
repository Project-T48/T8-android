package com.project_t48.t8.design;

import android.content.Context;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.widget.ProgressBar;

import androidx.annotation.NonNull;

import com.project_t48.t8.R;

/**
 * A bar of progress in the ambiance (HiF INTERFACE-V2-PARTIES.md, part 6: the way to a circle on the page Achats): a
 * round micro-card for the track, the accent of the ambiance for what is done, round at both ends.
 */
public final class AmbianceBar {

    /** Half the ambiance, for what is not in the lead. */
    public static final int HALF_ALPHA = 0x80;

    private AmbianceBar() {
    }

    /** Dresses {@code bar} (a horizontal, determinate {@code ProgressBar}); any tint the theme gave it is removed. */
    public static void dress(@NonNull ProgressBar bar) {
        dress(bar, true);
    }

    /**
     * The same; {@code strong} false paints what is done with half the ambiance, for the bars beside the leading one
     * (part 8, the results: « l'option en tête en ambiance pleine »).
     */
    public static void dress(@NonNull ProgressBar bar, boolean strong) {
        final Context context = bar.getContext();
        final Look look = Look.of(context);
        final float radius = context.getResources().getDimensionPixelSize(R.dimen.v2_radius_pill);

        final GradientDrawable track = new GradientDrawable();
        track.setCornerRadius(radius);
        track.setColor(look.color(R.color.v2_micro));
        track.setStroke(context.getResources().getDimensionPixelSize(R.dimen.v2_hairline), look.color(R.color.v2_hairline));

        final GradientDrawable done = new GradientDrawable();
        done.setCornerRadius(radius);
        done.setColor(strong ? look.ambiance().accent() : Ambiance.withAlpha(look.ambiance().accent(), HALF_ALPHA));

        final LayerDrawable layers = new LayerDrawable(new Drawable[]{track,
                new ClipDrawable(done, Gravity.START, ClipDrawable.HORIZONTAL)});
        layers.setId(0, android.R.id.background);
        layers.setId(1, android.R.id.progress);
        bar.setIndeterminate(false);
        bar.setProgressTintList(null);
        bar.setProgressBackgroundTintList(null);
        bar.setProgressDrawable(layers);
    }
}
