package com.project_t48.t8.adapterFragment;

import android.content.Context;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.fonction.PointsText;
import com.project_t48.t8.fonction.TimeFormat;
import com.project_t48.t8.fonction.Views;
import com.project_t48.t8.fonction.fonctionDate;
import com.project_t48.t8.fonction.Motion;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelUserWs;

/**
 * What the message rows of the discussion thread have in common: the day separator, the avatar hidden when the
 * previous message has the same author, the points counter, the glass bubble, the arrival animation. The text, call
 * presence and history rows each had their copy of it, written in four ways (AF-02).
 *
 * <p>The row has two layouts, {@code item_message_out} (on the right, the current user) and {@code item_message_in}
 * (on the left, another member), which carry the same ids: the side only changes the colours, the direction of the
 * animation and the author mention, all the rest is bound alike.
 *
 * <p>UI v2, part 5 (owner, 2026-12-01: « Bulle de verre + pastilles »): one's own message has no avatar and its
 * bubble is touched by the ambiance; a received one has the round avatar on the first message of a series and the
 * neutral glass; the author, the hour and the points are small pills inside the bubble.
 */
public abstract class MessageRowHolder extends RecyclerView.ViewHolder {

    protected final Context context;
    /**
     * The chat session: the authors' profiles and the cache of their avatars.
     */
    protected final ChatSession session;
    /**
     * True for the current user's row (on the right), false for another member's.
     */
    protected final boolean mine;
    private final fonctionDate dates;

    protected final TextView dayView;
    /**
     * The whole row, which is touched for the message's information and is animated on arrival. Since the layouts
     * were flattened it is the root of the row: the container that grouped avatar, bubble, points and time under the
     * day separator no longer exists.
     */
    protected final View lineView;
    protected final TextView infoView;
    protected final ImageView avatarView;
    protected final View bubbleView;
    protected final TextView textView;
    protected final TextView pointsView;
    /** The author's pill of a received message; {@code null} on a line that has none (the media line). */
    @Nullable
    protected final TextView authorView;

    /**
     * A row of layout item_message_out or item_message_in.
     */
    protected MessageRowHolder(@NonNull View itemView, @NonNull Context context, @NonNull ChatSession session,
                               boolean mine) {
        this(itemView, context, session, mine,
                itemView.findViewById(R.id.message_day), itemView,
                itemView.findViewById(R.id.message_info), itemView.findViewById(R.id.message_avatar),
                itemView.findViewById(R.id.message_bubble), itemView.findViewById(R.id.message_text),
                itemView.findViewById(R.id.message_points), itemView.findViewById(R.id.message_author));
        dress();
    }

    /**
     * A row whose layout has other ids (the message with media), which gives here the views of {@code mine}'s side.
     */
    protected MessageRowHolder(@NonNull View itemView, @NonNull Context context, @NonNull ChatSession session,
                               boolean mine, @NonNull TextView dayView, @NonNull View lineView, @NonNull TextView infoView,
                               @NonNull ImageView avatarView, @NonNull View bubbleView,
                               @NonNull TextView textView, @NonNull TextView pointsView) {
        this(itemView, context, session, mine, dayView, lineView, infoView, avatarView, bubbleView, textView,
                pointsView, null);
    }

    private MessageRowHolder(@NonNull View itemView, @NonNull Context context, @NonNull ChatSession session,
                             boolean mine, @NonNull TextView dayView, @NonNull View lineView,
                             @NonNull TextView infoView, @NonNull ImageView avatarView, @NonNull View bubbleView,
                             @NonNull TextView textView, @NonNull TextView pointsView,
                             @Nullable TextView authorView) {
        super(itemView);
        this.context = context;
        this.session = session;
        this.mine = mine;
        this.dates = new fonctionDate(context);
        this.dayView = dayView;
        this.lineView = lineView;
        this.infoView = infoView;
        this.avatarView = avatarView;
        this.bubbleView = bubbleView;
        this.textView = textView;
        this.pointsView = pointsView;
        this.authorView = authorView;
    }

    /**
     * Lays the v2 glass on a text line: the bubble ({@link Look#bubble}), the day and the small pills as round
     * micro-cards, the avatar round. Once, when the line is made: its side never changes, and the next lines
     * read the ambiance again.
     */
    private void dress() {
        final Look look = Look.of(context);
        bubbleView.setBackground(look.bubble(mine));
        dayView.setBackground(look.micro(true));
        infoView.setBackground(look.micro(true));
        pointsView.setBackground(look.micro(true));
        if (authorView != null) authorView.setBackground(look.micro(true));
        Look.round(avatarView);
    }

