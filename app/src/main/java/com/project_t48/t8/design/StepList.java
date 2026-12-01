package com.project_t48.t8.design;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.TextViewCompat;

import com.project_t48.t8.R;

import java.util.ArrayList;
import java.util.List;

/**
 * The steps of a long path in a column, as T9's timeline ({@code timeline.css}): a spine down the start, a mark per
 * step (part 9; owner, 2026-12-01: « Cartes + étapes cochées »). Done: a disc of the ambiance with its tick; running: a
 * turning circle of the ambiance, the sentence of the step under its name; to come: a pale ring; failed: a disc of the
 * error colour and the reason under its name. Each line is read as one by TalkBack.
 */
public class StepList extends LinearLayout {

    /** The mark of a step and the width of the spine, in dp. */
    private static final int MARK_DP = 22;
    private static final int SPINE_DP = 2;
    /** A step to come, as T9's upcoming ones. */
    private static final float PENDING_ALPHA = 0.5f;

    private final List<CharSequence> labels = new ArrayList<>();
    private int current = -1;
    private boolean failed;
    private boolean finished;
    @Nullable
    private CharSequence detail;

    public StepList(@NonNull Context context) {
        this(context, null);
    }

    public StepList(@NonNull Context context, @Nullable AttributeSet attributes) {
        super(context, attributes);
        setOrientation(VERTICAL);
    }

    /** The names of the steps, in order; nothing started. */
    public void steps(@NonNull List<? extends CharSequence> names) {
        labels.clear();
        labels.addAll(names);
        current = -1;
        failed = false;
        finished = false;
        detail = null;
        draw();
    }

    /** Step {@code index} runs; {@code sentence} says what it does. */
    public void at(int index, @Nullable CharSequence sentence) {
        current = index;
        failed = false;
        finished = false;
        detail = sentence;
        draw();
    }

    /** Step {@code index} failed, for {@code reason}. */
    public void failed(int index, @NonNull CharSequence reason) {
        current = index;
        failed = true;
        finished = false;
        detail = reason;
        draw();
    }

    /** Every step is done. */
    public void finished() {
        finished = true;
        failed = false;
        detail = null;
        draw();
    }

    private void draw() {
        removeAllViews();
        final List<StepStates.State> states = StepStates.of(labels.size(), current, failed, finished);
        for (int i = 0; i < labels.size(); i++) addView(line(labels.get(i), states.get(i), i == labels.size() - 1));
    }

    @NonNull
    private View line(@NonNull CharSequence label, @NonNull StepStates.State state, boolean last) {
        final Context context = getContext();
        final Look look = Look.of(context);
        final LinearLayout line = new LinearLayout(context);
        line.setOrientation(HORIZONTAL);
        line.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);

        // the mark, and the spine down to the next step
        final LinearLayout column = new LinearLayout(context);
        column.setOrientation(VERTICAL);
        column.setGravity(Gravity.CENTER_HORIZONTAL);
        column.addView(mark(state, look), new LayoutParams(dp(MARK_DP), dp(MARK_DP)));
        final View spine = new View(context);
        spine.setBackgroundColor(state == StepStates.State.DONE ? look.ambiance().accent() : look.color(R.color.v2_hairline));
        spine.setVisibility(last ? INVISIBLE : VISIBLE);
        column.addView(spine, new LayoutParams(dp(SPINE_DP), 0, 1f));
        line.addView(column, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT));

        final LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(VERTICAL);
        final int space = getResources().getDimensionPixelSize(R.dimen.v2_space_s);
        texts.setPadding(space, 0, 0, space);
        final TextView name = text(R.style.TextAppearance_T8_V2_Body, label, look.color(R.color.v2_text));
        texts.addView(name);
        final boolean said = (state == StepStates.State.CURRENT || state == StepStates.State.FAILED) && detail != null
                && detail.length() > 0;
        if (said) {
            texts.addView(text(R.style.TextAppearance_T8_V2_Small, detail, look.color(
                    state == StepStates.State.FAILED ? R.color.v2_error : R.color.v2_text_secondary)));
        }
        line.addView(texts, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        if (state == StepStates.State.PENDING) texts.setAlpha(PENDING_ALPHA);
        line.setContentDescription(spoken(state, label) + (said ? ". " + detail : ""));
        return line;
    }

    @NonNull
    private View mark(@NonNull StepStates.State state, @NonNull Look look) {
        final Context context = getContext();
        if (state == StepStates.State.CURRENT) {
            final ProgressBar turning = new ProgressBar(context);
            turning.setIndeterminateTintList(ColorStateList.valueOf(look.ambiance().accent()));
            return turning;
        }
        final FrameLayout mark = new FrameLayout(context);
        final GradientDrawable disc = new GradientDrawable();
        disc.setShape(GradientDrawable.OVAL);
        switch (state) {
            case DONE -> disc.setColor(look.ambiance().accent());
            case FAILED -> disc.setColor(look.color(R.color.v2_error));
            default -> {
                disc.setColor(Color.TRANSPARENT);
                disc.setStroke(dp(SPINE_DP), look.color(R.color.v2_hairline));
            }
        }
        mark.setBackground(disc);
        if (state == StepStates.State.DONE) {
            final ImageView tick = new ImageView(context);
            tick.setImageResource(R.drawable.check);
            tick.setImageTintList(ColorStateList.valueOf(Color.WHITE));
            final int inset = dp(3);
            tick.setPadding(inset, inset, inset, inset);
            mark.addView(tick, new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        } else if (state == StepStates.State.FAILED) {
            final TextView bang = text(R.style.TextAppearance_T8_V2_Action, "!", Color.WHITE);
            bang.setGravity(Gravity.CENTER);
            mark.addView(bang, new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        }
        return mark;
    }

    /** What TalkBack says of a step: its name and its state. */
    @NonNull
    private String spoken(@NonNull StepStates.State state, @NonNull CharSequence label) {
        return switch (state) {
            case DONE -> getResources().getString(R.string.step_done, label);
            case CURRENT -> getResources().getString(R.string.step_current, label);
            case FAILED -> getResources().getString(R.string.step_failed, label);
            case PENDING -> getResources().getString(R.string.step_pending, label);
        };
    }

    @NonNull
    private TextView text(int appearance, @NonNull CharSequence value, int color) {
        final TextView view = new TextView(getContext());
        TextViewCompat.setTextAppearance(view, appearance);
        view.setText(value);
        view.setTextColor(color);
        return view;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
