package com.project_t48.t8.instances;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.client.ClientVersion;
import com.project_t48.t8.fonction.fonctionCommonDownloadBitmap;
import com.project_t48.t8.survey.SurveyViews;

/**
 * The identity of an instance as T8 shows it (HiF beta-61, owner, 2026-11-17): its logo, its name (or its host when it
 * gave none) and its description, in one row. The logo is public: read without any token.
 */
public final class InstanceIdentityView {

    private static final int LOGO_DP = 48;

    private InstanceIdentityView() {
    }

    /** The row of {@code server}: its logo, {@code title} and its description when it gave one. */
    @NonNull
    public static View of(@NonNull Context context, @Nullable String server, @NonNull CharSequence title) {
        return of(context, InstanceProfiles.of(server), title);
    }

    /** The row of an identity: its logo, {@code title} and its description when it gave one. */
    @NonNull
    public static View of(@NonNull Context context, @NonNull InstanceProfiles.Known known, @NonNull CharSequence title) {
        final LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        if (!known.logoUrl().isEmpty()) {
            final ImageView logo = new ImageView(context);
            logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
            logo.setContentDescription(known.name().isEmpty() ? title : known.name());
            final int side = SurveyViews.dp(context, LOGO_DP);
            final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(side, side);
            params.setMarginEnd(SurveyViews.dp(context, 12));
            row.addView(logo, params);
            showLogo(logo, known.logoUrl());
        }
        final LinearLayout texts = SurveyViews.column(context);
        texts.addView(SurveyViews.heading(context, title));
        if (!known.description().isEmpty()) texts.addView(SurveyViews.text(context, known.description()));
        row.addView(texts, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }

    /** Shows a logo; nothing (the view hidden) when it cannot be read. */
    public static void showLogo(@NonNull ImageView view, @NonNull String url) {
        if (url.isEmpty()) {
            view.setVisibility(View.GONE);
            return;
        }
        view.setVisibility(View.VISIBLE);
        new fonctionCommonDownloadBitmap(view.getContext().getApplicationContext())
                .glide(url, ClientVersion.with(null))
                .into(view);
    }

    /** What a list shows of an instance: its name when it gave one, otherwise its host. */
    @NonNull
    public static String title(@NonNull String server) {
        return InstanceProfiles.titleOf(InstanceProfiles.name(server), InstanceChoices.label(server));
    }
}
