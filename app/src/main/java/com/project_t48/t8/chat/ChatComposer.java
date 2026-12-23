package com.project_t48.t8.chat;

import com.projectt48.T7.chat.ConversationSide;
import com.project_t48.t8.conversation.ConversationWritings;
import android.content.Context;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.projectt48.T6.model.modelMessageGroup;
import com.project_t48.t8.adapter.MessageListAdapter;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.fonctionIdUtil;
import com.project_t48.t8.outbox.AppOutbox;
import com.projectt48.T7.chat.Limbo;
import com.projectt48.T7.chat.LimboText;
import com.projectt48.T6.enums.enumGroupContent;
import com.projectt48.T6.enums.enumLength;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelKeyGroupUser;

import java.util.function.Supplier;
import com.projectt48.T7.chat.MurmurFrames;
import com.projectt48.T7.chat.Murmur;
import com.projectt48.T7.chat.Drafts;
import com.projectt48.T7.chat.TempleKey;

/**
 * The input area of the chat: the text field, the send button, the draft of each group and the « il écrit »
 * announcement made to the other members.
 *
 * <p>Defect D15 of the tests of 2026-11-25 (HiF IL-ECRIT.md §6): the announcement carries the id of its group; while
 * the drafts are shared (the setting, on by default), it carries the text typed too, sent at most every {@link
 * #DRAFT_EVERY_MS} with the last text winning; HiF gives that text to the account's other devices only. The draft of
 * another device comes back through {@link Drafts} and takes the field once the user stopped typing here.
 *
 * <p>The field's listener is set once, at construction. What depends on the displayed group is read at the moment of
 * the gesture. Sending a text is done here; sending attachments is asked of {@link Listener}, which knows where they
 * are.
 */
public final class ChatComposer {

    /**
     * What the input asks of its neighbours.
     */
    public interface Listener {
        /**
         * True when attachments are waiting: the sending takes them along, and the text is ignored.
         */
        boolean hasAttachments();

        /**
         * Sends the attachments in the message {@code idMessage}.
         */
        void sendAttachments(@NonNull String idMessage);

        /** The typing announced from this field began or ended: the « il écrit » line may change. */
        default void typingChanged() {
        }
    }

    private final EditText input;
    private final ImageButton sendButton;
    /** « N messages en attente d'envoi » above the field: the texts the offline send queue still holds. */
    private final TextView pendingStrip;
    /** The other person is in the 13th circle: what they may do, and the way to change it. */
    private final TextView writingStrip;
    /** Where the account stands in the conversation shown; ordinary for any other group. */
    private ConversationSide side = ConversationSide.ORDINARY;
    /** The server of the group shown (HiF DISCUSSION.md): its account, its keys, its stream, its send queue. */
    private final Supplier<ChatServer> server;

    /** The form chosen for the next message (HiF FORMATS.md); {@code null} until the chat gives it. */
    @Nullable
    private FormatDraft formats;

    /** Shares the form of the next message with the attachments. */
    public void useFormats(@NonNull FormatDraft draft) {
        formats = draft;
    }
    /** The send queue of that server, followed while it is the one shown. */
    private Limbo outbox;
    private final Limbo.Listener outboxListener = new Limbo.Listener() {
        @Override
        public void onLimboChanged() {
            showPending();
        }

        @Override
        public void onRefused(@NonNull String idGroup, @Nullable String reason) {
            final Context ctx = context;
            if (ctx == null) return;
            final int groupRefusal = GroupContentRules.refusalOf(reason);
            com.project_t48.t8.fonction.fonctionSnackBarService.make(ctx,
                    ctx.getString(groupRefusal != 0 ? groupRefusal : R.string.outbox_refused),
                    com.google.android.material.snackbar.Snackbar.LENGTH_LONG).show();
        }
    };
    private final Supplier<modelGroup> currentGroup;
    private final Supplier<MessageListAdapter> adapterSource;
    private final Listener listener;
    private final Murmur presence = Murmur.create(() -> fonctionIdUtil.generate(enumLength.idMedium));
    @Nullable
    private Context context;
    /**
     * True while the application itself writes in the field (draft restored, field emptied after a sending): the
     * listener then announces nothing and does not touch the draft.
     */
    private boolean restoringDraft = false;

