package com.project_t48.t8.chat;

import com.projectt48.T7.account.SpaceRights;
import com.projectt48.T7.chat.ConversationSide;
import com.project_t48.t8.conversation.ConversationWritings;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.adapter.MessageListAdapter;
import com.project_t48.t8.appelReseau.callDownloadImageUrl;
import com.projectt48.T6.enums.enumWs;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionCompilCircleRule;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionPreCachingLayoutManager;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelReportedWsResponse;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import com.projectt48.T7.chat.MurmurBoard;
import com.projectt48.T7.chat.MessageExpiry;
import com.projectt48.T7.chat.MessageList;
import com.projectt48.T7.chat.MessageMerge;

/**
 * The chat of a panel: the message list of the displayed group, the input, the attachments and the history. It is the
 * facade that the chat service (and the bubble) uses; each role is held by a separate component, which the controller
 * creates, links and closes:
 *
 * <ul>
 *   <li>{@link ChatComposer} — the field, the send button, the drafts, the typing announcement;</li>
 *   <li>{@link AttachmentComposer} — the attachments, from the picker and the camera;</li>
 *   <li>{@link ChatHistoryLoader} — the old messages, at the top of the list;</li>
 *   <li>{@link MessageActions} — vote, edit, record a message;</li>
 *   <li>{@link MediaPreviewPopup} — the preview of an image;</li>
 *   <li>{@link MessageExpiry} — the display time of messages.</li>
 * </ul>
 *
 * <p>It is only built through {@link #create} and closed through {@link #release()}: the bubble that carries it does
 * so when it withdraws.
 */
public class ChatController {

    /**
     * The display time of a message, by author: that of their circle. Read by the stream's threads as well as by the
     * display; the adapter and the rows' timer share it.
     */
    private final MessageExpiry expiry;

    /**
     * The view's context, given back by {@link #release()}.
     *
     * <p>It was static and reassigned by each constructor: two open conversations therefore shared the context of the
     * last one, and the context outlived the view. It is declared « nullable » because it is: after the bubble
     * closes, nothing uses it any more.
     */
    @Nullable
    private volatile Context context;
    /**
     * True after {@link #release()}: the controller no longer answers anything. Read by the stream's threads as well
     * as by the display.
     */
    private volatile boolean released = false;
    /**
     * The Parent.
     */
    @NonNull
    private final View parent;
    /**
     * The chat session: the connected groups and their messages, the authors' profiles.
     */
    @NonNull
    private final ChatSession session;
    /**
     * The loading of old messages, when the list is scrolled up to the top.
     */
    private final ChatHistoryLoader history;
    /**
     * Vote for, edit and record a message.
     */
    private final MessageActions actions;
    /**
     * The preview of an image of a message.
     */
    private final MediaPreviewPopup preview;
    /**
     * The attachments of the message being written: the picker, the camera, the strip of thumbnails.
     */
    private final AttachmentComposer attachments;
    /**
     * The input area: the field, the send button, the draft of each group, the typing announcement.
     */
    private final ChatComposer composer;
    /** The form chosen for the next message (HiF FORMATS.md). */
    private final FormatDraft formats = new FormatDraft();
    /**
     * The message list. It was public and modifiable from everywhere; no one read it from outside, and the chat's
     * state only changes through the methods of this class.
     */
    private final RecyclerView messagesContainer;
    /**
     * The Adapter.
     */
    private volatile MessageListAdapter adapter;
    /**
     * The displayed group: written on the display thread, read by the stream's threads.
     */
    private volatile modelGroup currentModelGroup;

    /**
     * « Il écrit » : one line under the messages for the group shown, naming everyone typing there (defect D15 of the
     * tests of 2026-11-25, HiF IL-ECRIT.md §6). It reads the {@link MurmurBoard}; no row of the list any more.
     */
    @Nullable
    private final View typingBar;
    @Nullable
    private final TextView typingLine;
    /** While the line shows, it is read again this often: a typist not heard for a minute goes. */
    private static final long TYPING_TICK_MS = 10_000;
    private final Handler typingTimer = new Handler(Looper.getMainLooper());
    private final Runnable typingTick = this::renderTyping;
    private final MurmurBoard.Listener typingListener = this::onTypingChanged;

