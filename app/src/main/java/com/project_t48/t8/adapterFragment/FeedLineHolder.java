package com.project_t48.t8.adapterFragment;

import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.fonction.TimeFormat;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelUserWs;

/**
 * A line of the feed that is not a message (UI v2 part 5, HiF BULLE-V2.md C7; {@link com.project_t48.t8.chat.FeedLines}):
 * « X a quitté le groupe · 14:32 » on a round micro-card. Nothing to press: no menu, no points, no display time.
 */
public class FeedLineHolder extends RecyclerView.ViewHolder {

    private final TextView text;
    private final ChatSession session;

    public FeedLineHolder(@NonNull View v, @NonNull ChatSession session) {
        super(v);
        this.session = session;
        text = v.findViewById(R.id.feed_line_text);
        text.setBackground(Look.of(v.getContext()).micro(true));
    }

    /** The member's name (« un inconnu » until its profile comes; the list binds its rows again then) and the time. */
    public void bind(@NonNull modelMessageGroup line) {
        final modelUserWs member = session.users().peek(line.getIdUser());
        final String name = member != null && member.getName() != null ? member.getName()
                : text.getContext().getString(R.string.user_unknown);
        text.setText(text.getContext().getString(R.string.feed_member_left, name,
                TimeFormat.clock(text.getContext(), line.getDate())));
    }
}
