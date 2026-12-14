package com.project_t48.t8.chat;

import android.content.Context;
import android.util.TypedValue;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.design.Look;
import com.projectt48.T6.model.format.enumMessageFormat;
import com.projectt48.T6.model.format.modelMessageFormat;
import com.projectt48.T6.model.format.modelTextCard;
import com.projectt48.T6.model.format.modelVeil;

/**
 * The form chosen for the next message of a group (HiF FORMATS.md, owner 2026-12-13): a text card for the text, a
 * veil or a single view for the attached media. Shown as pills over the field; a pill touched takes its form off.
 * Never in the Vigil. On the display thread.
 */
public final class FormatDraft {

    private boolean card;
    @Nullable
    private modelVeil veil;
    private boolean viewOnce;
    /** A form of the media batch (before/after, annotated, slideshow, loop); {@code null}: classic media. */
    @Nullable
    private enumMessageFormat kind;

    @Nullable
    private View scroll;
    @Nullable
    private LinearLayout row;

    /** Binds the pills to the composer's row ({@code format_chips}). */
    public void bind(@NonNull View composer) {
        scroll = composer.findViewById(R.id.format_chips_scroll);
        row = composer.findViewById(R.id.format_chips);
        render();
    }

    public void unbind() {
        scroll = null;
        row = null;
    }

    public boolean card() {
        return card;
    }

    public void setCard(boolean on) {
        card = on;
        render();
    }

    public void setVeil(@Nullable modelVeil chosen) {
        veil = chosen;
        render();
    }

    public void setViewOnce(boolean on) {
        viewOnce = on;
        render();
    }

    /** A form of the media batch for the attached media, or {@code null} to take it off. */
    public void setKind(@Nullable enumMessageFormat chosen) {
        kind = chosen;
        render();
    }

    @Nullable
    public enumMessageFormat kind() {
        return kind;
    }

    /** Everything off: the message left, or another group opened. */
    public void clear() {
        card = false;
        veil = null;
        viewOnce = false;
        kind = null;
        render();
    }

    /** The media left: their forms are off for the next message (the text card stays, it is the field's). */
    public void mediaSent() {
        veil = null;
        viewOnce = false;
        kind = null;
        render();
    }

    /** The form of a text: a card when chosen, else {@code null} (a classic text). */
    @Nullable
    public modelMessageFormat forText(@NonNull String text) {
        if (!card) return null;
        return new modelMessageFormat(enumMessageFormat.textCard,
                new modelTextCard(text, modelTextCard.PLAIN, modelTextCard.CENTER), null, null, false,
                modelMessageFormat.VERSION);
    }

    /**
     * The form of attached media: the one of the batch when they still fit it, veiled or seen once; {@code null} for
     * a plain classic message.
     *
     * @param media the kinds of the media, in the order they leave
     */
    @Nullable
    public modelMessageFormat forMedia(@NonNull java.util.List<com.projectt48.T6.enums.enumRefMedia> media) {
        final enumMessageFormat kept = MediaFormats.keptFor(kind, media);
        if (kept == enumMessageFormat.classic && veil == null && !viewOnce) return null;
        return new modelMessageFormat(kept, null, null, veil, viewOnce, modelMessageFormat.VERSION);
    }

    /** Would the chosen form of the batch be dropped for these media (one was withdrawn, another added)? */
    public boolean dropsKind(@NonNull java.util.List<com.projectt48.T6.enums.enumRefMedia> media) {
        return kind != null && MediaFormats.keptFor(kind, media) != kind;
    }

    /** The pill of a form of the batch. */
    static int chip(@NonNull enumMessageFormat kind) {
        return switch (kind) {
            case beforeAfter -> R.string.format_chip_before_after;
            case annotated -> R.string.format_chip_annotated;
            case soundSlideshow -> R.string.format_chip_slideshow;
            case shortLoop -> R.string.format_chip_loop;
            default -> R.string.format_chip_card;
        };
    }

    /** What a veil says to the reader, in their language. */
    @NonNull
    public static String warning(@NonNull Context context, @Nullable modelVeil veil) {
        if (veil == null) return "";
        if (modelVeil.SPOILER.equals(veil.warning())) return context.getString(R.string.format_veil_spoiler);
        if (modelVeil.SENSITIVE.equals(veil.warning())) return context.getString(R.string.format_veil_sensitive);
        return veil.label() == null ? "" : veil.label();
    }

    private void render() {
        final LinearLayout pills = row;
        final View holder = scroll;
        if (pills == null || holder == null) return;
        pills.removeAllViews();
        final Context context = pills.getContext();
        if (card) pill(pills, context.getString(R.string.format_chip_card), () -> setCard(false));
        if (kind != null) pill(pills, context.getString(chip(kind)), () -> setKind(null));
        if (veil != null) {
            pill(pills, context.getString(R.string.format_chip_veil, warning(context, veil)), () -> setVeil(null));
        }
        if (viewOnce) pill(pills, context.getString(R.string.format_chip_view_once), () -> setViewOnce(false));
        holder.setVisibility(pills.getChildCount() == 0 ? View.GONE : View.VISIBLE);
    }

    private static void pill(@NonNull LinearLayout pills, @NonNull String text, @NonNull Runnable off) {
        final Context context = pills.getContext();
        final TextView pill = new TextView(context);
        pill.setText(text);
        pill.setTextAppearance(R.style.TextAppearance_T8_V2_Small);
        pill.setBackground(Look.of(context).chosenPill());
        final int side = px(context, 12);
        final int top = px(context, 6);
        pill.setPadding(side, top, side, top);
        pill.setOnClickListener(view -> off.run());
        final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMarginEnd(px(context, 6));
        pills.addView(pill, params);
    }

    private static int px(@NonNull Context context, int dp) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp,
                context.getResources().getDisplayMetrics()));
    }
}