    /** The board changed for a group of a server: the line follows when it is the group shown here. Any thread. */
    private void onTypingChanged(@NonNull String changedServer, @NonNull String idGroup) {
        if (released || !changedServer.equals(chatServer.address())) return;
        final modelGroup shown = currentModelGroup;
        if (shown != null && idGroup.equals(shown.getIdGroup())) fonctionCallHandlerSecure.runOnUiThread(this::renderTyping);
    }

    /**
     * Creates the controller of a chat panel. It lives until {@link #release()}, which the caller must call when the
     * panel disappears (the bubble does so when it withdraws).
     *
     * @param context the bubble's context
     * @param parent  the chat panel (the message list, the input, the attachments)
     * @param session the chat session
     */
    public static ChatController create(@NonNull Context context, @NonNull View parent, @NonNull ChatSession session) {
        return create(context, parent, session, ChatServers.main());
    }

    /**
     * The chat of one server of the bubble (HiF DISCUSSION.md phase 3): its session, and the server it talks to (the
     * main server, or a favourite instance).
     */
    public static ChatController create(@NonNull Context context, @NonNull View parent, @NonNull ChatSession session,
                                        @NonNull ChatServer server) {
        return new ChatController(context, parent, session, server);
    }

    /** The server this chat talks to: its account, its keys, its stream, its send queue. */
    @NonNull
    private final ChatServer chatServer;

    /** The list's own background (none in its layout): shown wherever a group has no picture of its own. */
    @Nullable
    private final android.graphics.drawable.Drawable listBackground;
    /** The background asked for last ({@link GroupBackground#key}): a picture of any other one is dropped. */
    @Nullable
    private volatile String backgroundWanted;

    private ChatController(Context context, @NonNull View parent, @NonNull ChatSession session,
                           @NonNull ChatServer chatServer) {
        this.context = context;
        this.session = session;
        this.chatServer = chatServer;
        this.parent = parent;
        this.expiry = MessageExpiry.create(idUser -> {
            // time computed by HiF; as long as HiF has not told it, nothing is hidden
            final long display = SpaceRights.timeDisplayIn(chatServer.rights(), idUser, getCurrentGroup(),
                    fonctionCompilCircleRule.timeDisplayOf(session, idUser));
            return display > 0 ? new MessageExpiry.Limit(display, true) : new MessageExpiry.Limit(Long.MAX_VALUE, false);
        }, ChatState.clock());
        this.messagesContainer = parent.findViewById(R.id.dynamic);
        this.listBackground = parent.getBackground();
        this.typingBar = parent.findViewById(R.id.typing_bar);
        // the line "is typing" is a round micro-card under the messages (UI v2 part 5)
        typingBar.setBackground(com.project_t48.t8.design.Look.of(context).micro(true));
        this.typingLine = parent.findViewById(R.id.typing_line);

        actions = new MessageActions(context, this::getCurrentGroup, this::server);
        attachments = new AttachmentComposer(context, session, parent, this::getCurrentGroup, this::server,
                (idGroup, idUser, idMessage, media, format) -> actions.record(idGroup, idUser, idMessage, "", media,
                        format, Snackbar.LENGTH_SHORT));
        // the form of the next message (HiF FORMATS.md), shared by the field and the attachments
        formats.bind(parent.findViewById(R.id.include));
        attachments.useFormats(formats);
        attachments.useWall(this::openWall);
        composer = new ChatComposer(context, parent, this::getCurrentGroup, () -> adapter, this::server,
                new ChatComposer.Listener() {
            @Override
            public boolean hasAttachments() {
                return attachments.hasAttachments();
            }

            @Override
            public void sendAttachments(@NonNull String idMessage) {
                attachments.send(idMessage);
            }

            @Override
            public void typingChanged() {
                // « Vous écrivez… » follows this field (owner, 2026-12-06)
                if (!released) fonctionCallHandlerSecure.runOnUiThread(ChatController.this::renderTyping);
            }
        });
        composer.useFormats(formats);
        history = new ChatHistoryLoader(context, session, messagesContainer, this::getCurrentGroup, () -> adapter,
                this::server);
        preview = new MediaPreviewPopup(context);
        setUpList();
        ChatState.murmurs().addListener(typingListener);
        ConversationWritings.listen(writingListener);
    }