    /**
     * What becomes of the hidden avatar: {@code INVISIBLE} keeps its place, {@code GONE} gives it back.
     */
    protected int hiddenAvatarVisibility() {
        return View.INVISIBLE;
    }

    /**
     * The separator text for a day.
     */
    @NonNull
    protected String dayLabel(@NonNull String day) {
        return day;
    }

    /**
     * The day label of a message: two messages with the same label follow each other under the same separator.
     */
    @NonNull
    protected final String dayOf(long date) {
        return dates.displayTimeString(date);
    }

    /**
     * Shows the day separator when the message opens a new day, and hides it otherwise: the recycled row does not
     * keep the previous message's.
     */
    protected final void bindDay(@NonNull String day, @Nullable String previousDay, int position) {
        final boolean newDay = MessageRowRules.startsNewDay(position, day, previousDay);
        if (newDay) dayView.setText(dayLabel(day));
        Views.setVisible(dayView, newDay);
    }

    /**
     * The author's avatar, hidden (its place is kept) when the previous message is from the same author on the same
     * day. One's own message never shows it (part 5): its place goes to the bubble.
     */
    protected final void bindAvatar(@Nullable String idUser, boolean hide) {
        if (mine) MessageRowRules.showAvatar(session, avatarView, idUser, true, View.GONE);
        else MessageRowRules.showAvatar(session, avatarView, idUser, hide, hiddenAvatarVisibility());
    }

    /**
     * The avatar of the message's author, hidden when the previous message is from the same author on the same day.
     */
    protected final void bindAvatar(@NonNull modelMessageGroup item, @Nullable modelMessageGroup previous,
                                    @NonNull String day, @Nullable String previousDay) {
        // a line of the feed before (a member left) is nobody's message: the avatar shows again after it
        bindAvatar(item.getIdUser(), MessageRowRules.sameAuthorSameDay(item.getIdUser(),
                previous != null && !com.project_t48.t8.chat.FeedLines.isLine(previous) ? previous.getIdUser() : null,
                day, previousDay));
    }

    /**
     * The sending time, in its pill. Another member's message also shows its author's name in its own pill (not the
     * current user's), or an unknown mention as long as their profile has not arrived.
     */
    protected final void bindSent(@NonNull modelMessageGroup item, @Nullable modelUserWs author) {
        infoView.setText(TimeFormat.clock(context, item.getDate()));
        if (authorView == null) return;
        Views.setVisible(authorView, !mine);
        if (!mine) authorView.setText(TimeFormat.author(author != null ? author.getName() : null));
    }

    /**
     * Writes the points counter, in its pill. A message's points have two decimals at most (« 0,95 »).
     */
    protected final void bindPoints(double points) {
        pointsView.setText(PointsText.number(pointsView.getResources(), points));
    }

    /**
     * The text the row shows: that of the last edit, or the original.
     */
    @Nullable
    protected static String currentText(@NonNull modelMessageGroup item) {
        final java.util.List<com.projectt48.T6.model.modelUpdateMessage> updates = item.getUpdates();
        if (updates == null || updates.isEmpty()) return item.getMessage();
        final com.projectt48.T6.model.modelUpdateMessage latest = updates.get(updates.size() - 1);
        return latest != null ? latest.getNewMessage() : item.getMessage();
    }

    /**
     * Rewrites only the text: an edit received does not bind the whole row again.
     */
    public void showText(@NonNull modelMessageGroup item) {
        textView.setText(currentText(item));
    }

    /**
     * Rewrites only the points counter: a vote received does not bind the whole row again.
     */
    public final void showPoints(double points) {
        bindPoints(points);
    }

    /**
     * Plays the message's arrival, only once: the row slides in from its side and the avatar appears.
     */
    protected final void playEnter(@NonNull modelMessageGroup item) {
        if (!item.isPlayAnimation()) return;
        item.setPlayAnimation(false);
        lineView.setAnimation(Motion.load(context, mine ? R.anim.enter_by_right : R.anim.enter_by_left));
        avatarView.setAnimation(Motion.load(context, R.anim.appearance));
    }
}
