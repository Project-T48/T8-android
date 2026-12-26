package com.project_t48.t8.design;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.StateListDrawable;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.SwitchCompat;

import com.google.android.material.materialswitch.MaterialSwitch;
import com.project_t48.t8.R;

/**
 * The switch of T9, as on the web (vaadinUi {@code form.css}, « TOGGLE SWITCH »; part 6, owner 2026-12-01: everywhere
 * in T8): a pill track of {@value #TRACK_WIDTH_DP} × {@value #TRACK_HEIGHT_DP} dp, neutral with its border when off,
 * the ambiance when on; a knob of {@value #KNOB_DP} dp, {@value #KNOB_INSET_DP} dp from the edge, white when off, black
 * or white when on, whichever reads on the ambiance (accent-contrast on the web). Disabled, the switch is pale (half
 * opacity), as on the web.
 */
public final class T9Switch {

    static final int TRACK_WIDTH_DP = 44;
    static final int TRACK_HEIGHT_DP = 24;
    static final int KNOB_DP = 18;
    static final int KNOB_INSET_DP = 2;
    /** Half opacity, for a disabled switch. */
    static final int DISABLED_ALPHA = 0x80;

    private T9Switch() {
    }

    /** Dresses {@code view} (a {@code SwitchCompat}, a {@code MaterialSwitch}) as the switch of T9. */
    public static void dress(@NonNull SwitchCompat view) {
        final Context context = view.getContext();
        final Look look = Look.of(context);
        final float density = context.getResources().getDisplayMetrics().density;
        final int accent = look.ambiance().accent();
        final int track = look.color(R.color.v2_switch_track);
        final int border = look.color(R.color.v2_switch_track_border);

        final StateListDrawable tracks = new StateListDrawable();
        tracks.addState(new int[]{-android.R.attr.state_enabled, android.R.attr.state_checked},
                pill(Ambiance.withAlpha(accent, DISABLED_ALPHA), Ambiance.withAlpha(accent, DISABLED_ALPHA), density));
        tracks.addState(new int[]{-android.R.attr.state_enabled},
                pill(Ambiance.withAlpha(track, DISABLED_ALPHA), Ambiance.withAlpha(border, DISABLED_ALPHA), density));
        tracks.addState(new int[]{android.R.attr.state_checked}, pill(accent, accent, density));
        tracks.addState(new int[]{}, pill(track, border, density));

        final StateListDrawable thumb = new StateListDrawable();
        thumb.addState(new int[]{android.R.attr.state_checked}, knob(look.ambiance().onAccent(), density));
        thumb.addState(new int[]{}, knob(look.color(R.color.v2_switch_knob), density));

        if (view instanceof MaterialSwitch material) {
            material.setTrackDecorationDrawable(null);
            material.setThumbIconDrawable(null);
        }
        view.setTrackTintList(null);
        view.setThumbTintList(null);
        view.setTrackDrawable(tracks);
        view.setThumbDrawable(thumb);
        view.setShowText(false);
        view.setSwitchMinWidth(px(TRACK_WIDTH_DP, density));
    }

    @NonNull
    private static InsetDrawable knob(int color, float density) {
        final GradientDrawable knob = new GradientDrawable();
        knob.setShape(GradientDrawable.OVAL);
        knob.setColor(color);
        knob.setSize(px(KNOB_DP, density), px(KNOB_DP, density));
        // 2 dp from the sides, centred in the height: the knob drawable is 22 × 24 dp, two of them make the 44 dp track
        final int side = px(KNOB_INSET_DP, density);
        final int top = px((TRACK_HEIGHT_DP - KNOB_DP) / 2f, density);
        return new InsetDrawable(knob, side, top, side, top);
    }

    @NonNull
    private static GradientDrawable pill(int fill, int stroke, float density) {
        final GradientDrawable pill = new GradientDrawable();
        pill.setShape(GradientDrawable.RECTANGLE);
        pill.setCornerRadius(px(TRACK_HEIGHT_DP, density) / 2f);
        pill.setColor(fill);
        pill.setStroke(Math.max(1, px(1, density)), stroke);
        pill.setSize(px(TRACK_WIDTH_DP, density), px(TRACK_HEIGHT_DP, density));
        return pill;
    }

    private static int px(float dp, float density) {
        return Math.round(dp * density);
    }
}
