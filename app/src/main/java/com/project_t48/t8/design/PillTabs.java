package com.project_t48.t8.design;

import android.content.Context;
import android.graphics.Color;

import androidx.annotation.NonNull;

import com.google.android.material.tabs.TabLayout;
import com.project_t48.t8.R;

/**
 * Tabs as pills (HiF INTERFACE-V2-PARTIES.md, part 2; owner, 2026-11-30: « Onglets en pastilles »): a round micro-card
 * holds the tabs, and the chosen one is a pill of glass touched by the ambiance that slides from tab to tab.
 */
public final class PillTabs {

    private PillTabs() {
    }

    /** Dresses {@code tabs}: its track, its sliding pill, its texts. */
    public static void dress(@NonNull TabLayout tabs) {
        final Context context = tabs.getContext();
        final Look look = Look.of(context);
        tabs.setBackground(look.micro(true));
        final int inset = context.getResources().getDimensionPixelSize(R.dimen.v2_space_xs);
        tabs.setPadding(inset, inset, inset, inset);
        // a transparent colour is read by Material as no tint: the theme's colour would paint the pill flat
        tabs.setSelectedTabIndicatorColor(Color.TRANSPARENT);
        tabs.setSelectedTabIndicator(look.chosenPill());
        tabs.setSelectedTabIndicatorGravity(TabLayout.INDICATOR_GRAVITY_STRETCH);
        tabs.setTabIndicatorFullWidth(true);
        // the pill that slides is the answer to the touch; a square ripple would overflow the round track
        tabs.setTabRippleColor(null);
        tabs.setTabTextColors(look.color(R.color.v2_text_secondary), look.color(R.color.v2_text));
    }
}
