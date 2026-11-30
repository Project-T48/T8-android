package com.project_t48.t8.design;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;
import androidx.core.widget.TextViewCompat;

import com.project_t48.t8.R;

/**
 * A v2 field (HiF INTERFACE-V2-PARTIES.md, part 2): a micro-card with the lit edge of the T9 design system
 * ({@link EdgeDrawable}), as the fields of the web interfaces. Every field of a v2 view is dressed here: those of a
 * window ({@link WaveWindow#field}), of the entry screens, then of every part.
 */
public final class EdgeField {

    private EdgeField() {
    }

    /** Dresses {@code field}: its box, its texts, its edge lit while it has the keyboard. */
    @NonNull
    public static EdgeDrawable dress(@NonNull EditText field) {
        final Context context = field.getContext();
        final Look look = Look.of(context);
        final EdgeDrawable box = new EdgeDrawable(look.color(R.color.v2_micro), look.color(R.color.v2_border_input),
                look.color(R.color.v2_wave_blue), look.color(R.color.v2_wave_red), look.color(R.color.v2_error_edge),
                context.getResources().getDimension(R.dimen.v2_edge),
                context.getResources().getDimension(R.dimen.v2_radius_micro));
        // the theme's tint would colour the whole box, its edge with it
        ViewCompat.setBackgroundTintList(field, null);
        field.setBackground(box);
        TextViewCompat.setTextAppearance(field, R.style.TextAppearance_T8_V2_Body);
        field.setHintTextColor(look.color(R.color.v2_text_secondary));
        final int inner = context.getResources().getDimensionPixelSize(R.dimen.v2_space_m);
        field.setPadding(inner, inner, inner, inner);
        field.setMinHeight(context.getResources().getDimensionPixelSize(R.dimen.v2_touch));
        box.setState(field.hasFocus() ? EdgeDrawable.State.LIT : EdgeDrawable.State.REST);
        field.setOnFocusChangeListener((view, focused) -> {
            if (box.state() == EdgeDrawable.State.INVALID && !focused) return;
            box.setState(focused ? EdgeDrawable.State.LIT : EdgeDrawable.State.REST);
        });
        // a change of the text (typed, or chosen as a date) is a new answer: the field is no longer marked invalid
        field.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                if (box.state() == EdgeDrawable.State.INVALID) invalid(field, false);
            }
        });
        return box;
    }

    /**
     * Marks {@code field} invalid (a steady red edge) or valid again; typing in it lights it again. The reason is said
     * next to the field, never by the colour alone.
     */
    public static void invalid(@NonNull EditText field, boolean invalid) {
        if (!(field.getBackground() instanceof EdgeDrawable box)) return;
        box.setState(invalid ? EdgeDrawable.State.INVALID
                : field.hasFocus() ? EdgeDrawable.State.LIT : EdgeDrawable.State.REST);
    }
}