    /**
     * Closes the controller: the bubble that carried it no longer exists. The components give back their views and
     * their context, the list lets go of its adapter, and the calls and callbacks that arrive afterwards do nothing.
     * Without effect the second time.
     *
     * <p>The controller used to retain the context and the listeners of its views as long as the bubble; it is now up
     * to the bubble to close it when it withdraws.
     */
    /** The wall of the group shown (HiF FORMATS.md): a tile touched brings the list to its message. */
    private void openWall() {
        final Context ctx = context;
        final modelGroup group = getCurrentGroup();
        if (ctx == null || group == null || group.getIdGroup() == null) return;
        final java.util.List<com.projectt48.T6.model.modelMessageGroup> held = session.groups().messages(group.getIdGroup());
        if (held == null) return;
        GroupWall.show(ctx, new java.util.ArrayList<>(held), chatServer.idUser(), idMessage -> {
            final MessageListAdapter shown = adapter;
            if (shown == null) return;
            final int position = shown.getItemIdPosition(idMessage);
            if (position >= 0) messagesContainer.scrollToPosition(position);
        });
    }

    public void release() {
        if (released) return;
        released = true;
        ChatState.murmurs().removeListener(typingListener);
        ConversationWritings.unlisten(writingListener);
        adapter = null;
        currentModelGroup = null;
        context = null;
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            typingTimer.removeCallbacks(typingTick);
            composer.release();
            attachments.release();
            formats.unbind();
            history.release();
            actions.release();
            preview.release();
            messagesContainer.setAdapter(null);
        });
    }

    /** {@code idUser} left the stream of this chat's server: it types nowhere there any more (D15). */
    public void removeUserFromPreCallFromAllGroup(@NonNull String idUser) {
        ChatState.murmurs().removeAuthor(chatServer.address(), idUser);
    }

    /**
     * Shows the « il écrit » line of the group shown, or hides it; on the main thread. The account itself counts when
     * it types there on another device, and when it types in this field (owner, 2026-12-06: « Vous écrivez… »).
     */
    private void renderTyping() {
        typingTimer.removeCallbacks(typingTick);
        final View bar = typingBar;
        final TextView line = typingLine;
        if (bar == null || line == null) return;
        final Context ctx = context;
        final modelGroup shown = currentModelGroup;
        if (released || ctx == null || shown == null || shown.getIdGroup() == null) {
            bar.setVisibility(View.GONE);
            return;
        }
        final List<String> typists = ChatState.murmurs().typists(chatServer.address(), shown.getIdGroup(),
                System.currentTimeMillis());
        final String own = chatServer.idUser();
        final boolean here = composer.isTypingIn(chatServer, shown.getIdGroup());
        final boolean you = own != null && typists.remove(own) && !here;
        final List<String> names = new ArrayList<>();
        for (String idUser : typists) {
            final com.projectt48.T6.model.modelUserWs user = session.users().await(idUser);
            names.add(user != null && user.getName() != null ? user.getName() : ctx.getString(R.string.user_unknown));
        }
        final String text = TypingLine.text(names, you, here, typingTexts(ctx));
        if (text == null) {
            bar.setVisibility(View.GONE);
            return;
        }
        line.setText(text);
        bar.setVisibility(View.VISIBLE);
        typingTimer.postDelayed(typingTick, TYPING_TICK_MS);
    }

    @NonNull
    private static TypingLine.Texts typingTexts(@NonNull Context ctx) {
        return new TypingLine.Texts() {
            @NonNull
            @Override
            public String one(@NonNull String name) {
                return ctx.getString(R.string.typing_one, name);
            }

            @NonNull
            @Override
            public String two(@NonNull String first, @NonNull String second) {
                return ctx.getString(R.string.typing_two, first, second);
            }

            @NonNull
            @Override
            public String many(@NonNull String first, @NonNull String second, int others) {
                return ctx.getResources().getQuantityString(R.plurals.typing_many, others, first, second, others);
            }

            @NonNull
            @Override
            public String you() {
                return ctx.getString(R.string.typing_you);
            }

            @NonNull
            @Override
            public String youToo(@NonNull String others) {
                return ctx.getString(R.string.typing_you_too, others);
            }

            @NonNull
            @Override
            public String here() {
                return ctx.getString(R.string.typing_here);
            }

            @NonNull
            @Override
            public String hereToo(@NonNull String others) {
                return ctx.getString(R.string.typing_here_too, others);
            }
        };
    }

    /**
     * The displayed rows are bound again, in place. This call was named {@code removeAllMessage} and removed nothing:
     * the group's list stays as it is (a stream outage does not touch it, and opening another group sets the adapter
     * again), only the display is refreshed.
     */
    public void refreshMessages() {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            final MessageListAdapter messages = adapter;
            if (messages != null) messages.refreshRows();
        });
    }

    /**
     * A message was deleted by its author: its row disappears from the group's list, with nothing in its place. The
     * list and the announcement to RecyclerView change as one, on the display thread.
     */
    public void removeMessage(@NonNull String idGroup, @NonNull String idMessage) {
        if (released) return;
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            if (released) return;
            final MessageListAdapter messages = adapter;
            if (messages != null) {
                messages.removeMessage(idGroup, idMessage);
                return;
            }
            // no group has been displayed yet: only the kept list has the message to remove
            final ArrayList<modelMessageGroup> list = session.groups().messages(idGroup);
            if (list != null) MessageList.removeMessage(list, idMessage);
        });
    }

    /**
     * A group was deleted by its creator: its draft is forgotten and, if it was displayed, the panel no longer shows
     * any (the service opens another group if one remains). The group is no longer in the session when this runs: the
     * displayed list reads as empty.
     */
    public void groupDeleted(@NonNull String idGroup) {
        if (released) return;
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            if (released) return;
            final modelGroup shown = currentModelGroup;
            final boolean wasShown = shown != null && idGroup.equals(shown.getIdGroup());
            if (wasShown) currentModelGroup = null;
            composer.onGroupDeleted(idGroup, wasShown);
            if (wasShown) renderTyping();

            // the displayed group's list reads as empty: everything RecyclerView showed is to be redrawn, and the
            // former number of rows is no longer known (the session has already removed the group)
            final MessageListAdapter messages = adapter;
            if (wasShown && messages != null) messages.listGone();
        });
    }

    /**
     * Display message report.
     *
     * @param reported the reported
     */
    public void displayMessageReport(@NonNull modelReportedWsResponse reported) {
        // idExtra designates the reported message
        final String idMessage = reported.getIdExtra();
        if (released || idMessage == null) return;

        final Map<String, modelGroup> snapshot = session.groups().snapshotMap();

        for (Map.Entry<String, modelGroup> entry : snapshot.entrySet()) {
            final modelGroup group = entry.getValue();
            final ArrayList<modelMessageGroup> tempoList = group != null && group.getInfoMessage() != null
                    ? group.getInfoMessage().getMessageGroups() : null;
            if (tempoList == null) continue;

            int found = -1;
            synchronized (tempoList) {
                for (int i = 0; i < tempoList.size(); i++) {
                    final modelMessageGroup message = tempoList.get(i);
                    if (message != null && idMessage.equals(message.getIdMessage())) {
                        message.setUserReported(true);
                        found = i;
                        break;
                    }
                }
            }
            if (found < 0) continue;

            // the message's identifier was what got compared with the displayed group's; it is the group where the
            // message was found that must be the screen's
            final String idGroupOfMessage = entry.getKey();
            fonctionCallHandlerSecure.runOnUiThread(() -> {
                final modelGroup shown = getCurrentGroup();
                final MessageListAdapter messages = adapter;
                if (messages != null && shown != null && idGroupOfMessage != null
                        && idGroupOfMessage.equals(shown.getIdGroup())) {
                    // the position is read again here: the list may have moved since the search (message arrived,
                    // waiting row of a reload), and the index found then designated another row
                    final int position = messages.getItemIdPosition(idMessage);
                    if (position >= 0) messages.notifyItemChanged(position);
                }
            });
            return;
        }
    }

    public modelGroup getCurrentGroup() {
        return this.currentModelGroup;
    }

    /** The server of this chat (HiF DISCUSSION.md phase 3): the main server, or the favourite of its pane. */
    @NonNull
    public ChatServer server() {
        return chatServer;
    }

    private void actualizeList() {
        final modelGroup shown = getCurrentGroup();
        if (shown == null) return;
        expiry.refresh(session.groups().messages(shown.getIdGroup()));
    }

    /** What learns the group shown, each time one is shown: the pills of the opened bubble (UI v2 part 5). */
    @Nullable
    private java.util.function.Consumer<modelGroup> onGroupShown;

    public void setOnGroupShown(@Nullable java.util.function.Consumer<modelGroup> onGroupShown) {
        this.onGroupShown = onGroupShown;
    }

    /**
     * Display group.
     *
     * @param group the group
     */
    public void displayGroup(modelGroup group) {
        if (released) return;
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            // closed between the call and its execution: nothing to display
            final Context ctx = context;
            if (released || ctx == null) return;

            // a short transition instead of the circle drawn at each group opened (BULLE-V2 C6): the messages of the
            // group fade in; an animator, cut with the animations of the device
            parent.setVisibility(View.VISIBLE);
            messagesContainer.animate().cancel();
            messagesContainer.setAlpha(0f);
            messagesContainer.animate().alpha(1f)
                    .setDuration(ctx.getResources().getInteger(R.integer.motion_short)).start();
            final modelGroup before = currentModelGroup;
            currentModelGroup = group;
            // in its own space an account's messages last longer (SpaceRights): the times kept are asked again
            if (before != null && before.isSpace() || group != null && group.isSpace()) MessageExpiry.rulesChanged();
            // the pill of the group shown in the opened bubble (UI v2 part 5)
            final java.util.function.Consumer<modelGroup> shown = onGroupShown;
            if (shown != null) shown.accept(group);

            actualizeList();
            session.users().await(chatServer.idUser());

            showBackground(ctx, group);

            final MessageListAdapter shownAdapter = getAdapter(messagesContainer);
            messagesContainer.setAdapter(shownAdapter);
            formats.clear();
            composer.onGroupOpened();
            attachments.onGroupOpened();
            showSide(group);
            // the typists of the group, heard while it was not shown (D15)
            renderTyping();
        });
    }

    /** The banished account of a conversation may write, or no longer: the conversation shown says it at once. */
    private final ConversationWritings.Listener writingListener = (idGroup, writing) -> {
        final modelGroup shown = getCurrentGroup();
        if (released || shown == null || !idGroup.equals(shown.getIdGroup())) return;
        shown.setConversationWriting(writing);
        showSide(shown);
    };

    /** Where the account stands in a conversation with the 13th circle (HiF UNDERGROUND.md §6.4). */
    private void showSide(@NonNull modelGroup group) {
        final ConversationSide side = session.reports().conversationSide(group, chatServer.idUser());
        composer.onSide(side);
        attachments.onSide(side);
    }

    /**
     * The background of the group shown (HiF BUGS-2026-12-01.md §2): its picture when it has one and it arrives while
     * the group is still shown; the list's own background otherwise — never the picture of the group shown before, nor
     * the « image introuvable » one. Logcat: {@code T8Background}.
     */
    private void showBackground(@NonNull Context ctx, @NonNull modelGroup group) {
        final String path = group.getBackground();
        final String wanted = GroupBackground.key(group.getIdGroup(), path);
        backgroundWanted = wanted;
        final int size = fonctionModificationInterface.convertDpToPx(ctx, 300);
        new callDownloadImageUrl(ctx, group.getIdGroup(), path, size, size, parent, listBackground,
                () -> !released && wanted.equals(backgroundWanted),
                chatServer.address().isEmpty() ? "serveur principal" : chatServer.address()).executeOrder();
    }

    /**
     * Adds to the list a message that arrived from the stream, at the bottom. The waiting row of a reload is removed
     * by the adapter when what it waits for arrives: announcing its removal here, without removing it from the list,
     * put RecyclerView out of step.
     */
    private void displayMessage(@NonNull MessageListAdapter messages, @NonNull modelMessageGroup message) {
        messages.add(messagesContainer, message, false);
    }

    /**
     * Sets up the message list, only once: its settings do not depend on the displayed group. Redoing them at each
     * opened group recreated its layout manager.
     */
    private void setUpList() {
        // ten detached rows kept for scrolling back and forth: forty-five, with two screens of layout ahead, retained
        // enough to fill several screens for one conversation
        messagesContainer.setItemViewCacheSize(10);
        messagesContainer.setNestedScrollingEnabled(false);
        // the last message is at the bottom. The layout manager keeps its predictive animations off: the list is
        // modified by the stream, and an insertion announced during an animation puts RecyclerView out of step. Its
        // extra layout space is the default one (600 px).
        final fonctionPreCachingLayoutManager layoutManager = new fonctionPreCachingLayoutManager(context);
        layoutManager.setOrientation(LinearLayoutManager.VERTICAL);
        layoutManager.setStackFromEnd(true);
        messagesContainer.setLayoutManager(layoutManager);
    }

    /**
     * Gets adapter.
     *
     * @param messagesContainer the messages container
     * @return the adapter
     */
    @Nullable
    public MessageListAdapter getAdapter(@Nullable RecyclerView messagesContainer) {
        final Context ctx = context;
        if (adapter == null && messagesContainer != null && ctx != null) {
            final MessageListAdapter created = new MessageListAdapter(ctx, session, this::getCurrentGroup, expiry, preview,
                    actions, messagesContainer, chatServer::idUser);
            created.setInterfaceOnLoadMoreListener(history);
            adapter = created;
        }
        return adapter;
    }

    /**
     * Messages a server gave for a group over HTTP (an instance's pane reads them so, HiF DISCUSSION.md phase 3): those
     * the group lacks are added at its end, announced to the list when the group is the one shown. On the main thread.
     */
    public void mergeMessages(@NonNull String idGroup, @Nullable java.util.List<modelMessageGroup> received) {
        if (released || received == null) return;
        final java.util.ArrayList<modelMessageGroup> current = session.groups().messages(idGroup);
        if (current == null) return;
        final java.util.ArrayList<modelMessageGroup> missing;
        synchronized (current) {
            missing = MessageMerge.missing(MessageMerge.idsOf(current), received);
        }
        if (missing.isEmpty()) return;
        session.users().request(MessageMerge.authorsOf(missing));
        final modelGroup shown = getCurrentGroup();
        final MessageListAdapter messages = adapter;
        if (messages != null && shown != null && idGroup.equals(shown.getIdGroup())) messages.addAll(missing, false);
        else {
            // each at the place of its date, not at the end (bug of 2026-12-01: the order of the messages)
            final DatedMerge.Result merged = DatedMerge.merge(current, missing);
            android.util.Log.i(DatedMerge.TAG, "messages du groupe " + idGroup + " (pas à l'écran) : "
                    + merged.placed().describe());
        }
    }

    /**
     * Include message group.
     *
     * @param messageGroup the message group
     */
    /**
     * A member left the group {@code idGroup}: a line of its feed says it (UI v2 part 5, HiF BULLE-V2.md C7, owner Q2),
     * at once if the group is shown, when it opens otherwise. The bubble's list of notifications said it before.
     */
    public void memberLeft(@NonNull String idGroup, @NonNull String idUser) {
        if (released) return;
        final long now = System.currentTimeMillis();
        if (!FeedLines.fresh(idGroup, idUser, now)) {
            android.util.Log.i("T8Chat", "départ de " + idUser + " du groupe " + idGroup + " déjà écrit : écho ignoré");
            return;
        }
        final modelMessageGroup line = FeedLines.departure(idGroup, idUser, now);
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            if (released) return;
            final modelGroup shown = getCurrentGroup();
            final MessageListAdapter messages = adapter;
            if (messages != null && shown != null && idGroup.equals(shown.getIdGroup())) {
                displayMessage(messages, line);
            } else {
                session.groups().addMessage(idGroup, false, line);
            }
        });
    }

    public void includeMessageGroup(@NonNull modelMessageGroup messageGroup) {
        if (released) return;
        // a typing frame is not a row (D15): the board heard it already (MurmurFrames), and its line follows the board
        final enumWs tag = messageGroup.getTagMessage();
        if (tag == enumWs.presCallMessageWs || tag == enumWs.removePresCallMessageWs) return;
        // an author still unknown is requested along the way, without waiting on this thread: the message is
        // displayed all the same, the row will show a provisional author
        session.users().await(messageGroup.getIdUser());

        final modelGroup shown = getCurrentGroup();
        if (shown != null && shown.getIdGroup() != null && shown.getIdGroup().equals(messageGroup.getIdGroup())) {
            final MessageListAdapter messages = adapter;
            if (messages != null) displayMessage(messages, messageGroup);
        } else {
            if (messageGroup.getTagMessage() == enumWs.notificationMessageWs)
                session.groups().addMessage(messageGroup.getIdGroup(), false, messageGroup);
        }
    }
}
