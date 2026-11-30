package com.project_t48.t8.map;

import android.content.Context;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.TextViewCompat;

import com.project_t48.t8.R;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.survey.SurveyViews;
import com.projectt48.T6.model.modelCity;

/**
 * A small window that shows a city and its mini-map (HiF CARTE.md §3.3): one's own city from the Settings, the city of
 * another account from its card. Nothing to do in it but close it.
 */
public final class CityDialog {

    private CityDialog() {
    }

    public static void show(@NonNull Context context, @NonNull CharSequence title, @Nullable modelCity city,
                            @Nullable String prefix) {
        final WaveWindow window = WaveWindow.create(context).title(title);
        final Context themed = window.inflater().getContext();
        final LinearLayout column = SurveyViews.column(themed);
        final TextView label = new TextView(themed);
        TextViewCompat.setTextAppearance(label, R.style.TextAppearance_T8_V2_Body);
        final ImageView image = new ImageView(themed);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setContentDescription(context.getString(R.string.city_map_description));
        column.addView(label);
        column.addView(image, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                SurveyViews.dp(context, 140)));
        MiniMap.show(image, label, city, prefix);
        window.add(column);
        window.action(android.R.string.ok, WaveWindow.Kind.NEUTRAL, null);
        window.show("ville : carte");
    }
}