    /** The hint of the field as the layout gives it, put back when a group allows text again. */
    @Nullable
    private final CharSequence defaultHint;

    /** The group shown forbids text (HiF APRES-TESTS.md §3): the field stays closed, only media can be sent. */
    private boolean textForbidden = false;

    /**
     * The field's listener: only one for the whole life of the input area. Recreated at each opened group, it left
     * two of them active, hence two typing announcements per keystroke.
     */
    private final TextWatcher textWatcher = new TextWatcher() {

        @Override
        public void afterTextChanged(Editable s) {
        }

        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(@NonNull CharSequence s, int start, int before, int count) {
            onTextEdited(s);
        }
    };

    /**
     * @param chatPanel    the chat panel, where the field and the button are
     * @param currentGroup the displayed group, or {@code null}
     * @param adapter      the adapter of the message list, or {@code null} as long as it does not exist
     */
    public ChatComposer(@NonNull Context context, @NonNull View chatPanel,
                        @NonNull Supplier<modelGroup> currentGroup,
                        @NonNull Supplier<MessageListAdapter> adapter, @NonNull Supplier<ChatServer> server,
                        @NonNull Listener listener) {
        this.context = context;
        this.server = server;
        this.outbox = server.get().outbox();
        this.currentGroup = currentGroup;
        this.adapterSource = adapter;
        this.listener = listener;
        final View rootInclude = chatPanel.findViewById(R.id.include);
        // the input capsule of UI v2 part 5: « + », the field, the round send button
        ComposerCapsule.dress(rootInclude, true);
        this.sendButton = rootInclude.findViewById(R.id.send_message);
        this.input = rootInclude.findViewById(R.id.message_user);
        this.pendingStrip = rootInclude.findViewById(R.id.pending_messages);
        this.writingStrip = rootInclude.findViewById(R.id.conversation_writing);
        this.defaultHint = input.getHint();
        input.addTextChangedListener(textWatcher);
        ChatState.drafts().addListener(draftListener);
        sendButton.setOnClickListener(v -> onSend());
        pendingStrip.setOnClickListener(v -> askAboutPending());
        writingStrip.setOnClickListener(v -> {
            final Context ctx = this.context;
            final modelGroup group = currentGroup.get();
            if (ctx != null && group != null) ConversationWritings.ask(ctx, server.get(), group, side);
        });
        outbox.addListener(outboxListener);
        outbox.refresh();
    }

    /**
     * A group opens: its draft comes back into the field, without a typing announcement. The input of another group
     * does not stay.
     */
    public void onGroupOpened() {
        final modelGroup group = currentGroup.get();
        // the typing announced in the group left ends there (D8)
        if (group == null || !java.util.Objects.equals(group.getIdGroup(), typingIdGroup)
                || typingServer != server.get()) {
            endTyping();
        }
        followOutbox();
        setSilently(ChatState.drafts().draftOf(group != null ? draftKey(group.getIdGroup()) : null));
        applyRestriction(group);
        showPending();
    }

    /** The send queue followed is the one of the server of the group shown. */
    private void followOutbox() {
        final Limbo wanted = server.get().outbox();
        if (wanted == outbox) return;
        outbox.removeListener(outboxListener);
        outbox = wanted;
        outbox.addListener(outboxListener);
        outbox.refresh();
    }

    /** The draft of a group is kept under its server's address: two servers may give the same id to two groups. */
    @Nullable
    private String draftKey(@Nullable String idGroup) {
        return idGroup == null ? null : TempleKey.of(server.get().address(), idGroup);
    }

    /** Shows how many texts of the group shown still wait to be recorded; hidden when none. */
    private void showPending() {
        final Context ctx = context;
        final modelGroup group = currentGroup.get();
        final int count = ctx != null && group != null ? outbox.pending(group.getIdGroup()) : 0;
        if (count == 0) {
            pendingStrip.setVisibility(View.GONE);
            return;
        }
        pendingStrip.setText(ctx.getResources().getQuantityString(R.plurals.outbox_pending, count, count));
        pendingStrip.setVisibility(View.VISIBLE);
    }

