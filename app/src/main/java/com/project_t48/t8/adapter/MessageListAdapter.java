package com.project_t48.t8.adapter;

import static com.projectt48.T6.enums.enumWs.notificationMessageWs;
import static com.projectt48.T6.enums.enumWs.presCallMessageWs;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.adapterFragment.MediaMessageHolder;
import com.project_t48.t8.adapterFragment.MessageRowHolder;
import com.project_t48.t8.adapterFragment.LoadingRowHolder;
import com.project_t48.t8.adapterFragment.TextMessageHolder;
import com.projectt48.T7.chat.MessageExpiry;
import com.project_t48.t8.chat.LoadMoreScrollListener;
import com.projectt48.T6.enums.enumWs;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionTimeDisplay;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;


import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.function.Supplier;
import com.projectt48.T7.chat.MessageChange;
import com.projectt48.T7.chat.MessageList;

/**
 * The list of messages of the displayed group.
 *
 * <p>The rules of the list — what enters, what replaces what, call presence — are in {@link MessageList}, which works
 * on the group's list and says what changed. The adapter does what belongs to Android: the row types, the rows,
 * announcing changes to RecyclerView, scrolling to the last message, and loading old messages when the list is
 * scrolled up to the top.
 *
 * <p>The list is the group's own, which the stream and the service modify too: any modification and its announcement
 * are made in one block on the display thread, so that RecyclerView never reads a list while it is changing.
 */
