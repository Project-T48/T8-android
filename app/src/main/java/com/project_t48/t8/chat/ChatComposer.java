package com.project_t48.t8.chat;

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
import com.project_t48.t8.adapter.MessageListAdapter;
import com.project_t48.t8.fonction.fonctionIdUtil;
import com.project_t48.t8.outbox.AppOutbox;
import com.project_t48.t8.outbox.Outbox;
import com.project_t48.t8.outbox.PendingText;
import com.projectt48.T6.enums.enumGroupContent;
import com.projectt48.T6.enums.enumLength;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelKeyGroupUser;

import java.util.function.Supplier;

/**
 * La zone de saisie du chat : le champ de texte, le bouton d'envoi, le brouillon de chaque groupe et
 * l'annonce « il écrit » faite aux autres membres.
 *
 * <p>L'écouteur du champ est posé une fois, à la construction. Ce qui dépend du groupe affiché se lit au
 * moment du geste. L'envoi d'un texte est fait ici ; celui des pièces jointes est demandé à
 * {@link Listener}, qui sait où elles sont.
 */
public final class ChatComposer {

    /**
     * Ce que la saisie demande à ses voisins.
     */
    public interface Listener {
        /**
         * Vrai quand des pièces jointes attendent : l'envoi les emporte, et le texte est ignoré.
         */
        boolean hasAttachments();

        /**
         * Envoie les pièces jointes dans le message {@code idMessage}.
         */
        void sendAttachments(@NonNull String idMessage);
    }

