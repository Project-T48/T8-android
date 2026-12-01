package com.project_t48.t8.settings;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.project_t48.t8.R;
import com.project_t48.t8.design.AmbianceCouple;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.fonction.fonctionUserPreferences;

/**
 * The row « Ambiance » of the settings (HiF INTERFACE-V2-PARTIES.md, part 6; owner, 2026-12-01): two swatches, the
 * colour of the dark mode and the one of the light mode; a touch opens {@link AmbianceWindow}. Not kept by the store
 * of the screen: the window writes the couple itself.
 */
public final class AmbiancePreference extends Preference {

    @Nullable
    private View dark;
    @Nullable
    private View light;

    public AmbiancePreference(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setWidgetLayoutResource(R.layout.preference_ambiance_swatches);
        setPersistent(false);
    }

    @Override
    public void onBindViewHolder(@NonNull PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        dark = holder.findViewById(R.id.ambiance_swatch_dark);
        light = holder.findViewById(R.id.ambiance_swatch_light);
        show();
    }

    /** Shows the couple kept (after the window saved it, too). */
    public void show() {
        if (dark == null || light == null) return;
        final Context context = getContext();
        dark.setBackground(swatch(context, shown(context, true)));
        light.setBackground(swatch(context, shown(context, false)));
    }

    /** The colour of the ambiance of a mode, as the screens of that mode show it. */
    static int shown(@NonNull Context context, boolean dark) {
        return AmbianceCouple.resolve(fonctionUserPreferences.getAmbiance(dark),
                fonctionUserPreferences.getChosenColorTheme(),
                context.getColor(dark ? R.color.v2_ambiance_default_dark : R.color.v2_ambiance_default_light));
    }

    /** A round swatch of {@code color}, ringed by the hairline of the mode. */
    @NonNull
    static GradientDrawable swatch(@NonNull Context context, int color) {
        final GradientDrawable swatch = new GradientDrawable();
        swatch.setShape(GradientDrawable.OVAL);
        swatch.setColor(color);
        swatch.setStroke(context.getResources().getDimensionPixelSize(R.dimen.v2_hairline),
                Look.of(context).color(R.color.v2_hairline));
        return swatch;
    }
}
