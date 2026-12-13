package com.project_t48.t8.chat;

import android.content.Context;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.design.Look;
import com.projectt48.T6.model.format.enumMessageFormat;
import com.projectt48.T6.model.format.modelMessageFormat;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T7.chat.MessageFormats;

import java.util.HashSet;
import java.util.Set;

/**
 * How the forms of a message show in a group (HiF FORMATS.md, owner 2026-12-13): the text card, the veil over media and
 * the single view. The rules are T7's ({@link MessageFormats}); this class only lays them out.
 */
public final class FormatViews {

    /** The veils lifted in this run of the application: a veil touched stays lifted while T8 runs. */
    private static final Set<String> LIFTED = java.util.Collections.synchronizedSet(new HashSet<>());

    private static final Object SEEN_LOCK = new Object();
    /** The single views opened here, read once from the account's file. */
    @Nullable
    private static Set<String> seen;

    /** Beyond this many, the oldest half is forgotten (HiF refuses them anyway past its grace). */
    static final int SEEN_MAX = 500;

    private FormatViews() {
    }

    /** The form shown: one unknown to this version, or none, is the classic one. */
    @NonNull
    public static enumMessageFormat shown(@NonNull modelMessageGroup message) {
        return MessageFormats.shown(message.getFormat());
    }

    /** A message sent in single view keeps its media row even once HiF gives it without its media. */
    public static boolean mediaRow(@NonNull modelMessageGroup message) {
        if (message.getMediaSends() != null && !message.getMediaSends().isEmpty()) return true;
        final modelMessageFormat format = message.getFormat();
        return format != null && format.viewOnce() && shown(message) == enumMessageFormat.classic;
    }

    /** Lays a text card (or the classic bubble back, on a recycled row). */
    public static void text(@NonNull Context context, @NonNull modelMessageGroup message, @NonNull View bubble,
                            @NonNull TextView text, boolean mine) {
        final Look look = Look.of(context);
        if (shown(message) == enumMessageFormat.textCard) {
            bubble.setBackground(look.card(true));
            text.setTextAppearance(R.style.TextAppearance_T8_V2_Headline);
            text.setGravity(Gravity.CENTER);
            final int pad = Math.round(16 * context.getResources().getDisplayMetrics().density);
            text.setPadding(pad, pad, pad, pad);
            text.setMinWidth(Math.round(200 * context.getResources().getDisplayMetrics().density));
        } else {
            bubble.setBackground(look.bubble(mine));
            text.setTextAppearance(R.style.TextAppearance_T8_V2_Body);
            text.setGravity(Gravity.START);
            text.setPadding(0, 0, 0, 0);
            text.setMinWidth(0);
        }
    }

    /** What a media row shows of its media. */
    public enum Cover {
        /** The media, as always. */
        NONE,
        /** The media, blurred, under the author's warning; touched, the veil lifts. */
        VEIL,
        /** Nothing loaded yet: touched, the media are asked of HiF, which notes the opening. */
        ONCE_CLOSED,
        /** Already opened: nothing more to see. */
        ONCE_SPENT
    }

    /** The cover of a media row for this reader. */
    @NonNull
    public static Cover cover(@NonNull Context context, @NonNull modelMessageGroup message, boolean mine) {
        final modelMessageFormat format = message.getFormat();
        if (format == null || mine || shown(message) != enumMessageFormat.classic) return Cover.NONE;
        if (format.viewOnce()) {
            final boolean spent = MessageFormats.spent(message, null) || seen(context, message.getIdMessage());
            return spent ? Cover.ONCE_SPENT : Cover.ONCE_CLOSED;
        }
        if (format.veil() != null && !LIFTED.contains(message.getIdMessage())) return Cover.VEIL;
        return Cover.NONE;
    }

    /** The text of a cover. */
    @NonNull
    public static String coverText(@NonNull Context context, @NonNull modelMessageGroup message, @NonNull Cover cover) {
        return switch (cover) {
            case VEIL -> context.getString(R.string.format_veiled_tap,
                    FormatDraft.warning(context, message.getFormat() == null ? null : message.getFormat().veil()));
            case ONCE_CLOSED -> context.getString(R.string.format_once_tap);
            case ONCE_SPENT -> context.getString(R.string.format_once_spent);
            case NONE -> "";
        };
    }

    /** Blurs the media under a veil (Android 12 and later; earlier, the cover hides them). */
    public static void blur(@NonNull View media, boolean on) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            media.setRenderEffect(on ? RenderEffect.createBlurEffect(40f, 40f, Shader.TileMode.CLAMP) : null);
            media.setVisibility(View.VISIBLE);
        } else {
            media.setVisibility(on ? View.INVISIBLE : View.VISIBLE);
        }
    }

    /** The veil of this message lifted. */
    public static void lift(@NonNull String idMessage) {
        LIFTED.add(idMessage);
    }

    /** Was this single view opened on this device? */
    static boolean seen(@NonNull Context context, @Nullable String idMessage) {
        if (idMessage == null) return false;
        synchronized (SEEN_LOCK) {
            if (seen == null) seen = com.project_t48.t8.fonction.fonctionUserPreferences.getViewOnceSeen();
            return seen.contains(idMessage);
        }
    }

    /** Notes a single view opened here: the next binding of its row shows it spent. */
    public static void markSeen(@NonNull Context context, @NonNull String idMessage) {
        synchronized (SEEN_LOCK) {
            if (seen == null) seen = com.project_t48.t8.fonction.fonctionUserPreferences.getViewOnceSeen();
            // the one just opened stays whatever is forgotten
            final Set<String> kept = new java.util.LinkedHashSet<>(trimmed(seen));
            kept.add(idMessage);
            seen = kept;
            com.project_t48.t8.fonction.fonctionUserPreferences.setViewOnceSeen(kept);
        }
    }

    /** Forgets what is held in memory (the account signs out; its file goes with the account's data). */
    public static void forget() {
        synchronized (SEEN_LOCK) {
            seen = null;
        }
        LIFTED.clear();
    }

    /** At most {@link #SEEN_MAX}: beyond, half of them go (a string set keeps no order: any half). Pure. */
    @NonNull
    static Set<String> trimmed(@NonNull Set<String> seen) {
        if (seen.size() <= SEEN_MAX) return seen;
        final Set<String> kept = new HashSet<>();
        for (String id : seen) {
            if (kept.size() >= SEEN_MAX / 2) break;
            kept.add(id);
        }
        return kept;
    }

}
