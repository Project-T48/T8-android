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
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.AppCompatButton;
import androidx.appcompat.widget.AppCompatEditText;
import androidx.core.graphics.Insets;
import androidx.core.view.AccessibilityDelegateCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;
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
 * <p>The bottom panel ({@link #sheet}) is the same card laid at the bottom of the screen (« Options menu » of the boards):
 * a list of choices, or a short answer to type ({@link #field}). It slides up instead of zooming in.
 *
 * <p>A menu of actions shows them as tiles ({@link #tile}, « New Chat / Action » of the boards): squares with an icon and
 * a label, three to a row, under the title.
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
    /** The tiles of a menu of actions, laid under the content when the first tile comes. */
    @Nullable
    private GridLayout tiles;
    /** Three tiles to a row, as on the boards. */
    static final int TILE_COLUMNS = 3;

    private WaveWindow(@NonNull Context context, boolean sheet) {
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
        if (sheet) {
            // the bottom panel: the card against the bottom of the screen, a narrower margin around it
            final FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) card.getLayoutParams();
            params.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
            final int margin = context.getResources().getDimensionPixelSize(R.dimen.v2_space_s);
            params.setMargins(margin, margin, margin, margin);
            card.setLayoutParams(params);
        }
        dialog.root = root;
        dialog.card = card;
        dialog.look = look;
        dialog.sheet = sheet;
        dialog.owner = activityOf(context);
    }

    /** A new window, opened from {@code context} (a screen, or the bubble), in the middle of the screen. */
    @NonNull
    public static WaveWindow create(@NonNull Context context) {
        return new WaveWindow(context, false);
    }

    /**
     * A new bottom panel, opened from {@code context}: a list of choices (one {@link #action} each), or a short answer
     * to type ({@link #field}).
     */
    @NonNull
    public static WaveWindow sheet(@NonNull Context context) {
        return new WaveWindow(context, true);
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

    /** Adds {@code view} under the content laid so far (a box to tick, a player, a code to type). */
    @NonNull
    public WaveWindow add(@NonNull View view) {
        final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = context.getResources().getDimensionPixelSize(R.dimen.v2_space_s);
        content.addView(view, params);
        return this;
    }

    /**
     * Gives {@code view} the focus and the keyboard when the window opens, as the first {@link #field} (a code typed
     * box by box); the window rises above the keyboard.
     */
    @NonNull
    public WaveWindow keyboard(@NonNull View view) {
        dialog.focus = view;
        return this;
    }

    /** Adds a text under the content laid so far: what the window asks or tells. */
    @NonNull
    public WaveWindow message(@NonNull CharSequence text) {
        final TextView message = new TextView(dialog.getContext());
        TextViewCompat.setTextAppearance(message, R.style.TextAppearance_T8_V2_Body);
        final int padding = context.getResources().getDimensionPixelSize(R.dimen.v2_space_s);
        message.setPadding(0, padding, 0, padding);
        message.setText(text);
        content.addView(message, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        return this;
    }

    @NonNull
    public WaveWindow message(@StringRes int text) {
        return message(context.getText(text));
    }

    /**
     * Adds a field under the content laid so far, as a micro-card: an identifier, a name. The first field takes the
     * focus and the keyboard when the window opens; the window rises above the keyboard (its scroll view shrinks).
     *
     * @param hint      what to type, shown while the field is empty ({@code 0} for none)
     * @param text      what the field holds at first, or {@code null}
     * @param inputType the kind of text ({@code InputType})
     */
    @NonNull
    public EditText field(@StringRes int hint, @Nullable CharSequence text, int inputType) {
        final EditText field = new AppCompatEditText(dialog.getContext());
        // the theme's tint would colour the micro-card as a whole, its hairline with it
        ViewCompat.setBackgroundTintList(field, null);
        field.setBackground(look.micro(false));
        field.setInputType(inputType);
        field.setSingleLine(true);
        TextViewCompat.setTextAppearance(field, R.style.TextAppearance_T8_V2_Body);
        field.setHintTextColor(look.color(R.color.v2_text_secondary));
        if (hint != 0) field.setHint(hint);
        if (text != null) {
            field.setText(text);
            field.setSelection(field.length());
        }
        final int inner = context.getResources().getDimensionPixelSize(R.dimen.v2_space_m);
        field.setPadding(inner, inner, inner, inner);
        field.setMinHeight(context.getResources().getDimensionPixelSize(R.dimen.v2_touch));
        final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = context.getResources().getDimensionPixelSize(R.dimen.v2_space_s);
        params.bottomMargin = context.getResources().getDimensionPixelSize(R.dimen.v2_space_xs);
        content.addView(field, params);
        if (dialog.focus == null) dialog.focus = field;
        return field;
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
     * Adds a tile to the menu of actions: a square micro-card with an icon and a label, three to a row. The main one is
     * bordered by the ambiance, a destructive one by the error colour (its icon and label too). Screen readers read it
     * as a button named by its label.
     *
     * @param onClick what it does, given the window; {@code null} closes the window
     * @return the tile
     */
    @NonNull
    public View tile(@DrawableRes int icon, @NonNull CharSequence label, @NonNull Kind kind,
                     @Nullable Consumer<AlertDialog> onClick) {
        if (tiles == null) {
            tiles = new GridLayout(dialog.getContext());
            tiles.setColumnCount(TILE_COLUMNS);
            tiles.setUseDefaultMargins(false);
            final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            params.topMargin = context.getResources().getDimensionPixelSize(R.dimen.v2_space_s);
            content.addView(tiles, params);
        }
        final int gap = context.getResources().getDimensionPixelSize(R.dimen.v2_space_xs);
        final int inner = context.getResources().getDimensionPixelSize(R.dimen.v2_space_m);
        final int color = kind == Kind.DESTRUCTIVE ? look.color(R.color.v2_error) : look.color(R.color.v2_text);

        final LinearLayout tile = new LinearLayout(dialog.getContext());
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        tile.setPadding(inner, inner, inner, inner);
        tile.setMinimumHeight(context.getResources().getDimensionPixelSize(R.dimen.v2_tile));
        tile.setBackground(new RippleDrawable(
                ColorStateList.valueOf(Ambiance.withAlpha(look.ambiance().accent(), 0x40)), look.action(kind), null));
        tile.setFocusable(true);
        tile.setClickable(true);
        tile.setContentDescription(label);
        ViewCompat.setAccessibilityDelegate(tile, new AccessibilityDelegateCompat() {
            @Override
            public void onInitializeAccessibilityNodeInfo(@NonNull View host, @NonNull AccessibilityNodeInfoCompat info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName(Button.class.getName());
            }
        });

        final ImageView image = new ImageView(dialog.getContext());
        image.setImageResource(icon);
        image.setImageTintList(ColorStateList.valueOf(color));
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        final int side = context.getResources().getDimensionPixelSize(R.dimen.v2_tile_icon);
        tile.addView(image, new LinearLayout.LayoutParams(side, side));

        final TextView text = new TextView(dialog.getContext());
        TextViewCompat.setTextAppearance(text, R.style.TextAppearance_T8_V2_Small);
        text.setTextColor(color);
        text.setGravity(Gravity.CENTER);
        text.setMaxLines(3);
        text.setText(label);
        text.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        final LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        textParams.topMargin = context.getResources().getDimensionPixelSize(R.dimen.v2_space_s);
        tile.addView(text, textParams);

        tile.setOnClickListener(v -> {
            if (onClick != null) onClick.accept(dialog);
            else dialog.cancel();
        });
        // equal columns: each tile takes a third of the row, whatever its label
        final GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED, GridLayout.FILL), GridLayout.spec(GridLayout.UNDEFINED, 1f));
        params.width = 0;
        params.setMargins(gap, gap, gap, gap);
        tiles.addView(tile, params);
        return tile;
    }

    @NonNull
    public View tile(@DrawableRes int icon, @StringRes int label, @NonNull Kind kind,
                     @Nullable Consumer<AlertDialog> onClick) {
        return tile(icon, context.getText(label), kind, onClick);
    }

    /**
     * The window, ready to be shown by the screen ({@code show()}, {@code activityBase.showDialog}, {@code SafeDialog}).
     * From the bubble it is already an overlay window.
     */
    @NonNull
    public AlertDialog build() {
        if (actions.getChildCount() == 0) actions.setVisibility(View.GONE);
        // a window without a title (a plain question) shows its wave without an empty pill
        title.setVisibility(TextUtils.isEmpty(title.getText()) ? View.GONE : View.VISIBLE);
        WindowDialogs.applyWindowType(dialog, context);
        return dialog;
    }

    /**
     * Builds and shows the window, which may be opened from the bubble: Android may refuse an overlay window (the
     * overlay permission withdrawn meanwhile), and the refusal is logged instead of killing T8 (defect D20).
     *
     * @param what names the window in Logcat
     * @return the window shown, or {@code null} when Android refused it
     */
    @Nullable
    public AlertDialog show(@NonNull String what) {
        final AlertDialog shown = build();
        final boolean overlay = !WindowDialogs.insideActivity(context);
        try {
            shown.show();
            Log.i(WindowDialogs.TAG, "fenêtre « " + what + " » ouverte" + (overlay ? " (bulle, superposition)" : ""));
            return shown;
        } catch (WindowManager.BadTokenException refused) {
            Log.e(WindowDialogs.TAG, "fenêtre « " + what + " » refusée par Android"
                    + (overlay ? " (bulle, superposition)" : "") + " : " + refused.getMessage());
            return null;
        }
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
        boolean sheet;
        @Nullable
        Activity owner;
        /** The first field of the window: it takes the focus and the keyboard when the window opens. */
        @Nullable
        View focus;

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
            window.setSoftInputMode(focus != null
                    ? resize | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE : resize);
            // the veil at once; the frozen screen comes under it a few milliseconds later, when copied and blurred
            window.setBackgroundDrawable(look.veil());
        }

        @Override
        protected void onStart() {
            super.onStart();
            if (focus != null) focus.requestFocus();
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

        /**
         * The card comes in with a slight zoom, the bottom panel slides up a little; nothing moves when the user
         * removed the animations.
         */
        private void enter() {
            if (!ValueAnimator.areAnimatorsEnabled()) return;
            card.setAlpha(0f);
            if (sheet) {
                card.setTranslationY(card.getResources().getDimension(R.dimen.v2_space_xl) * 2);
            } else {
                card.setScaleX(0.96f);
                card.setScaleY(0.96f);
            }
            card.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
                    .setDuration(card.getResources().getInteger(sheet ? R.integer.motion_medium : R.integer.motion_short))
                    .setInterpolator(new android.view.animation.DecelerateInterpolator())
                    .start();
        }
    }
}
