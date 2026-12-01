package com.project_t48.t8.settings;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.design.GlassDrawable;
import com.project_t48.t8.design.Look;

/**
 * The glass cards of the settings (HiF INTERFACE-V2-PARTIES.md, part 6; owner, 2026-12-01: « Cartes par section »): one
 * card behind the rows of each section, under the pill of its title, the screen's gutter on both sides.
 *
 * <p>A section is found from the views only: its title is laid by {@code pref_v2_category} (root
 * {@code settings_category}), its rows follow until the next title. A section cut by the edge of the screen has its
 * card drawn past that edge, so that its rounded corners show only where the section really begins or ends.
 */
final class SettingsCards extends RecyclerView.ItemDecoration {

    @NonNull
    private final GlassDrawable card;
    /** The gutter of the screen, on both sides. */
    private final int gutter;
    /** The space above the title of a section, but the first. */
    private final int gap;
    /** How far a card cut by the edge of the screen is drawn past it: more than its radius. */
    private final int overflow;

    SettingsCards(@NonNull Context context) {
        card = Look.of(context).card(false);
        gutter = context.getResources().getDimensionPixelSize(R.dimen.v2_space_l);
        gap = context.getResources().getDimensionPixelSize(R.dimen.v2_space_l);
        overflow = 4 * context.getResources().getDimensionPixelSize(R.dimen.v2_space_l);
    }

    /** Is {@code view} the title of a section? */
    static boolean isTitle(@NonNull View view) {
        return view.getId() == R.id.settings_category;
    }

    @Override
    public void getItemOffsets(@NonNull Rect out, @NonNull View view, @NonNull RecyclerView parent,
                               @NonNull RecyclerView.State state) {
        final int position = parent.getChildAdapterPosition(view);
        if (position == RecyclerView.NO_POSITION) return;
        out.left = gutter;
        out.right = gutter;
        if (isTitle(view) && position > 0) out.top = gap;
        if (position == state.getItemCount() - 1) out.bottom = gutter;
    }

    @Override
    public void onDraw(@NonNull Canvas canvas, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
        final int count = parent.getChildCount();
        boolean open = false;
        int left = 0, top = 0, right = 0, bottom = 0;
        for (int i = 0; i < count; i++) {
            final View child = parent.getChildAt(i);
            final int position = parent.getChildAdapterPosition(child);
            if (position == RecyclerView.NO_POSITION) continue;
            if (isTitle(child)) {
                if (open) draw(canvas, left, top, right, bottom);
                open = false;
                continue;
            }
            final int shift = Math.round(child.getTranslationY());
            if (!open) {
                open = true;
                left = child.getLeft();
                right = child.getRight();
                // the first row seen right under its title starts the card; otherwise the section began above
                final boolean afterTitle = i > 0 && isTitle(parent.getChildAt(i - 1));
                top = child.getTop() + shift - (afterTitle || position == 0 ? 0 : overflow);
            }
            final boolean lastSeen = i == count - 1;
            bottom = child.getBottom() + shift
                    + (lastSeen && position < state.getItemCount() - 1 ? overflow : 0);
        }
        if (open) draw(canvas, left, top, right, bottom);
    }

    private void draw(@NonNull Canvas canvas, int left, int top, int right, int bottom) {
        card.setBounds(left, top, right, bottom);
        card.draw(canvas);
    }
}