    /** The texts waiting in the group shown, to send again now or to give up. */
    private void askAboutPending() {
        final Context ctx = context;
        final modelGroup group = currentGroup.get();
        if (ctx == null || group == null || group.getIdGroup() == null) return;
        final String idGroup = group.getIdGroup();
        final java.util.List<String> words = outbox.pendingWords(idGroup);
        if (words.isEmpty()) return;
        final StringBuilder list = new StringBuilder();
        for (String text : words) {
            if (list.length() > 0) list.append("\n\n");
            list.append("« ").append(text.length() > 120 ? text.substring(0, 120) + "…" : text).append(" »");
        }
        // from the bubble, a dialog must be an overlay window or Android kills T8 (defect D20)
        final WaveWindow window = WaveWindow.create(ctx)
                .title(ctx.getResources().getQuantityString(R.plurals.outbox_pending, words.size(), words.size()))
                .message(ctx.getString(R.string.outbox_dialog_help) + "\n\n" + list);
        window.action(R.string.outbox_retry, WaveWindow.Kind.MAIN, dialog -> {
            dialog.dismiss();
            outbox.retry(idGroup);
        });
        window.action(R.string.outbox_discard, WaveWindow.Kind.DESTRUCTIVE, dialog -> {
            dialog.dismiss();
            outbox.discard(idGroup);
        });
        window.action(R.string.outbox_close, WaveWindow.Kind.NEUTRAL, null);
        window.show("textes en attente");
    }

    /**
     * The content restriction of the group opened (HiF APRES-TESTS.md §3): where its creator forbade text, the field
     * is closed and says so; media can still be sent.
     */
    private void applyRestriction(@Nullable modelGroup group) {
        // a frozen group is read only for everyone, a conversation for its account of the 13th circle until the other
        // person lets it write (HiF UNDERGROUND.md §6.4)
        final boolean frozen = group != null && group.isFrozen();
        final boolean locked = !side.writes();
        textForbidden = frozen || locked || !GroupContentRules.allows(group, enumGroupContent.text);
        input.setEnabled(!textForbidden);
        final Context ctx = context;
        input.setHint(textForbidden && ctx != null
                ? ctx.getString(frozen ? R.string.group_frozen_hint : locked ? R.string.conversation_locked_hint
                : R.string.group_content_text_hint) : defaultHint);
        final boolean open = side == ConversationSide.MAY_OPEN;
        if (open || side == ConversationSide.MAY_CLOSE) {
            writingStrip.setText(open ? R.string.conversation_writing_strip_locked : R.string.conversation_writing_strip_opened);
            writingStrip.setVisibility(View.VISIBLE);
        } else {
            writingStrip.setVisibility(View.GONE);
        }
    }

    /** Where the account stands in the conversation shown (HiF UNDERGROUND.md §6.4): the field and the strip say it. */
    public void onSide(@NonNull ConversationSide shown) {
        side = shown;
        applyRestriction(currentGroup.get());
    }

    /**
     * Writes in the field without the listener seeing a user's keystroke in it.
     */
    private void setSilently(@Nullable CharSequence text) {
        restoringDraft = true;
        try {
            input.setText(text);
        } finally {
            restoringDraft = false;
        }
    }

    /**
     * The group was deleted: its draft is forgotten, and if the field showed it ({@code wasShown}), it is emptied
     * without a typing announcement.
     */
    public void onGroupDeleted(@NonNull String idGroup, boolean wasShown) {
        ChatState.drafts().forget(draftKey(idGroup));
        // nobody is left there to tell the end of typing to
        if (idGroup.equals(typingIdGroup)) forgetTyping();
        if (!wasShown) return;
        setSilently("");
    }

    /**
     * Detaches the field and the button and gives the context back: nothing is announced or sent any more. An
     * announced typing ends first (D8).
     */
    public void release() {
        endTyping();
        ChatState.drafts().removeListener(draftListener);
        input.removeTextChangedListener(textWatcher);
        sendButton.setOnClickListener(null);
        pendingStrip.setOnClickListener(null);
        writingStrip.setOnClickListener(null);
        outbox.removeListener(outboxListener);
        context = null;
    }

