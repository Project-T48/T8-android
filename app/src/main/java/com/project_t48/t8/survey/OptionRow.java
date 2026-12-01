package com.project_t48.t8.survey;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.TextView;

import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;
import androidx.core.view.AccessibilityDelegateCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;
import androidx.core.widget.CompoundButtonCompat;

import com.project_t48.t8.R;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;
import com.projectt48.T6.enums.enumSurveyQuestionType;

/**
 * One option of a question as a real component (HiF INTERFACE-V2-PARTIES.md, part 8; owner, 2026-12-01: « des
 * include checkbox + label, radioButton + label, etc. »): a row whose mark is the include of its kind (a radio button
 * for a single choice, a box to tick for a multiple one, its place for a ranking), put in the row's
 * {@code survey_option_mark}. The same marks serve to answer and, in the creation, to show what the option will be.
 */
final class OptionRow {

    private OptionRow() {
    }

    /** The include of the mark of {@code type}; 0 for the kinds without options. */
    @LayoutRes
    static int markOf(@NonNull enumSurveyQuestionType type) {
        return switch (type) {
            case single -> R.layout.include_survey_mark_single;
            case multiple -> R.layout.include_survey_mark_multiple;
            case ranking -> R.layout.include_survey_mark_rank;
            case scale, text -> 0;
        };
    }

    /** A new row of {@code layout} for {@code parent}, not attached. */
    @NonNull
    static View inflate(@NonNull ViewGroup parent, @LayoutRes int layout) {
        return LayoutInflater.from(parent.getContext()).inflate(layout, parent, false);
    }

    /** Puts the mark of {@code type} in the row, in place of the one it had; {@code place} for a ranking. */
    static void mark(@NonNull View row, @NonNull enumSurveyQuestionType type, int place) {
        final FrameLayout slot = row.findViewById(R.id.survey_option_mark);
        slot.removeAllViews();
        final int layout = markOf(type);
        slot.setVisibility(layout == 0 ? View.GONE : View.VISIBLE);
        if (layout == 0) return;
        final View mark = inflate(slot, layout);
        slot.addView(mark);
        final Look look = Look.of(row.getContext());
        if (mark instanceof CompoundButton button) {
            // a real radio button or box, in the ambiance once checked
            CompoundButtonCompat.setButtonTintList(button, new ColorStateList(
                    new int[][]{{android.R.attr.state_checked}, {}},
                    new int[]{look.ambiance().accent(), look.color(R.color.v2_text_secondary)}));
        } else if (mark instanceof TextView number) {
            number.setBackground(look.micro(true));
            number.setText(String.valueOf(place));
        }
    }

    /** The place shown by the mark of a ranking. */
    static void place(@NonNull View row, int place) {
        final View mark = markView(row);
        if (mark instanceof TextView number && !(mark instanceof CompoundButton)) number.setText(String.valueOf(place));
    }

    /** An option chosen or not: bordered by the ambiance with its tick, its mark checked; neutral otherwise. */
    static void chosen(@NonNull View row, boolean chosen) {
        final Look look = Look.of(row.getContext());
        row.setBackground(look.pressable(chosen ? look.action(WaveWindow.Kind.MAIN) : look.micro(false)));
        final ImageView tick = row.findViewById(R.id.survey_option_tick);
        tick.setImageTintList(ColorStateList.valueOf(look.color(R.color.v2_text)));
        tick.setVisibility(chosen ? View.VISIBLE : View.INVISIBLE);
        if (markView(row) instanceof CompoundButton button) button.setChecked(chosen);
    }

    /** Is the option of this row chosen? */
    static boolean isChosen(@NonNull View row) {
        return row.findViewById(R.id.survey_option_tick).getVisibility() == View.VISIBLE;
    }

    /**
     * TalkBack reads the row as the radio button or the box it shows, checked or not: the mark itself is not read, the
     * row takes the touch.
     */
    static void speakAs(@NonNull View row, @NonNull enumSurveyQuestionType type) {
        final String role = (type == enumSurveyQuestionType.multiple ? CheckBox.class : RadioButton.class).getName();
        ViewCompat.setAccessibilityDelegate(row, new AccessibilityDelegateCompat() {
            @Override
            public void onInitializeAccessibilityNodeInfo(@NonNull View host, @NonNull AccessibilityNodeInfoCompat info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName(role);
                info.setCheckable(true);
                info.setChecked(isChosen(host));
            }
        });
    }

    private static View markView(@NonNull View row) {
        final FrameLayout slot = row.findViewById(R.id.survey_option_mark);
        return slot.getChildCount() == 0 ? null : slot.getChildAt(0);
    }
}
