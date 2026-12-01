package com.project_t48.t8.design;

import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;
import androidx.core.widget.TextViewCompat;

import com.project_t48.t8.R;

import java.util.function.IntConsumer;
import java.util.function.IntFunction;

/**
 * « − 7 j + »: a value changed step by step in one micro-card (HiF INTERFACE-V2-PARTIES.md, parts 7 and 8; owner,
 * 2026-12-01: « Puces + − / + », « Comme les événements »), from the include {@code include_stepper}. Each sign fades
 * when it can do nothing more; the value is read again by TalkBack when it changes.
 */
public final class Stepper {

    /** The next value from {@code value}, up or down; the stepper keeps it within its bounds. */
    public interface Step {
        int next(int value, boolean up);
    }

    /** A sign that can do nothing more, as the other steppers. */
    private static final float DISABLED_ALPHA = 0.35f;

    private final Button less;
    private final TextView shown;
    private final Button more;
    private int min;
    private int max;
    private int value;
    private boolean enabled = true;
    private IntFunction<String> format = String::valueOf;
    private Step step = (current, up) -> up ? current + 1 : current - 1;
    private IntConsumer changed = value -> {
    };

    private Stepper(@NonNull View root) {
        final Look look = Look.of(root.getContext());
        root.setBackground(look.micro(false));
        less = root.findViewById(R.id.stepper_less);
        shown = root.findViewById(R.id.stepper_value);
        more = root.findViewById(R.id.stepper_more);
        for (Button sign : new Button[]{less, more}) {
            TextViewCompat.setTextAppearance(sign, R.style.TextAppearance_T8_V2_Title);
            sign.setTextColor(look.color(R.color.v2_text));
            sign.setPadding(0, 0, 0, 0);
            sign.setMinWidth(0);
            sign.setMinimumWidth(0);
            sign.setStateListAnimator(null);
            // the theme's tint would paint the whole micro-card with the primary colour
            ViewCompat.setBackgroundTintList(sign, null);
            sign.setBackground(look.pressable(new ColorDrawable(Color.TRANSPARENT)));
        }
        shown.setTextColor(look.color(R.color.v2_text));
        less.setOnClickListener(v -> set(step.next(value, false)));
        more.setOnClickListener(v -> set(step.next(value, true)));
    }

    /** The stepper of the include {@code root} (its {@code stepper_less}, {@code stepper_value}, {@code stepper_more}). */
    @NonNull
    public static Stepper of(@NonNull View root) {
        return new Stepper(root);
    }

    /** What TalkBack says of each sign. */
    @NonNull
    public Stepper describe(@NonNull CharSequence lessDescription, @NonNull CharSequence moreDescription) {
        less.setContentDescription(lessDescription);
        more.setContentDescription(moreDescription);
        return this;
    }

    /** How the value is written (« 7 j »). */
    @NonNull
    public Stepper format(@NonNull IntFunction<String> format) {
        this.format = format;
        show();
        return this;
    }

    /** How far a sign goes (one by one when not given). */
    @NonNull
    public Stepper step(@NonNull Step step) {
        this.step = step;
        return this;
    }

    /** Told each time the value changes, by a sign or by {@link #set}. */
    @NonNull
    public Stepper onChange(@NonNull IntConsumer changed) {
        this.changed = changed;
        return this;
    }

    /** The bounds, the value kept within them. */
    @NonNull
    public Stepper bounds(int min, int max) {
        this.min = min;
        this.max = Math.max(min, max);
        value = clamp(value);
        show();
        return this;
    }

    /** Sets the value, within the bounds, and tells it. */
    public void set(int value) {
        this.value = clamp(value);
        show();
        changed.accept(this.value);
    }

    public int value() {
        return value;
    }

    /** A stepper that cannot be used (the circle allows nothing yet) fades altogether. */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        show();
    }

    private int clamp(int candidate) {
        return Math.max(min, Math.min(max, candidate));
    }

    private void show() {
        shown.setText(format.apply(value));
        sign(less, enabled && value > min);
        sign(more, enabled && value < max);
        shown.setAlpha(enabled ? 1f : DISABLED_ALPHA);
    }

    private static void sign(@NonNull Button button, boolean usable) {
        button.setEnabled(usable);
        button.setAlpha(usable ? 1f : DISABLED_ALPHA);
    }
}