    private void onTextEdited(@NonNull CharSequence text) {
        if (restoringDraft) return;
        final modelGroup group = currentGroup.get();
        final MessageListAdapter messages = adapterSource.get();
        if (group == null || messages == null) return;

        // the draft is the whole text of the input: appending the input to it repeated the text at each keystroke
        final String idGroup = group.getIdGroup();
        final long now = System.currentTimeMillis();
        ChatState.drafts().keep(draftKey(idGroup), text, now);

        final ChatServer here = server.get();
        final modelKeyGroupUser key = here.groupKey(idGroup);
        if (key == null) return;
        final String idUser = here.idUser();
        final boolean share = ChatState.drafts().sharing();
        switch (presence.next(text.length(), now)) {
            case TYPING -> {
                cancelDraft();
                announce(here, idGroup, idUser, key.getPresCall(), "il écrit", share ? text.toString() : null);
                typingServer = here;
                typingIdGroup = idGroup;
                draftSentAt = now;
                listener.typingChanged();
            }
            case STOPPED -> {
                // the text is empty: the typing indicator is withdrawn, and the draft everywhere (D15). Erasing one
                // character of a text that keeps others does not withdraw it.
                cancelDraft();
                announce(here, idGroup, idUser, key.getDeletePresCall(), "fin de saisie (texte effacé)",
                        share ? "" : null);
                forgetTyping();
            }
            case NONE -> {
                // the text changed within an announcement: the account's other devices get it (D15)
                if (share && presence.announced()) scheduleDraft(now);
            }
        }
    }

    /**
     * The text typed goes to the account's other devices at most this often (defect D15: two a second); the last text
     * wins, none is lost at the end of a burst.
     */
    static final long DRAFT_EVERY_MS = 500;

    /** When the text typed was last sent with an announcement. */
    private long draftSentAt = 0;
    /** True while a send of the text typed is due ({@link #draftSend}). */
    private boolean draftDue = false;
    private final Runnable draftSend = this::sendDraft;

    /** The text changed: it leaves now, or once {@link #DRAFT_EVERY_MS} after the last one left. */
    private void scheduleDraft(long now) {
        if (draftDue) return;
        final long wait = draftSentAt + DRAFT_EVERY_MS - now;
        if (wait <= 0) {
            sendDraft();
            return;
        }
        draftDue = true;
        input.postDelayed(draftSend, wait);
    }

    private void cancelDraft() {
        if (!draftDue) return;
        draftDue = false;
        input.removeCallbacks(draftSend);
    }

    /** Sends the text of the group where the typing was announced, as it is now, with a new announcement frame. */
    private void sendDraft() {
        draftDue = false;
        final ChatServer where = typingServer;
        final String idGroup = typingIdGroup;
        if (!presence.announced() || where == null || idGroup == null || !ChatState.drafts().sharing()) return;
        final modelKeyGroupUser key = where.groupKey(idGroup);
        if (key == null || key.getPresCall() == null) return;
        draftSentAt = System.currentTimeMillis();
        announce(where, idGroup, where.idUser(), key.getPresCall(), null,
                ChatState.drafts().draftOf(TempleKey.of(where.address(), idGroup)));
    }

    /**
     * The draft of another device of the account, once applied to the store (on the main thread): the field takes it
     * when it shows that group. That device is now the one typing; the announcement of this one is forgotten.
     */
    private final Drafts.Listener draftListener = this::onRemoteDraft;

    private void onRemoteDraft(@NonNull String changedKey, @NonNull String text) {
        final modelGroup group = currentGroup.get();
        if (context == null || group == null || !changedKey.equals(draftKey(group.getIdGroup()))) return;
        if (text.contentEquals(input.getText())) return;
        if (java.util.Objects.equals(group.getIdGroup(), typingIdGroup)) {
            cancelDraft();
            forgetTyping();
        }
        setSilently(text);
        if (input.hasFocus()) input.setSelection(input.getText().length());
        Log.i(TYPING_TAG, "brouillon d'un autre appareil appliqué : groupe " + group.getIdGroup()
                + (text.isEmpty() ? " (effacé)" : ""));
    }

