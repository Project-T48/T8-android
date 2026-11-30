package com.project_t48.t8.design;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;
import androidx.core.widget.TextViewCompat;

import com.project_t48.t8.R;

/**
 * An action as a micro-card (HiF INTERFACE-V2-PARTIES.md, parts 1 and 2): the actions of a window
 * ({@link WaveWindow#action}) and the buttons of a v2 screen are dressed here, the same everywhere. The main one is
 * bordered and tinted by the ambiance, a destructive one by the error colour (its text too), the others neutral.
 */
public final class ActionButton {

    /** A disabled action keeps its place and fades (a disabled control has no contrast to keep). */
    static final int DISABLED_ALPHA = 0x80;
    /** The touch of the ambiance under the finger. */
    static final int RIPPLE_ALPHA = 0x40;

    private ActionButton() {
    }

    /**
     * Dresses {@code button} as an action of {@code kind}: its micro-card, its text, its size. Any style or tint the
     * theme gave it is replaced.
     */
    @NonNull
    public static Button dress(@NonNull Button button, @NonNull WaveWindow.Kind kind) {
        final Context context = button.getContext();
        final Look look = Look.of(context);
        final Resources resources = context.getResources();
        button.setAllCaps(false);
        TextViewCompat.setTextAppearance(button, R.style.TextAppearance_T8_V2_Action);
        final int text = look.color(kind == WaveWindow.Kind.DESTRUCTIVE ? R.color.v2_error : R.color.v2_text);
        button.setTextColor(new ColorStateList(new int[][]{{-android.R.attr.state_enabled}, {}},
                new int[]{Ambiance.withAlpha(text, DISABLED_ALPHA), text}));
        button.setGravity(Gravity.CENTER);
        final int touch = resources.getDimensionPixelSize(R.dimen.v2_touch);
        button.setMinHeight(touch);
        button.setMinimumHeight(touch);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        final int horizontal = resources.getDimensionPixelSize(R.dimen.v2_space_l);
        final int vertical = resources.getDimensionPixelSize(R.dimen.v2_space_m);
        button.setPadding(horizontal, vertical, horizontal, vertical);
        button.setStateListAnimator(null);
        button.setFocusable(true);
        // the theme's tint would paint the whole micro-card with the primary colour
        ViewCompat.setBackgroundTintList(button, null);
        button.setBackground(new RippleDrawable(
                ColorStateList.valueOf(Ambiance.withAlpha(look.ambiance().accent(), RIPPLE_ALPHA)), look.action(kind),
                null));
        return button;
    }
}