    private final EditText input;
    private final ImageButton sendButton;
    /** « N messages en attente d'envoi » above the field: the texts the offline send queue still holds. */
    private final TextView pendingStrip;
    /** The server of the group shown (HiF DISCUSSION.md): its account, its keys, its stream, its send queue. */
    private final Supplier<ChatServer> server;
    /** The send queue of that server, followed while it is the one shown. */
    private Outbox outbox;
    private final Outbox.Listener outboxListener = new Outbox.Listener() {
        @Override
        public void onOutboxChanged() {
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
    private final DraftStore drafts = new DraftStore();
    private final TypingPresence presence = new TypingPresence(() -> fonctionIdUtil.generate(enumLength.idMedium));
    @Nullable
    private Context context;
    /**
     * Vrai le temps que l'application écrive elle-même dans le champ (brouillon remis, champ vidé après un
     * envoi) : l'écouteur n'annonce alors rien et ne touche pas au brouillon.
     */
    private boolean restoringDraft = false;

    /** The hint of the field as the layout gives it, put back when a group allows text again. */
    @Nullable
    private final CharSequence defaultHint;

    /** The group shown forbids text (HiF APRES-TESTS.md §3): the field stays closed, only media can be sent. */
    private boolean textForbidden = false;

    /**
     * L'écouteur du champ : un seul pour toute la vie de la zone de saisie. Recréé à chaque groupe ouvert,
     * il en laissait deux actifs, donc deux annonces de saisie par frappe.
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
     * @param chatPanel    le panneau du chat, où se trouvent le champ et le bouton
     * @param currentGroup le groupe affiché, ou {@code null}
     * @param adapter      l'adaptateur de la liste des messages, ou {@code null} tant qu'il n'existe pas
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
        this.sendButton = rootInclude.findViewById(R.id.send_message);
        this.input = rootInclude.findViewById(R.id.message_user);
        this.pendingStrip = rootInclude.findViewById(R.id.pending_messages);
        this.defaultHint = input.getHint();
        input.addTextChangedListener(textWatcher);
        sendButton.setOnClickListener(v -> onSend());
        pendingStrip.setOnClickListener(v -> askAboutPending());
        outbox.addListener(outboxListener);
        outbox.refresh();
    }

    /**
     * Un groupe s'ouvre : son brouillon revient dans le champ, sans annonce de frappe. La saisie d'un
     * autre groupe ne reste pas.
     */
    public void onGroupOpened() {
        final modelGroup group = currentGroup.get();
        // the typing announced in the group left ends there (D8)
        if (group == null || !java.util.Objects.equals(group.getIdGroup(), typingIdGroup)
                || typingServer != server.get()) {
            endTyping();
        }
        followOutbox();
        setSilently(drafts.draftOf(group != null ? draftKey(group.getIdGroup()) : null));
        applyRestriction(group);
        showPending();
    }

    /** The send queue followed is the one of the server of the group shown. */
    private void followOutbox() {
        final Outbox wanted = server.get().outbox();
        if (wanted == outbox) return;
        outbox.removeListener(outboxListener);
        outbox = wanted;
        outbox.addListener(outboxListener);
        outbox.refresh();
    }

    /** The draft of a group is kept under its server's address: two servers may give the same id to two groups. */
    @Nullable
    private String draftKey(@Nullable String idGroup) {
        return idGroup == null ? null : com.project_t48.t8.instances.InstanceKey.of(server.get().address(), idGroup);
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
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(ctx)
                .setTitle(ctx.getResources().getQuantityString(R.plurals.outbox_pending, words.size(), words.size()))
                .setMessage(ctx.getString(R.string.outbox_dialog_help) + "\n\n" + list)
                .setPositiveButton(R.string.outbox_retry, (dialog, which) -> outbox.retry(idGroup))
                .setNegativeButton(R.string.outbox_discard, (dialog, which) -> outbox.discard(idGroup))
                .setNeutralButton(R.string.outbox_close, null)
                .show();
    }

    /**
     * The content restriction of the group opened (HiF APRES-TESTS.md §3): where its creator forbade text, the field
     * is closed and says so; media can still be sent.
     */
    private void applyRestriction(@Nullable modelGroup group) {
        textForbidden = !GroupContentRules.allows(group, enumGroupContent.text);
        input.setEnabled(!textForbidden);
        final Context ctx = context;
        input.setHint(textForbidden && ctx != null ? ctx.getString(R.string.group_content_text_hint) : defaultHint);
    }

    /**
     * Écrit dans le champ sans que l'écouteur y voie une frappe de l'utilisateur.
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
     * Le groupe a été supprimé : son brouillon est oublié, et si le champ le montrait ({@code wasShown}),
     * il se vide sans annonce de frappe.
     */
    public void onGroupDeleted(@NonNull String idGroup, boolean wasShown) {
        drafts.forget(idGroup);
        // nobody is left there to tell the end of typing to
        if (idGroup.equals(typingIdGroup)) forgetTyping();
        if (!wasShown) return;
        setSilently("");
    }

    /**
     * Détache le champ et le bouton et rend le contexte : plus rien ne s'annonce ni ne s'envoie. An announced typing
     * ends first (D8).
     */
    public void release() {
        endTyping();
        input.removeTextChangedListener(textWatcher);
        sendButton.setOnClickListener(null);
        pendingStrip.setOnClickListener(null);
        outbox.removeListener(outboxListener);
        context = null;
    }

    private void onTextEdited(@NonNull CharSequence text) {
        if (restoringDraft) return;
        final modelGroup group = currentGroup.get();
        final MessageListAdapter messages = adapterSource.get();
        if (group == null || messages == null) return;

        // le brouillon est le texte entier de la saisie : y ajouter la saisie répétait le texte à chaque frappe
        final String idGroup = group.getIdGroup();
        drafts.keep(draftKey(idGroup), text);

        final ChatServer here = server.get();
        final modelKeyGroupUser key = here.groupKey(idGroup);
        if (key == null) return;
        final String idUser = here.idUser();
        switch (presence.next(text.length(), System.currentTimeMillis())) {
            case TYPING -> {
                announce(here, idGroup, idUser, key.getPresCall(), "il écrit");
                typingServer = here;
                typingIdGroup = idGroup;
            }
            case STOPPED -> {
                // le texte est vide : l'indicateur de saisie se retire. Effacer un caractère d'un texte
                // qui en garde d'autres ne le retire pas.
                announce(here, idGroup, idUser, key.getDeletePresCall(), "fin de saisie (texte effacé)");
                forgetTyping();
            }
            case NONE -> {
            }
        }
    }

    /** The tag of the "is typing" trace in Logcat (defect D15 of the tests of 2026-11-25), sender and receiver. */
    public static final String TYPING_TAG = "T8Typing";

    private void announce(@NonNull ChatServer here, @NonNull String idGroup, @Nullable String idUser,
                          @NonNull String key, @NonNull String what) {
        if (idUser == null) return;
        final boolean relayed = here.relay(
                TypingPresence.announcement(idGroup, presence.idMessage(), idUser, System.currentTimeMillis(), key));
        Log.i(TYPING_TAG, "envoi : " + what + ", groupe " + idGroup + ", message " + presence.idMessage()
                + (relayed ? "" : " (non parti : flux fermé)"));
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
        if (presence.announced() && where != null && idGroup != null) {
            final modelKeyGroupUser key = where.groupKey(idGroup);
            if (key != null && key.getDeletePresCall() != null) {
                announce(where, idGroup, where.idUser(), key.getDeletePresCall(),
                        "fin de saisie (groupe quitté ou bulle fermée)");
            }
        }
        forgetTyping();
    }

    private void forgetTyping() {
        presence.reset();
        typingServer = null;
        typingIdGroup = null;
    }

    private void onSend() {
        final modelGroup group = currentGroup.get();
        if (group == null) return;

        final String idGroup = group.getIdGroup();
        drafts.discard(draftKey(idGroup));

        final String text = input.getText().toString();
        // the content restriction of the group (HiF APRES-TESTS.md §3): a text it forbids does not leave
        final enumGroupContent refused = GroupContentRules.refusedText(group, text);
        if (listener.hasAttachments()) {
            sendAttachments(presence.idMessage());
            // le texte tapé avec des pièces jointes était effacé sans partir : il suit maintenant les pièces
            // jointes, dans un message à lui (sendAttachments a déjà changé d'identifiant)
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
        drafts.keep(draftKey(idGroup), text);
        if (input.getText().length() == 0) setSilently(text);
        final Context ctx = context;
        if (ctx == null) return;
        com.project_t48.t8.fonction.fonctionSnackBarService.make(ctx, ctx.getString(GroupContentRules.refusal(refused)),
                com.google.android.material.snackbar.Snackbar.LENGTH_LONG).show();
    }

    private void sendText(@NonNull String idGroup, @NonNull String idMessage, @NonNull String text) {
        // sans la clé du groupe (pas encore reçue, groupe quitté), rien ne part : le message était enregistré sur le
        // serveur puis l'application tombait sur la clé absente. Le texte reste dans la saisie, prêt à repartir.
        final ChatServer here = server.get();
        final modelKeyGroupUser key = here.groupKey(idGroup);
        if (key == null) {
            drafts.keep(draftKey(idGroup), text);
            // vidé par l'envoi des pièces jointes, le champ reprend le texte qui n'a pas pu partir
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
        final long date = System.currentTimeMillis();
        clearInput();
        // Relayed now to the members connected, unless an older text of the group still waits: then it is relayed
        // after that one, once recorded, and the members see the texts in the order they were written.
        final boolean relayed = outbox.pending(idGroup) == 0 && key.getMessageKey() != null
                && here.relay(AppOutbox.message(idGroup, idUser, idMessage, text, date, key.getMessageKey()));
        // the offline send queue records it, now or as soon as HiF can (T8 beta55): a cut no longer loses it
        outbox.send(new PendingText(idGroup, idUser, idMessage, text, date, relayed));
        forgetTyping();
    }

    private void sendAttachments(@NonNull String idMessage) {
        input.setEnabled(false); // on bloque les control
        sendButton.setEnabled(false);
        listener.sendAttachments(idMessage);
        forgetTyping();

        input.setEnabled(!textForbidden); // on debloque les control, sauf un champ que le groupe ferme
        sendButton.setEnabled(true);
        clearInput();
    }

    /**
     * Efface le champ, lui retire le focus et cache le clavier.
     *
     * <p>Sans annonce de frappe : le champ vidé annonçait la fin de la saisie juste avant le message, et chez les
     * autres membres cette annonce retirait la ligne que le message devait remplacer — pour des pièces jointes,
     * la ligne de leur annonce, qui disparaissait jusqu'à la fin du dépôt.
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
