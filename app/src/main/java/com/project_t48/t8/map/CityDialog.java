package com.project_t48.t8.map;

import android.content.Context;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.project_t48.t8.R;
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
        final LinearLayout column = SurveyViews.column(context);
        final int padding = SurveyViews.dp(context, 16);
        column.setPadding(padding, padding / 2, padding, 0);
        final TextView label = SurveyViews.text(context, "");
        final ImageView image = new ImageView(context);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setContentDescription(context.getString(R.string.city_map_description));
        column.addView(label);
        column.addView(image, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                SurveyViews.dp(context, 140)));
        MiniMap.show(image, label, city, prefix);
        new AlertDialog.Builder(context).setTitle(title).setView(column)
                .setPositiveButton(android.R.string.ok, null).show();
    }
}
