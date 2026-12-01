package com.project_t48.t8.instances;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.client.ClientVersion;
import com.project_t48.t8.design.GlassViews;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.fonction.fonctionCommonDownloadBitmap;

/**
 * The identity of an instance as T8 shows it (HiF beta-61, owner, 2026-11-17): its logo, its name (or its host when it
 * gave none) and its description, in one row. The logo is public: read without any token.
 *
 * <p>v2 (HiF INTERFACE-V2-PARTIES.md, part 9; owner, 2026-12-01: « Cartes + puces »): the logo round on a micro-card,
 * the name as a title, the host in a micro-card when one is given, the description below.
 */
public final class InstanceIdentityView {

    private static final int LOGO_DP = 48;

    private InstanceIdentityView() {
    }

    /** The row of {@code server}: its logo, {@code title} and its description when it gave one. */
    @NonNull
    public static View of(@NonNull Context context, @Nullable String server, @NonNull CharSequence title) {
        return of(context, InstanceProfiles.of(server), title, null);
    }

    /** The row of an identity: its logo, {@code title} and its description when it gave one. */
    @NonNull
    public static View of(@NonNull Context context, @NonNull InstanceProfiles.Known known, @NonNull CharSequence title) {
        return of(context, known, title, null);
    }

    /** The row of {@code server}, {@code host} in a micro-card under its name. */
    @NonNull
    public static View of(@NonNull Context context, @Nullable String server, @NonNull CharSequence title,
                          @Nullable CharSequence host) {
        return of(context, InstanceProfiles.of(server), title, host);
    }

    @NonNull
    private static View of(@NonNull Context context, @NonNull InstanceProfiles.Known known, @NonNull CharSequence title,
                           @Nullable CharSequence host) {
        final Look look = Look.of(context);
        final LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        if (!known.logoUrl().isEmpty()) {
            final ImageView logo = new ImageView(context);
            logo.setScaleType(ImageView.ScaleType.CENTER_CROP);
            logo.setContentDescription(known.name().isEmpty() ? title : known.name());
            logo.setBackground(look.micro(true));
            Look.round(logo);
            final int side = Math.round(LOGO_DP * context.getResources().getDisplayMetrics().density);
            final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(side, side);
            params.setMarginEnd(context.getResources().getDimensionPixelSize(R.dimen.v2_space_m));
            row.addView(logo, params);
            showLogo(logo, known.logoUrl());
        }
        final LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(LinearLayout.VERTICAL);
        final TextView name = GlassViews.text(context, R.style.TextAppearance_T8_V2_Title, title);
        name.setTextColor(look.color(R.color.v2_text));
        texts.addView(name);
        if (host != null && host.length() > 0) {
            final TextView pill = GlassViews.text(context, R.style.TextAppearance_T8_V2_Small, host);
            pill.setTextColor(look.color(R.color.v2_text));
            pill.setBackground(look.micro(true));
            final int horizontal = context.getResources().getDimensionPixelSize(R.dimen.v2_space_s);
            final int vertical = Math.round(2 * context.getResources().getDisplayMetrics().density);
            pill.setPadding(horizontal, vertical, horizontal, vertical);
            texts.addView(pill, GlassViews.fitted(context, R.dimen.v2_space_xs));
        }
        if (!known.description().isEmpty()) {
            final TextView description = GlassViews.text(context, R.style.TextAppearance_T8_V2_Small, known.description());
            description.setTextColor(look.color(R.color.v2_text_secondary));
            texts.addView(description, GlassViews.wide(context, R.dimen.v2_space_xs));
        }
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
