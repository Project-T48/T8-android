package com.project_t48.t8.design;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.TransitionDrawable;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.AppCompatButton;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.TextViewCompat;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.WindowDialogs;

import java.util.function.Consumer;

/**
 * The v2 window (HiF INTERFACE-V2-PARTIES.md, part 1, from the owner's boards of 2026-11-30): on the frozen, blurred
 * screen under the veil, a card of strongly grained glass; at its head the wave in the ambiance with the title in its
 * pill; then the content, which alone scrolls (rule §6); then the actions, as micro-cards, stacked: the main one in the
 * ambiance, a destructive one in the error colour, never in the ambiance.
 *
 * <p>Every confirmation, information and choice window of T8 is built here. The window is an {@link AlertDialog}, so
 * the screens keep showing and closing it as before ({@code activityBase.showDialog}, {@code SafeDialog},
 * {@link WindowDialogs}); only its view is T8's: the dialog lays its own layout, then this one replaces it.
 *
 * <p>From the bubble (no activity), the window is an overlay ({@link WindowDialogs#applyWindowType}) and nothing may be
 * copied of the other applications: the veil stays alone behind the card (BULLE-V2.md Q3).
 */
public final class WaveWindow {

    private static final String TAG = "T8Look";

    /** What an action does, which gives it its look. */
    public enum Kind {
        /** The action the window is for: bordered and tinted by the ambiance. */
        MAIN,
        /** Any other choice, closing included. */
        NEUTRAL,
        /** Leave, delete, block, report, quit: the error colour. */
        DESTRUCTIVE
    }

    /** The colour of the wave. */
    public enum Tone {
        /** The ambiance the user chose: every window but errors. */
        AMBIANCE,
        /** The error colour: a window that tells something failed. */
        ERROR
    }

    private final Context context;
    private final Look look;
    private final WaveDialog dialog;
    private final View root;
    private final ViewGroup card;
    private final TextView title;
    private final WaveView wave;
    private final ViewGroup content;
    private final LinearLayout actions;
    private final LayoutInflater inflater;
    private boolean cancelable = true;

    private WaveWindow(@NonNull Context context) {
        this.context = context;
        dialog = new WaveDialog(context);
        inflater = LayoutInflater.from(dialog.getContext());
        look = Look.of(dialog.getContext());
        root = inflater.inflate(R.layout.window_wave, null, false);
        card = root.findViewById(R.id.wave_card);
        title = root.findViewById(R.id.wave_title);
        wave = root.findViewById(R.id.wave_head);
        content = root.findViewById(R.id.wave_content);
        actions = root.findViewById(R.id.wave_actions);
        card.setBackground(look.window());
        card.setClipToOutline(true);
        title.setBackground(look.micro(true));
        ViewCompat.setAccessibilityHeading(title, true);
        // a touch beside the card closes a window that may be closed, as outside a dialog before
        root.setOnClickListener(v -> {
            if (cancelable) dialog.cancel();
        });
        // the card stays clear of the bars, the cutout and the keyboard: the scroll view shrinks, never the actions
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            final Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
        dialog.root = root;
        dialog.card = card;
        dialog.look = look;
        dialog.owner = activityOf(context);
    }

    /** A new window, opened from {@code context} (a screen, or the bubble). */
    @NonNull
    public static WaveWindow create(@NonNull Context context) {
        return new WaveWindow(context);
    }

    /** The window's title, in its pill on the wave; screen readers read it as the window's name. */
    @NonNull
    public WaveWindow title(@NonNull CharSequence text) {
        title.setText(text);
        dialog.setTitle(text);
        return this;
    }

    @NonNull
    public WaveWindow title(@StringRes int text) {
        return title(context.getText(text));
    }

    @NonNull
    public WaveWindow tone(@NonNull Tone tone) {
        if (tone == Tone.ERROR) {
            final int error = look.color(R.color.v2_error);
            wave.colors(Ambiance.withAlpha(error, Ambiance.WAVE_TOP_ALPHA), Ambiance.withAlpha(error, Ambiance.WAVE_EDGE_ALPHA));
        }
        return this;
    }

    /** The inflater of the window: its content takes the v2 theme from it. */
    @NonNull
    public LayoutInflater inflater() {
        return inflater;
    }

    /** Lays {@code layout} as the content and hands it back to be filled. */
    @NonNull
    public View content(@LayoutRes int layout) {
        final View view = inflater.inflate(layout, content, false);
        content(view);
        return view;
    }

    /** Lays {@code view} as the content (only the content scrolls). */
    @NonNull
    public WaveWindow content(@NonNull View view) {
        content.removeAllViews();
        content.addView(view);
        return this;
    }

    /** False for a window that only closes through its actions (a choice to make, a countdown). */
    @NonNull
    public WaveWindow cancelable(boolean cancelable) {
        this.cancelable = cancelable;
        dialog.setCancelable(cancelable);
        return this;
    }