    /**
     * True while this field types in that group of that server: the line « vous écrivez sur un autre appareil » is not
     * shown for it (a HiF older than 2.0.0-beta-89 gave the frame back to the device that sent it).
     */
    public boolean isTypingIn(@NonNull ChatServer where, @NonNull String idGroup) {
        return presence.announced() && typingServer == where && idGroup.equals(typingIdGroup);
    }

    /** The tag of the "is typing" trace in Logcat (defect D15 of the tests of 2026-11-25), sender and receiver. */
    public static final String TYPING_TAG = MurmurFrames.TAG;

    /**
     * Sends an announcement frame. {@code what} names it in Logcat; {@code null} for a draft update, logged at debug
     * level only. The text itself is never logged.
     */
    private void announce(@NonNull ChatServer here, @NonNull String idGroup, @Nullable String idUser,
                          @NonNull String key, @Nullable String what, @Nullable String draft) {
        if (idUser == null) return;
        final boolean relayed = here.relay(
                Murmur.announcement(idGroup, idUser, System.currentTimeMillis(), key, draft));
        final String line = "envoi : " + (what != null ? what : "brouillon") + ", groupe " + idGroup
                + (draft == null ? ", sans brouillon" : ", brouillon de " + draft.length() + " caractère(s)")
                + (relayed ? "" : " (non parti : flux fermé)");
        if (what != null) Log.i(TYPING_TAG, line);
        else Log.d(TYPING_TAG, line);
    }

    /** Where the typing was announced: the group and its server, which the field may have left since. */
    @Nullable
    private ChatServer typingServer;
    @Nullable
    private String typingIdGroup;

    /**
     * Ends an announced typing where it was announced (defect D8 of the tests of 2026-11-24): the field changes group
     * with text in it, or closes. Its text stays as the draft of that group; typing there again announces anew.
     */
    private void endTyping() {
        final ChatServer where = typingServer;
        final String idGroup = typingIdGroup;
        cancelDraft();
        if (presence.announced() && where != null && idGroup != null) {
            final modelKeyGroupUser key = where.groupKey(idGroup);
            if (key != null && key.getDeletePresCall() != null) {
                // the text stays the draft of that group, here and on the account's other devices
                announce(where, idGroup, where.idUser(), key.getDeletePresCall(),
                        "fin de saisie (groupe quitté ou bulle fermée)", ChatState.drafts().sharing()
                                ? ChatState.drafts().draftOf(TempleKey.of(where.address(), idGroup))
                                : null);
            }
        }
        forgetTyping();
    }

    private void forgetTyping() {
        final boolean was = typingIdGroup != null;
        presence.reset();
        typingServer = null;
        typingIdGroup = null;
        if (was) listener.typingChanged();
    }

    private void onSend() {
        final modelGroup group = currentGroup.get();
        if (group == null) return;

        final String idGroup = group.getIdGroup();
        cancelDraft();
        ChatState.drafts().discard(draftKey(idGroup));

        // a line break or spaces left at either end do not leave with the text (seen 2026-12-07: a bubble with an
        // empty last line); trim() and not strip(), which API 29 lacks
        final String text = input.getText().toString().trim();
        // the content restriction of the group (HiF APRES-TESTS.md §3): a text it forbids does not leave
        final enumGroupContent refused = GroupContentRules.refusedText(group, text);
        if (listener.hasAttachments()) {
            sendAttachments(presence.idMessage());
            // the text typed with attachments was erased without being sent: it now follows the attachments, in a
            // message of its own (sendAttachments has already changed the identifier)
            if (refused != null) keepRefused(idGroup, text, refused);
            else if (!TextUtils.isEmpty(text)) sendText(idGroup, presence.idMessage(), text);
        } else if (refused != null) {
            keepRefused(idGroup, text, refused);
        } else if (!TextUtils.isEmpty(text)) {
            sendText(idGroup, presence.idMessage(), text);
        }
    }

