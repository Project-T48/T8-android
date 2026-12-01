package com.project_t48.t8.chat;

import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.project_t48.t8.R;
import com.project_t48.t8.design.Ambiance;
import com.project_t48.t8.design.Look;

/**
 * The look of the input capsule ({@code send_message_div}, UI v2 part 5, owner 2026-12-01: « +, champ, envoi
 * seulement »): the strong glass round around « + », the field and the send button; the send button a disc of the
 * ambiance, paler while a message leaves; the texts waiting to be sent in a micro-card above.
 *
 * <p>The same capsule edits one's own message in the public sheet, where « + » stays hidden.
 */
public final class ComposerCapsule {

    /** The opacity of a disabled send button: its disc and its arrow, as the disabled actions of the windows. */
    static final int DISABLED_ALPHA = 0x80;
    /** The opacity of the ripple of the ambiance on « + » and on the send button. */
    private static final int PRESS_ALPHA = 0x40;

    private ComposerCapsule() {
    }

    /**
     * Lays the glass on the capsule whose root is {@code root}.
     *
     * @param withAttachments true in a discussion: « + » shows
     */
    public static void dress(@NonNull View root, boolean withAttachments) {
        final Look look = Look.of(root.getContext());
        final int accent = look.ambiance().accent();
        final int onAccent = look.ambiance().onAccent();
        final ColorStateList press = ColorStateList.valueOf(Ambiance.withAlpha(accent, PRESS_ALPHA));

        root.findViewById(R.id.composer_capsule).setBackground(look.capsule());

        final EditText field = root.findViewById(R.id.message_user);
        field.setTextColor(look.color(R.color.v2_text));

        final ImageButton send = root.findViewById(R.id.send_message);
        final GradientDrawable disc = new GradientDrawable();
        disc.setShape(GradientDrawable.OVAL);
        disc.setColor(enabledOrPale(accent));
        send.setBackground(new RippleDrawable(press, disc, null));
        send.setImageTintList(enabledOrPale(onAccent));

        final ImageButton add = root.findViewById(R.id.add_content);
        add.setVisibility(withAttachments ? View.VISIBLE : View.GONE);
        // a borderless ripple: « + » is a mark of the capsule, not a button of its own
        add.setBackground(new RippleDrawable(press, null, null));
        add.setImageTintList(enabledOrPale(look.color(R.color.v2_text)));

        final TextView pending = root.findViewById(R.id.pending_messages);
        pending.setBackground(look.pressable(look.micro(false)));
    }

    /** {@code color}, and the same at {@link #DISABLED_ALPHA} when the view is disabled. */
    @NonNull
    static ColorStateList enabledOrPale(int color) {
        return new ColorStateList(new int[][]{{-android.R.attr.state_enabled}, {}},
                new int[]{Ambiance.withAlpha(color, DISABLED_ALPHA), color});
    }
}