public class MessageListAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    /**
     * The row types: waiting for a reload, a text message (on the right if it is the current user's, on the left
     * otherwise), a message with media (likewise), an author typing (on the same side as their messages). A row's
     * type is its rank in this enumeration.
     */
    private enum RowType {
        RELOAD, TEXT_OUT, TEXT_IN, MEDIA_OUT, MEDIA_IN,
        /** A line of the feed that is not a message: a member left (UI v2 part 5, BULLE-V2 C7). */
        LINE
    }

    /**
     * The payload of a {@link #refreshRows()}: its mere presence tells RecyclerView to keep the row and to bind it
     * again.
     */
    private static final Object ROWS_REFRESHED = Boolean.TRUE;

    /**
     * The payload of {@link #pointsChanged}: only the row's points counter is rewritten.
     */
    private static final Object POINTS_CHANGED = new Object();

    /**
     * The payload of {@link #textChanged}: only the row's text is rewritten.
     */
    private static final Object TEXT_CHANGED = new Object();

    private final Context context;
    /**
     * The chat session: the group's messages, the authors' profiles and their avatars.
     */
    private final ChatSession session;
    /**
     * The displayed group, or {@code null}: the adapter reads its messages from the stream's table.
     */
    private final Supplier<modelGroup> currentGroup;
    private final MessageExpiry expiry;
    private final adapterInternalItemMessage.inflaterContentMedia inflaterContentMedia;
    private final fonctionT8Dialog.ListenerActionButtonChat listenerActionButtonChat;
    /**
     * Requests old messages when the list is scrolled to the top, and knows whether a loading is in progress.
     */
    private final LoadMoreScrollListener loadMore = new LoadMoreScrollListener(this::getItemCount);

    /**
     * Instantiates a new Adapter message group.
     *
     * @param context                  the context
     * @param session                  the chat session
     * @param currentGroup             the displayed group, or {@code null}
     * @param expiry                   the display time of messages, shared with the rows' timer
     * @param inflaterContentMedia     the inflater content media
     * @param listenerActionButtonChat the listener action button chat
     * @param messagesContainer        the messages container
     */
    public MessageListAdapter(Context context, @NonNull ChatSession session, Supplier<modelGroup> currentGroup,
                               @NonNull MessageExpiry expiry,
                               adapterInternalItemMessage.inflaterContentMedia inflaterContentMedia,
                               fonctionT8Dialog.ListenerActionButtonChat listenerActionButtonChat,
                               @NonNull RecyclerView messagesContainer, @NonNull Supplier<String> currentUser) {
        this.session = session;
        this.currentUser = currentUser;
        this.currentGroup = currentGroup;
        this.expiry = expiry;
        this.inflaterContentMedia = inflaterContentMedia;
        this.listenerActionButtonChat = listenerActionButtonChat;
        this.context = context;
        messagesContainer.addOnScrollListener(loadMore);
    }

    /**
     * True as long as a loading of old messages is in progress.
     */
    public boolean isReloading() {
        return loadMore.isLoading();
    }

    /**
     * Starts a load of older messages that no scroll asked for: the page fits on the screen, there is nothing to scroll
     * up with. False when a load is already running.
     */
    public boolean startReload() {
        if (loadMore.isLoading()) return false;
        loadMore.setLoading(true);
        return true;
    }

    /**
     * Sets interface on load more listener.
     *
     * @param interfaceOnLoadMoreListener the interface on load more listener
     */
    public void setInterfaceOnLoadMoreListener(com.project_t48.t8.interfaces.interfaceOnLoadMoreListener interfaceOnLoadMoreListener) {
        loadMore.setListener(interfaceOnLoadMoreListener);
    }

    /**
     * Clears the loading indicator: the messages have arrived, or the list changed in another way.
     */
    private void endReload() {
        loadMore.setLoading(false);
    }

    /**
     * The messages of the displayed group, or {@code null} when no group is.
     */
    @Nullable
    private ArrayList<modelMessageGroup> messages() {
        final modelGroup group = currentGroup.get();
        return group != null && group.getIdGroup() != null ? session.groups().messages(group.getIdGroup()) : null;
    }

    @Nullable
    private String currentIdGroup() {
        final modelGroup group = currentGroup.get();
        return group != null ? group.getIdGroup() : null;
    }

    /**
     * Gets item.
     *
     * @param position the position
     * @return the item
     */
    @Nullable
    public modelMessageGroup getItemNormal(int position) {
        final List<modelMessageGroup> list = messages();
        return list != null ? MessageList.itemAt(list, position) : null;
    }

    /**
     * The message's position, or -1 when the displayed list does not contain it.
     *
     * @return the item position
     */
    public int getItemIdPosition(String id) {
        final List<modelMessageGroup> list = messages();
        return list != null ? MessageList.indexOf(list, id) : -1;
    }

    /**
     * Gets item view type.
     *
     * @param position the position
     * @return the item view type
     */
    @Override
    public int getItemViewType(int position) {
        final modelMessageGroup message = getItemNormal(position);
        if (message == null) return RowType.RELOAD.ordinal();
        if (com.project_t48.t8.chat.FeedLines.isLine(message)) return RowType.LINE.ordinal();
        // a single view keeps its media row once opened, when HiF gives it without its media (HiF FORMATS.md)
        if (com.project_t48.t8.chat.FormatViews.mediaRow(message)) return (isMine(message) ? RowType.MEDIA_OUT : RowType.MEDIA_IN).ordinal();
        return (isMine(message) ? RowType.TEXT_OUT : RowType.TEXT_IN).ordinal();
    }

    /**
     * The account on the server of this chat (HiF DISCUSSION.md phase 3): the main server's, or the account's id on a
     * favourite instance.
     */
    @NonNull
    private final Supplier<String> currentUser;

    /**
     * True when the message is the current user's: its row is on the right.
     */
    private boolean isMine(@NonNull modelMessageGroup message) {
        // during a sign-out the current account is already erased while rows are still being bound
        final String current = currentUser.get();
        return current != null && !current.isEmpty() && current.equals(message.getIdUser());
    }

    /**
     * Gets item count.
     *
     * @return the item count
     */
    public int getItemCount() {
        final List<modelMessageGroup> list = messages();
        return list != null ? list.size() : 0;
    }

    /**
     * On create view holder recycler view . view holder.
     *
     * @param parent   the parent
     * @param viewType the view type
     * @return the recycler view . view holder
     */
    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        final LayoutInflater inflater = LayoutInflater.from(context);
        final RowType type = RowType.values()[viewType];
        switch (type) {
            case RELOAD -> {
                return new LoadingRowHolder(inflater.inflate(R.layout.progress_bar_add_first, parent, false));
            }
            case LINE -> {
                return new com.project_t48.t8.adapterFragment.FeedLineHolder(
                        inflater.inflate(R.layout.item_feed_line, parent, false), session);
            }
            case MEDIA_OUT, MEDIA_IN -> {
                final View view = inflater.inflate(R.layout.item_message_group_media_content, parent, false);
                return new MediaMessageHolder(view, context, session, type == RowType.MEDIA_OUT, listenerActionButtonChat,
                        inflaterContentMedia, currentGroup);
            }
            case TEXT_OUT, TEXT_IN -> {
                final boolean mine = type == RowType.TEXT_OUT;
                return new TextMessageHolder(inflateSide(inflater, parent, mine), context, session, mine,
                        listenerActionButtonChat, currentGroup);
            }
            default -> throw new IllegalStateException("Unexpected value: " + type);
        }

    }

    /**
     * The row's layout, on the current user's side or on the other members' side.
     */
    @NonNull
    private static View inflateSide(@NonNull LayoutInflater inflater, @NonNull ViewGroup parent, boolean mine) {
        return inflater.inflate(mine ? R.layout.item_message_out : R.layout.item_message_in, parent, false);
    }

    /**
     * A row of which only the points changed only rewrites its counter. Bound in full, a media row rebuilt its media
     * list: the video being watched stopped at the first vote of another member.
     */
    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position, @NonNull List<Object> payloads) {
        if (!payloads.isEmpty() && holder instanceof MessageRowHolder row && onlyPartial(payloads)) {
            final modelMessageGroup item = getItemNormal(position);
            if (item == null) return;
            if (payloads.contains(POINTS_CHANGED)) row.showPoints(item.getPoints());
            if (payloads.contains(TEXT_CHANGED)) row.showText(item);
            return;
        }
        onBindViewHolder(holder, position);
    }

    private static boolean onlyPartial(@NonNull List<Object> payloads) {
        for (Object payload : payloads) {
            if (payload != POINTS_CHANGED && payload != TEXT_CHANGED) return false;
        }
        return true;
    }

    /**
     * A message's text has changed (an edit received): its row rewrites its text, nothing else — a video of the
     * message keeps playing. To be called on the display thread.
     */
    public void textChanged(@Nullable String idMessage) {
        if (idMessage == null) return;
        final int position = getItemIdPosition(idMessage);
        if (position >= 0) notifyItemChanged(position, TEXT_CHANGED);
    }

    /**
     * A message's points have changed (a vote): its counter is rewritten, nothing else of the row. To be called on
     * the display thread.
     */
    public void pointsChanged(@Nullable String idMessage) {
        if (idMessage == null) return;
        final int position = getItemIdPosition(idMessage);
        if (position >= 0) notifyItemChanged(position, POINTS_CHANGED);
    }

    /**
     * On bind view holder.
     *
     * @param holder   the holder
     * @param position the position
     */
    public void onBindViewHolder(@NonNull final RecyclerView.ViewHolder holder, int position) {
        final modelMessageGroup item = getItemNormal(position);
        switch (RowType.values()[holder.getItemViewType()]) {
            case RELOAD -> {
                // nothing to bind: the bar spins by itself
            }
            case LINE -> {
                // a line has no display time: no timer of expiry
                if (item == null) return;
                ((com.project_t48.t8.adapterFragment.FeedLineHolder) holder).bind(item);
            }
            case MEDIA_OUT, MEDIA_IN -> {
                // the list may have shortened since the announcement: a row without a message is not bound
                if (item == null) return;
                ((MediaMessageHolder) holder).bind(item, getItemNormal(position - 1), position);
                new fonctionTimeDisplay(this, expiry, item.getIdMessage(), item.getIdUser(), item.getDate(), new Handler(Looper.getMainLooper()));
            }
            case TEXT_OUT, TEXT_IN -> {
                if (item == null) return;
                ((TextMessageHolder) holder).bind(item, getItemNormal(position - 1), position);
                new fonctionTimeDisplay(this, expiry, item.getIdMessage(), item.getIdUser(), item.getDate(), new Handler(Looper.getMainLooper()));
            }
            default ->
                    throw new IllegalStateException("Unexpected value: " + holder.getItemViewType());
        }
    }

    /**
     * Announces to RecyclerView what the list says has changed, once the list is up to date. To be called on the
     * display thread.
     *
     * <p>A removal redraws the rows that follow it: their avatar depends on the previous message. The second argument
     * of {@code notifyItemRangeChanged} is a number of elements, not an end position: the calls passed {@code
     * getItemCount()} starting from any position, which declared changes beyond the list.
     */
    private void announce(@NonNull List<MessageChange> changes) {
        for (MessageChange change : changes) {
            switch (change.kind()) {
                case INSERTED -> notifyItemRangeInserted(change.position(), change.count());
                case WAIT_ROW_REMOVED -> notifyItemRemoved(change.position());
                case REMOVED -> {
                    notifyItemRemoved(change.position());
                    if (change.position() < getItemCount()) {
                        notifyItemRangeChanged(change.position(), getItemCount() - change.position());
                    }
                }
                case CHANGED -> notifyItemChanged(change.position());
                case REFRESHED -> {
                    // the points and the text only: a video of the message keeps playing
                    notifyItemChanged(change.position(), POINTS_CHANGED);
                    notifyItemChanged(change.position(), TEXT_CHANGED);
                }
            }
        }
    }

    /**
     * All displayed rows are bound again, in place: what the list says has changed neither in rank nor in number, but
     * the way of showing it has (a reader's preference, for instance). To be called on the display thread.
     *
     * <p>The number announced is the one the adapter itself returns, as in {@link #announce}. With a payload,
     * RecyclerView keeps each row: without it, the change animation created a second row per visible row — for a
     * media row, a second player — for the duration of the fade.
     */
    public void refreshRows() {
        final int count = getItemCount();
        if (count > 0) notifyItemRangeChanged(0, count, ROWS_REFRESHED);
    }

    /**
     * The displayed group's list has disappeared from the session without the adapter knowing how many rows it had:
     * there is no exact number to announce, so everything is to be redrawn. It is the only place where {@code
     * notifyDataSetChanged} remains right; announcing a removal of {@code getItemCount()} rows, zero here, would let
     * RecyclerView count the former rows. To be called on the display thread.
     */
    public void listGone() {
        notifyDataSetChanged();
    }

    /**
     * Adds loaded messages, each at the place of its date ({@link com.project_t48.t8.chat.DatedMerge}), and tells the
     * list on screen. Bug of 2026-12-01: {@code reverseOrder} put them all at the top (the history) or all at the end;
     * a list gone stale got its newer messages above the old ones. It only says, now, where the call comes from.
     *
     * @param messageGroups the message groups
     * @param reverseOrder  true for the history (the older messages, read at the top of the list)
     */
    public void addAll(@Nullable ArrayList<modelMessageGroup> messageGroups, boolean reverseOrder) {
        if (messageGroups == null) return;
        final String idGroup = currentIdGroup();
        if (idGroup == null) return;

        final ArrayList<modelMessageGroup> toAdd = new ArrayList<>();
        final LinkedHashSet<String> authors = new LinkedHashSet<>();
        for (modelMessageGroup message : messageGroups) {
            if (message == null) continue;
            message.setObsolete(expiry.isObsolete(message.getDate(), message.getIdUser()));
            toAdd.add(message);
            authors.add(message.getIdUser());
        }
        requestAuthors(authors);

        // the list and its announcements change as one, on the display thread: announcing from another thread let
        // RecyclerView count something else than the adapter
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            final ArrayList<modelMessageGroup> list = session.groups().messages(idGroup);
            if (list != null) {
                final com.project_t48.t8.chat.DatedMerge.Result merged = com.project_t48.t8.chat.DatedMerge.merge(list, toAdd);
                if (merged.placed().total() > 0 || merged.placed().unknownDates() > 0) {
                    // a list gone stale shows here: newer messages put « en tête » or « au milieu » of a history
                    Log.i(com.project_t48.t8.chat.DatedMerge.TAG, (reverseOrder ? "historique" : "messages chargés")
                            + " du groupe " + idGroup + " : " + toAdd.size() + " reçu(s), "
                            + merged.placed().describe());
                }
                // the displayed list is the current group's: if the screen already shows another one, there is
                // nothing to announce
                if (idGroup.equals(currentIdGroup())) announce(merged.changes());
            }
            endReload();
        });
    }

    /**
     * Merges into the displayed list what the server says of the group after the stream resumes: the messages that
     * arrived during the outage, and the points or edits of the messages already there. See {@link
     * MessageList#resume}.
     */
    public void resume(@Nullable ArrayList<modelMessageGroup> received) {
        if (received == null) return;
        final String idGroup = currentIdGroup();
        if (idGroup == null) return;

        final ArrayList<modelMessageGroup> incoming = new ArrayList<>();
        final LinkedHashSet<String> authors = new LinkedHashSet<>();
        for (modelMessageGroup message : received) {
            if (message == null) continue;
            message.setObsolete(expiry.isObsolete(message.getDate(), message.getIdUser()));
            incoming.add(message);
            authors.add(message.getIdUser());
        }
        requestAuthors(authors);

        // like addAll: the list and its announcements change as one, on the display thread
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            final ArrayList<modelMessageGroup> list = session.groups().messages(idGroup);
            if (list == null) return;
            final List<MessageChange> changes = MessageList.resume(list, incoming);
            if (idGroup.equals(currentIdGroup())) announce(changes);
        });
    }

    /**
     * Removes the message deleted by its author. The group's list and the announcement to RecyclerView change as one,
     * on the display thread; if the screen shows another group, the kept list changes without announcing anything.
     */
    public void removeMessage(@NonNull String idGroup, @NonNull String idMessage) {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            final ArrayList<modelMessageGroup> list = session.groups().messages(idGroup);
            if (list == null) return;

            final List<MessageChange> changes = MessageList.removeMessage(list, idMessage);
            if (idGroup.equals(currentIdGroup())) announce(changes);
        });
    }

    /**
     * Remove by id.
     *
     * @param idMessage the id message
     */
    public void obsoleteById(@Nullable String idMessage) {
        if (idMessage == null) return;
        // the list and its announcement change together, on the display thread, as everywhere else
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            final ArrayList<modelMessageGroup> list = messages();
            if (list == null) return;
            // a message expiring does not affect a reload in progress: the indicator stays as it is
            final List<MessageChange> changes = MessageList.markObsolete(list, idMessage);
            if (!changes.isEmpty()) announce(changes);
        });
    }

    /**
     * Adds a message that arrived from the stream.
     *
     * <p>The work is done in one block on the display thread: the list RecyclerView reads never changes elsewhere,
     * and the announcements match what it contains.
     *
     * @param parent       the parent
     * @param message      the message
     * @param reverseOrder the reverse order
     */
    public void add(@NonNull RecyclerView parent, @Nullable modelMessageGroup message, boolean reverseOrder) {
        if (message == null) return;
        final String idGroup = currentIdGroup();
        if (idGroup == null) return;

        final LinkedHashSet<String> authors = new LinkedHashSet<>();
        authors.add(message.getIdUser());
        requestAuthors(authors);

        fonctionCallHandlerSecure.runOnUiThread(() -> insertMessage(parent, idGroup, message, reverseOrder));
    }

    /**
     * Requests all at once the profiles of the authors that memory does not know yet.
     *
     * <p>The list no longer fetches avatars: each row loads its own when it is bound ({@code UserAvatarLoader}), as
     * soon as the profile is known. There remained here one {@code getUserService} call per message — a network
     * request and, on a worker thread, a 5 s wait per author — followed by a download that refreshed the author's
     * rows; a single grouped request is enough.
     */
    private void requestAuthors(@NonNull Collection<String> idUsers) {
        final ArrayList<String> ids = new ArrayList<>();
        for (String idUser : idUsers) {
            if (idUser != null) ids.add(idUser);
        }
        if (!ids.isEmpty()) session.users().request(ids);
    }

    /**
     * Files a message that arrived into the group's list, on the display thread, then scrolls to it if it is
     * displayed. The rules of call presence are those of {@link MessageList}.
     */
    private void insertMessage(@NonNull RecyclerView parent, @NonNull String idGroup,
                               @NonNull modelMessageGroup message, boolean reverseOrder) {
        final ArrayList<modelMessageGroup> list = session.groups().messages(idGroup);
        if (list == null) return;

        // the screen may be showing another group since the message arrived: nothing to announce then, and only a
        // real message is kept for future display
        if (!idGroup.equals(currentIdGroup())) {
            if (message.getTagMessage() == notificationMessageWs) session.groups().addMessage(idGroup, reverseOrder, message);
            return;
        }

        final List<MessageChange> changes = MessageList.insert(list, message, reverseOrder);
        if (changes.isEmpty()) return;
        endReload();
        announce(changes);

        for (MessageChange change : changes) {
            if (change.kind() == MessageChange.Kind.INSERTED) {
                // getItemCount() designates a position beyond the last element
                parent.smoothScrollToPosition(reverseOrder ? 0 : Math.max(0, getItemCount() - 1));
                break;
            }
        }
    }

    /**
     * Add reload.
     *
     * @param parent the parent
     */
    public void addReload(@NonNull RecyclerView parent) {
        final ArrayList<modelMessageGroup> list = messages();
        if (list == null) return;

        // a single waiting row, even if scrolling asks for another loading before the first one ends
        final List<MessageChange> changes = MessageList.addWaitRow(list);
        if (changes.isEmpty()) return;
        announce(changes);
        parent.smoothScrollToPosition(0);
    }

    /**
     * Removes the waiting row of a reload, and clears the loading indicator.
     *
     * <p>It was not removed anywhere: the null inserted by {@link #addReload} stayed in the group's shared list,
     * where every traversal met it. {@link #addAll} removes it when the messages arrive; this covers the failure of
     * the loading.
     */
    public void removeReload() {
        // removed off the display thread then announced later, the row was already missing from the list while
        // RecyclerView still counted it: both are now done in one block, on the display thread
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            final ArrayList<modelMessageGroup> list = messages();
            final List<MessageChange> changes = list != null
                    ? MessageList.removeWaitRow(list) : Collections.<MessageChange>emptyList();
            announce(changes);
            endReload();
        });
    }

}