    /** A text the group forbids stays in the field and in the draft, and the banner says why. */
    private void keepRefused(@NonNull String idGroup, @NonNull String text, @NonNull enumGroupContent refused) {
        ChatState.drafts().keep(draftKey(idGroup), text, System.currentTimeMillis());
        if (input.getText().length() == 0) setSilently(text);
        final Context ctx = context;
        if (ctx == null) return;
        com.project_t48.t8.fonction.fonctionSnackBarService.make(ctx, ctx.getString(GroupContentRules.refusal(refused)),
                com.google.android.material.snackbar.Snackbar.LENGTH_LONG).show();
    }

    private void sendText(@NonNull String idGroup, @NonNull String idMessage, @NonNull String text) {
        // without the group's key (not received yet, group left), nothing is sent: the message was recorded on the
        // server then the application crashed on the missing key. The text stays in the input, ready to be sent
        // again.
        final ChatServer here = server.get();
        final modelKeyGroupUser key = here.groupKey(idGroup);
        if (key == null) {
            ChatState.drafts().keep(draftKey(idGroup), text, System.currentTimeMillis());
            // emptied by the sending of the attachments, the field takes back the text that could not be sent
            if (input.getText().length() == 0) setSilently(text);
            final Context ctx = context;
            if (ctx != null) {
                com.project_t48.t8.fonction.fonctionSnackBarService.make(ctx,
                        ctx.getString(R.string.error_text_insert_message),
                        com.google.android.material.snackbar.Snackbar.LENGTH_SHORT).show();
            }
            return;
        }
        final String idUser = here.idUser();
        if (idUser == null) return;
        // a text card (HiF FORMATS.md): 280 characters at most, refused here before anything leaves
        final com.projectt48.T6.model.format.modelMessageFormat format = formats == null ? null : formats.forText(text);
        if (format != null && text.length() > com.projectt48.T6.model.format.modelTextCard.MAX_TEXT) {
            ChatState.drafts().keep(draftKey(idGroup), text, System.currentTimeMillis());
            if (input.getText().length() == 0) setSilently(text);
            final Context ctx = context;
            if (ctx != null) {
                com.project_t48.t8.fonction.fonctionSnackBarService.make(ctx, ctx.getString(R.string.format_card_too_long),
                        com.google.android.material.snackbar.Snackbar.LENGTH_LONG).show();
            }
            return;
        }
        if (formats != null) formats.setCard(false);
        final long date = System.currentTimeMillis();
        // its echo from HiF must not clear what is typed here next (D15): only a message of another device does
        ChatState.drafts().sentHere(idMessage);
        clearInput();
        // Relayed now to the members connected, unless an older text of the group still waits: then it is relayed
        // after that one, once recorded, and the members see the texts in the order they were written.
        final modelMessageGroup live = AppOutbox.message(idGroup, idUser, idMessage, text, date,
                key.getMessageKey() == null ? "" : key.getMessageKey());
        live.setFormat(format);
        final boolean relayed = outbox.pending(idGroup) == 0 && key.getMessageKey() != null && here.relay(live);
        // the offline send queue records it, now or as soon as HiF can (T8 beta55): a cut no longer loses it
        outbox.send(new LimboText(idGroup, idUser, idMessage, text, date, relayed, format));
        forgetTyping();
    }

    private void sendAttachments(@NonNull String idMessage) {
        input.setEnabled(false); // block the controls
        sendButton.setEnabled(false);
        ChatState.drafts().sentHere(idMessage);
        listener.sendAttachments(idMessage);
        forgetTyping();

        input.setEnabled(!textForbidden); // unblock the controls, except a field the group closes
        sendButton.setEnabled(true);
        clearInput();
    }

    /**
     * Clears the field, takes the focus away from it and hides the keyboard.
     *
     * <p>Without a typing announcement: the emptied field announced the end of the typing just before the message,
     * and on the other members' side this announcement removed the row the message was to replace — for attachments,
     * the row of their announcement, which disappeared until the end of the upload.
     */
    private void clearInput() {
        setSilently(null);
        input.clearFocus();
        final Context ctx = context;
        if (ctx == null) return;
        final InputMethodManager imm = (InputMethodManager) ctx.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(input.getWindowToken(), 0);
    }
}