    /**
     * Adds an action under the content, below the ones added before.
     *
     * @param onClick what it does, given the window; {@code null} closes the window
     * @return the action's button (a caller may hide it while a request runs)
     */
    @NonNull
    public Button action(@NonNull CharSequence label, @NonNull Kind kind, @Nullable Consumer<AlertDialog> onClick) {
        // no style: the theme's button style would tint the glass with the primary colour and add its own sizes
        final Button button = new AppCompatButton(dialog.getContext(), null, 0);
        button.setText(label);
        button.setAllCaps(false);
        TextViewCompat.setTextAppearance(button, R.style.TextAppearance_T8_V2_Action);
        if (kind == Kind.DESTRUCTIVE) button.setTextColor(look.color(R.color.v2_error));
        button.setGravity(Gravity.CENTER);
        final int touch = context.getResources().getDimensionPixelSize(R.dimen.v2_touch);
        button.setMinHeight(touch);
        button.setMinimumHeight(touch);
        final int horizontal = context.getResources().getDimensionPixelSize(R.dimen.v2_space_l);
        final int vertical = context.getResources().getDimensionPixelSize(R.dimen.v2_space_m);
        button.setPadding(horizontal, vertical, horizontal, vertical);
        button.setStateListAnimator(null);
        button.setFocusable(true);
        button.setBackground(new RippleDrawable(
                ColorStateList.valueOf(Ambiance.withAlpha(look.ambiance().accent(), 0x40)), look.action(kind), null));
        button.setOnClickListener(v -> {
            if (onClick != null) onClick.accept(dialog);
            else dialog.cancel();
        });
        final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        if (actions.getChildCount() > 0) params.topMargin = context.getResources().getDimensionPixelSize(R.dimen.v2_space_s);
        actions.addView(button, params);
        return button;
    }

    @NonNull
    public Button action(@StringRes int label, @NonNull Kind kind, @Nullable Consumer<AlertDialog> onClick) {
        return action(context.getText(label), kind, onClick);
    }

    /**
     * The window, ready to be shown by the screen ({@code show()}, {@code activityBase.showDialog}, {@code SafeDialog}).
     * From the bubble it is already an overlay window.
     */
    @NonNull
    public AlertDialog build() {
        if (actions.getChildCount() == 0) actions.setVisibility(View.GONE);
        WindowDialogs.applyWindowType(dialog, context);
        return dialog;
    }

    /** The activity behind a context (screens wrap it in themes), or {@code null} for the bubble and services. */
    @Nullable
    static Activity activityOf(@Nullable Context context) {
        Context current = context;
        while (current instanceof ContextWrapper wrapper) {
            if (current instanceof Activity activity) return activity;
            final Context base = wrapper.getBaseContext();
            if (base == current) return null;
            current = base;
        }
        return null;
    }

    /**
     * The dialog behind a v2 window: an {@link AlertDialog} for the screens, whose view is replaced by T8's once the
     * dialog laid its own, and whose window fills the screen with the frozen screen behind the card.
     */
    private static final class WaveDialog extends AlertDialog {

        View root;
        View card;
        Look look;
        @Nullable
        Activity owner;

        WaveDialog(@NonNull Context context) {
            super(context, R.style.Theme_T8_V2_Window);
        }

        @SuppressLint("WrongConstant")
        @Override
        protected void onCreate(@Nullable Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            // AlertDialog laid its title, message and buttons panels (all empty): the v2 view takes their place
            setContentView(root);
            final Window window = getWindow();
            if (window == null) return;
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                    | WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            window.getAttributes().layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                window.setStatusBarColor(Color.TRANSPARENT);
                window.setNavigationBarColor(Color.TRANSPARENT);
            }
            WindowCompat.setDecorFitsSystemWindows(window, false);
            @SuppressWarnings("deprecation") final int resize = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
            window.setSoftInputMode(resize);
            // the veil at once; the frozen screen comes under it a few milliseconds later, when copied and blurred
            window.setBackgroundDrawable(look.veil());
        }

        @Override
        protected void onStart() {
            super.onStart();
            enter();
            FrozenBlur.capture(owner, look, frozen -> {
                final Window window = getWindow();
                if (window == null || !isShowing()) return;
                if (!ValueAnimator.areAnimatorsEnabled()) {
                    window.setBackgroundDrawable(frozen);
                    return;
                }
                final TransitionDrawable fade = new TransitionDrawable(new Drawable[]{look.veil(), frozen});
                fade.setCrossFadeEnabled(true);
                window.setBackgroundDrawable(fade);
                fade.startTransition(160);
            });
            if (owner == null) Log.i(TAG, "fenêtre v2 sans écran derrière (bulle) : voile seul");
        }

        /** The card comes in with a slight zoom, unless the user removed the animations. */
        private void enter() {
            if (!ValueAnimator.areAnimatorsEnabled()) return;
            card.setAlpha(0f);
            card.setScaleX(0.96f);
            card.setScaleY(0.96f);
            card.animate().alpha(1f).scaleX(1f).scaleY(1f)
                    .setDuration(card.getResources().getInteger(R.integer.motion_short))
                    .setInterpolator(new android.view.animation.DecelerateInterpolator())
                    .start();
        }
    }
}
