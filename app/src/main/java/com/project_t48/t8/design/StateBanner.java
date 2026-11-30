package com.project_t48.t8.design;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.RippleDrawable;
import android.util.AttributeSet;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatButton;
import androidx.core.view.ViewCompat;
import androidx.core.widget.TextViewCompat;

import com.project_t48.t8.R;

/**
 * The one state banner of T8 (HiF INTERFACE-V2.md §1.5, INTERFACE-V2-PARTIES.md part 1): what a screen or a list is
 * waiting for, or why it shows nothing. A card of strong glass laid at the top of what it speaks for, with an icon, one
 * to three lines of text and at most one action (« Réessayer » after an error).
 *
 * <p>It starts hidden and says nothing until {@link #show}. Screen readers read each new state as it comes (an error at
 * once, the others when they are free).
 */
public final class StateBanner extends LinearLayout {

    /** What the banner says. */
    public enum Kind {
        /** Something is on its way: a spinning circle instead of an icon. */
        LOADING(0),
        /** There is nothing to show here. */
        EMPTY(R.drawable.info),
        /** It failed: bordered and drawn in the error colour; its action is « Réessayer ». */
        ERROR(R.drawable.error),
        /** Things wait to be sent (no network, the server is away). */
        PENDING(R.drawable.update),
        /** The server is in maintenance. */
        MAINTENANCE(R.drawable.build),
        /** Some of the content is hidden on purpose (the reported groups of a list). */
        HIDDEN(R.drawable.report);

        @DrawableRes
        final int icon;

        Kind(@DrawableRes int icon) {
            this.icon = icon;
        }
    }

    /** The text of a banner stays within this many lines. */
    static final int MAX_LINES = 3;

    private final ProgressBar progress;
    private final ImageView icon;
    private final TextView text;
    private final Button action;
    @Nullable
    private Kind kind;

    public StateBanner(@NonNull Context context) {
        this(context, null);
    }

    public StateBanner(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        final int space = px(R.dimen.v2_space_m);
        setPadding(space, px(R.dimen.v2_space_s), px(R.dimen.v2_space_s), px(R.dimen.v2_space_s));
        setMinimumHeight(px(R.dimen.v2_touch));
        setVisibility(GONE);

        final int side = px(R.dimen.v2_icon);
        progress = new ProgressBar(context, null, android.R.attr.progressBarStyleSmall);
        progress.setIndeterminate(true);
        progress.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        addView(progress, new LayoutParams(side, side));

        icon = new ImageView(context);
        icon.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        addView(icon, new LayoutParams(side, side));

        text = new TextView(context);
        TextViewCompat.setTextAppearance(text, R.style.TextAppearance_T8_V2_Body);
        text.setMaxLines(MAX_LINES);
        text.setEllipsize(TextUtils.TruncateAt.END);
        final LayoutParams textParams = new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        textParams.leftMargin = space;
        textParams.rightMargin = space;
        textParams.topMargin = px(R.dimen.v2_space_xs);
        textParams.bottomMargin = px(R.dimen.v2_space_xs);
        addView(text, textParams);

        // no style: the theme's button style would tint the glass with the primary colour (as in WaveWindow)
        action = new AppCompatButton(context, null, 0);
        action.setAllCaps(false);
        TextViewCompat.setTextAppearance(action, R.style.TextAppearance_T8_V2_Action);
        action.setMinHeight(px(R.dimen.v2_touch));
        action.setMinimumHeight(px(R.dimen.v2_touch));
        action.setPadding(px(R.dimen.v2_space_l), 0, px(R.dimen.v2_space_l), 0);
        action.setStateListAnimator(null);
        action.setVisibility(GONE);
        addView(action, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private int px(int dimen) {
        return getResources().getDimensionPixelSize(dimen);
    }

    /** Shows {@code message} as {@code kind}, without an action. */
    public void show(@NonNull Kind kind, @NonNull CharSequence message) {
        show(kind, message, null, null);
    }

    /**
     * Shows {@code message} as {@code kind}. The look (mode, ambiance) is read now, as for a window.
     *
     * @param actionLabel the one action (« Réessayer » after an error), or {@code null} for none
     * @param onAction    what it does; the banner stays until its owner says otherwise
     */
    public void show(@NonNull Kind kind, @NonNull CharSequence message, @Nullable CharSequence actionLabel,
                     @Nullable Runnable onAction) {
        // a list asks again at each of its changes: the same state is neither redrawn nor read again
        if (kind == this.kind && getVisibility() == VISIBLE && actionLabel == null && onAction == null
                && action.getVisibility() == GONE && TextUtils.equals(message, text.getText())) {
            return;
        }
        final Look look = Look.of(getContext());
        this.kind = kind;
        final boolean error = kind == Kind.ERROR;
        setBackground(look.notice(error));
        final int tint = error ? look.color(R.color.v2_error) : look.ambiance().accent();

        final boolean loading = kind == Kind.LOADING;
        progress.setVisibility(loading ? VISIBLE : GONE);
        progress.setIndeterminateTintList(ColorStateList.valueOf(look.ambiance().accent()));
        icon.setVisibility(loading ? GONE : VISIBLE);
        if (!loading) {
            icon.setImageResource(kind.icon);
            icon.setImageTintList(ColorStateList.valueOf(tint));
        }

        text.setTextColor(look.color(R.color.v2_text));
        text.setText(message);

        if (actionLabel != null && onAction != null) {
            action.setText(actionLabel);
            action.setTextColor(look.color(R.color.v2_text));
            action.setBackground(new RippleDrawable(
                    ColorStateList.valueOf(Ambiance.withAlpha(look.ambiance().accent(), 0x40)),
                    look.action(WaveWindow.Kind.MAIN), null));
            action.setOnClickListener(v -> onAction.run());
            action.setVisibility(VISIBLE);
        } else {
            action.setOnClickListener(null);
            action.setVisibility(GONE);
        }

        ViewCompat.setAccessibilityLiveRegion(this, error ? ViewCompat.ACCESSIBILITY_LIVE_REGION_ASSERTIVE
                : ViewCompat.ACCESSIBILITY_LIVE_REGION_POLITE);
        setVisibility(VISIBLE);
    }

    /** Hides the banner: there is nothing to say any more. */
    public void hide() {
        kind = null;
        action.setOnClickListener(null);
        setVisibility(GONE);
    }

    /** What the banner says now, or {@code null} when it is hidden. */
    @Nullable
    public Kind kind() {
        return kind;
    }

}
