package com.project_t48.t8.chat;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.adapter.MessageListAdapter;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionLoadUsers;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.interfaces.interfaceOnLoadMoreListener;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelRequestGroup;
import com.projectt48.T7.chat.MessageList;
import com.projectt48.T7.records.messagePage;
import com.projectt48.T7.records.result;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import com.projectt48.T7.chat.MessageMerge;

/**
 * Loads the old messages of the displayed group, when the list is scrolled up to the top.
 *
 * <p>The list's adapter notifies this loader ({@link #onLoadMore()}); it places a waiting row at the top, requests
 * the page written before the oldest message of the list, « Taille d'importation » messages (owner, 2026-12-06: « une
 * vraie pagination »; HiF 2.0.0-beta-97, T7 1.15.0), and only adds to the list those it does not have. When HiF says
 * nothing older is left, the group asks no more ({@link HistoryPages}); when the page fits on the screen, the next
 * one comes without a scroll. A failure only removes the waiting row: the real-time connection belongs to the
 * service, not to the screen.
 */
public final class ChatHistoryLoader implements interfaceOnLoadMoreListener {

    private static final String TAG = "ChatHistoryLoader";

    /**
     * How long after a page is shown the screen is measured: its rows are laid out at the next frame, after the merge is
     * told to the list.
     */
    private static final long MEASURE_AFTER_MS = 250;

    /**
     * What the screen does when authors' profiles arrive: nothing, they feed the cache.
     */
    private static final fonctionLoadUsers.listener IGNORE_PROFILES = new fonctionLoadUsers.listener() {
        @Override
        public void FinishedUserForGroup(@Nullable String idGroup, @Nullable enumRefKeyCommon keyCommon,
                                         @Nullable ArrayList<modelGroup> groups) {
        }

        @Override
        public void FinishedUserForRequestGroup(@Nullable ArrayList<modelRequestGroup> requestGroupUsers) {
        }
    };

    /**
     * The chat session: the group's message list, and the authors' profiles that arrive.
     */
    private final ChatSession session;
    private final RecyclerView messagesContainer;
    private final Supplier<modelGroup> currentGroup;
    private final Supplier<MessageListAdapter> adapterSource;
    /** The server of the chat: its messages and its authors are read there (HiF DISCUSSION.md phase 3). */
    private final Supplier<ChatServer> server;
    /** The groups of this pane whose whole history is shown. */
    private final HistoryPages pages = new HistoryPages();
    /**
     * Read by the network callbacks, given back on the display thread.
     */
    @Nullable
    private volatile Context context;

    /**
     * @param session           the chat session
     * @param messagesContainer the message list, where the waiting row is announced
     * @param currentGroup      the displayed group, or {@code null}
     * @param adapter           the list's adapter, or {@code null} as long as it does not exist
     */
    public ChatHistoryLoader(@NonNull Context context, @NonNull ChatSession session,
                             @NonNull RecyclerView messagesContainer,
                             @NonNull Supplier<modelGroup> currentGroup,
                             @NonNull Supplier<MessageListAdapter> adapter,
                             @NonNull Supplier<ChatServer> server) {
        this.server = server;
        this.context = context;
        this.session = session;
        this.messagesContainer = messagesContainer;
        this.currentGroup = currentGroup;
        this.adapterSource = adapter;
    }

    /**
     * Gives the context back: a loading in progress that ends afterwards no longer touches the screen.
     */
    public void release() {
        context = null;
    }

    @Override
    public void onLoadMore() {
        final MessageListAdapter adapter = adapterSource.get();
        if (adapter != null && adapter.isReloading()) {
            fonctionCallHandlerSecure.runOnUiThread(() -> {
                adapter.addReload(messagesContainer);
                load();
            });
        }
    }

    private void load() {
        final Context ctx = context;
        final MessageListAdapter adapter = adapterSource.get();
        final modelGroup group = currentGroup.get();
        if (ctx == null || adapter == null || group == null || group.getIdGroup() == null || !adapter.isReloading()) {
            // the waiting row and the flag of the load go: they would hold every later scroll
            if (adapter != null) adapter.removeReload();
            return;
        }

        final String idGroup = group.getIdGroup();
        if (pages.isComplete(idGroup)) {
            Log.i(TAG, "groupe " + idGroup + " : tout son historique est déjà là, rien de plus ancien à demander");
            adapter.removeReload();
            return;
        }
        final int size = fonctionUserPreferences.getSizeImport();
        final modelMessageGroup oldest = HistoryPages.oldest(session.groups().messages(idGroup));
        final ChatServer here = server.get();
        Log.i(TAG, "groupe " + idGroup + " : page de " + size + " messages "
                + (oldest == null ? "(les derniers)" : "avant " + oldest.getIdMessage() + " (" + oldest.getDate() + ")")
                + (here.address().isEmpty() ? "" : " sur " + here.address()));

        final t8Call.onResult<messagePage> answer = new t8Call.onResult<messagePage>() {
            @Override
            public void onSuccess(messagePage page) {
                onLoaded(idGroup, page);
            }

            @Override
            public void onFailure(@Nullable String reason) {
                Log.w(TAG, "groupe " + idGroup + " : page non lue (" + reason + ")");
                onFailed(reason);
            }
        };
        if (here.address().isEmpty()) {
            t8Call.run(() -> page(t8Client.get(ctx).messages(), idGroup, oldest, size), answer);
        } else {
            // an instance's pane: its own messages, read on it
            here.call(client -> page(client.messages(), idGroup, oldest, size), answer);
        }
    }

