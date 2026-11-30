package com.project_t48.t8.design;

import android.content.Context;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DimenRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.annotation.StyleRes;
import androidx.appcompat.widget.AppCompatButton;
import androidx.core.view.ViewCompat;
import androidx.core.widget.TextViewCompat;

import com.google.android.material.chip.ChipGroup;
import com.project_t48.t8.R;

import java.util.List;

/**
 * The v2 pieces of the screens whose rows are built in code (HiF INTERFACE-V2-PARTIES.md, part 4: the search of groups,
 * the other instances), as SurveyViews is for the v1 screens: a glass card, a heading in a micro-card, a text in a v2
 * text style, an action as a micro-card, tags as chips. Their frame is a layout of their own; only the rows that come
 * and go are made here.
 */
public final class GlassViews {

    private GlassViews() {
    }

    /** A text in one of the v2 text styles ({@code R.style.TextAppearance_T8_V2_…}). */
    @NonNull
    public static TextView text(@NonNull Context context, @StyleRes int appearance, @NonNull CharSequence text) {
        final TextView view = new TextView(context);
        TextViewCompat.setTextAppearance(view, appearance);
        view.setText(text);
        return view;
    }

    /** A heading of a list, in a round micro-card; screen readers read it as a heading. */
    @NonNull
    public static TextView heading(@NonNull Context context, @NonNull CharSequence text) {
        final TextView view = text(context, R.style.TextAppearance_T8_V2_Action, text);
        view.setBackground(Look.of(context).micro(true));
        final int horizontal = px(context, R.dimen.v2_space_m);
        final int vertical = px(context, R.dimen.v2_space_xs);
        view.setPadding(horizontal, vertical, horizontal, vertical);
        ViewCompat.setAccessibilityHeading(view, true);
        return view;
    }

    /** A glass card holding a column; {@code pressable} when a touch on it does something. */
    @NonNull
    public static LinearLayout card(@NonNull Context context, boolean pressable) {
        final LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        final Look look = Look.of(context);
        card.setBackground(pressable ? look.pressable(look.card(false)) : look.card(false));
        final int padding = px(context, R.dimen.v2_space_m);
        card.setPadding(padding, padding, padding, padding);
        return card;
    }

    /** An action as a micro-card of {@code kind}, as in the windows. */
    @NonNull
    public static Button action(@NonNull Context context, @StringRes int label, @NonNull WaveWindow.Kind kind) {
        // no style: the theme's button style would tint the glass with the primary colour and add its own sizes
        final Button button = new AppCompatButton(context, null, 0);
        button.setText(label);
        ActionButton.dress(button, kind);
        return button;
    }

    /** Tags as chips of the ambiance, on as many lines as they need; {@code null} without tags. */
    @Nullable
    public static ChipGroup chips(@NonNull Context context, @Nullable List<String> tags) {
        if (tags == null || tags.isEmpty()) return null;
        final ChipGroup group = new ChipGroup(context);
        group.setChipSpacingHorizontal(px(context, R.dimen.v2_space_xs));
        group.setChipSpacingVertical(px(context, R.dimen.v2_space_xs));
        final Look look = Look.of(context);
        final int horizontal = px(context, R.dimen.v2_space_s);
        final int vertical = Math.round(2 * context.getResources().getDisplayMetrics().density);
        for (String tag : tags) {
            if (tag == null || tag.isEmpty()) continue;
            final TextView chip = text(context, R.style.TextAppearance_T8_V2_Small, tag);
            chip.setTextColor(look.color(R.color.v2_text));
            chip.setBackground(look.chip());
            chip.setPadding(horizontal, vertical, horizontal, vertical);
            chip.setMaxLines(1);
            group.addView(chip);
        }
        return group;
    }

    /** Full width, {@code top} above. */
    @NonNull
    public static LinearLayout.LayoutParams wide(@NonNull Context context, @DimenRes int top) {
        final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = px(context, top);
        return params;
    }

    /** As wide as its content, {@code top} above (a heading in its pill). */
    @NonNull
    public static LinearLayout.LayoutParams fitted(@NonNull Context context, @DimenRes int top) {
        final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = px(context, top);
        return params;
    }

    private static int px(@NonNull Context context, @DimenRes int dimen) {
        return context.getResources().getDimensionPixelSize(dimen);
    }
}