    /** The page above {@code oldest}, or the latest one when the list holds no message. */
    private static result<messagePage> page(@NonNull com.projectt48.T7.api.messages messages, @NonNull String idGroup,
                                            @Nullable modelMessageGroup oldest, int size) {
        return oldest == null ? messages.latest(idGroup, size) : messages.before(idGroup, oldest, size);
    }

    private void onLoaded(@NonNull String idGroup, @Nullable messagePage page) {
        final Context ctx = context;
        final MessageListAdapter adapter = adapterSource.get();
        final modelGroup group = currentGroup.get();
        if (ctx == null || adapter == null) return;
        if (page != null && !page.more()) {
            pages.ended(idGroup);
            Log.i(TAG, "groupe " + idGroup + " : HiF n'a rien de plus ancien, les remontées ne demandent plus rien");
        }
        if (group == null || !idGroup.equals(group.getIdGroup())) {
            // the screen shows another group now: the page is dropped, and the waiting row leaves the group it was put in
            final ArrayList<modelMessageGroup> left = session.groups().messages(idGroup);
            if (left != null) fonctionCallHandlerSecure.runOnUiThread(() -> MessageList.removeWaitRow(left));
            adapter.removeReload();
            return;
        }

        final List<modelMessageGroup> received = page == null ? null : page.messages();

        // the profiles feed the display cache; the screen expects nothing from their arrival, the messages are
        // already there. Only the authors of this page, each once.
        final ArrayList<String> authors = MessageMerge.authorsOf(received);
        if (!authors.isEmpty() && !server.get().address().isEmpty()) {
            // an instance's authors are asked of it, through the directory of its pane
            session.users().request(authors);
        } else if (!authors.isEmpty()) {
            try {
                new fonctionLoadUsers(ctx, session, IGNORE_PROFILES, authors, idGroup).send();
            } catch (RuntimeException e) {
                // a missing profile must not prevent the page from being displayed: the error is read in the log
                Log.w(TAG, "profils des auteurs non demandés", e);
            }
        }

        final ArrayList<modelMessageGroup> current = session.groups().messages(idGroup);
        if (received == null || current == null) {
            fonctionSnackBarService.make(ctx, ctx.getResources().getString(R.string.error_load_message_title), Snackbar.LENGTH_LONG).show();
            adapter.removeReload();
            return;
        }

        // a page may overlap what the list already holds (the stream, a re-read): only those the list does not have
        // are kept, otherwise each reload doubled it.
        // addAll removes the waiting row, announces the insertion and clears the loading indicator: it used to stay
        // raised, and reloading never started again
        adapter.addAll(MessageMerge.missing(MessageMerge.idsOf(current), new ArrayList<>(received)), true);
        if (page.more()) fillScreen(idGroup);
    }

    /**
     * The page fits on the screen: there is nothing to scroll up with, so the next one is asked without a scroll, until
     * the list is taller than the screen or the history ends.
     */
    private void fillScreen(@NonNull String idGroup) {
        messagesContainer.postDelayed(() -> {
            final MessageListAdapter adapter = adapterSource.get();
            final modelGroup group = currentGroup.get();
            if (context == null || adapter == null || group == null || !idGroup.equals(group.getIdGroup())) return;
            if (pages.isComplete(idGroup) || messagesContainer.canScrollVertically(-1)
                    || messagesContainer.canScrollVertically(1)) return;
            if (!adapter.startReload()) return;
            Log.i(TAG, "groupe " + idGroup + " : la page tient à l'écran, la suivante vient sans défilement");
            adapter.addReload(messagesContainer);
            load();
        }, MEASURE_AFTER_MS);
    }

    private void onFailed(@Nullable String reason) {
        final Context ctx = context;
        final MessageListAdapter adapter = adapterSource.get();
        if (ctx == null || adapter == null) return;

        // a loading that fails during a mere scroll does not cut the chat: the real-time connection belongs to the
        // service. The waiting row must not stay after a failure; only the waiting indicator is removed.
        adapter.removeReload();
        fonctionSnackBarService.make(ctx, ctx.getResources().getString(R.string.error_text_url_server), Snackbar.LENGTH_LONG).show();
    }
}
