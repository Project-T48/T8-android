package com.project_t48.t8.chat;

import android.content.Context;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageButton;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.adapter.MessageListAdapter;
import com.project_t48.t8.fonction.fonctionIdUtil;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.webSocket.webSocketHiF;
import com.projectt48.T6.enums.enumGroupContent;
import com.projectt48.T6.enums.enumLength;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelKeyGroupUser;
import com.projectt48.T6.model.modelMessageGroup;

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

        /**
         * Enregistre sur le serveur le texte qui vient d'être envoyé.
         */
        void recordText(@NonNull String idGroup, @NonNull String idUser, @NonNull String idMessage, @NonNull String text);
    }

    private final EditText input;
    private final ImageButton sendButton;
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
                        @NonNull Supplier<MessageListAdapter> adapter, @NonNull Listener listener) {
        this.context = context;
        this.currentGroup = currentGroup;
        this.adapterSource = adapter;
        this.listener = listener;
        final View rootInclude = chatPanel.findViewById(R.id.include);
        this.sendButton = rootInclude.findViewById(R.id.send_message);
        this.input = rootInclude.findViewById(R.id.message_user);
        this.defaultHint = input.getHint();
        input.addTextChangedListener(textWatcher);
        sendButton.setOnClickListener(v -> onSend());
    }

    /**
     * Un groupe s'ouvre : son brouillon revient dans le champ, sans annonce de frappe. La saisie d'un
     * autre groupe ne reste pas.
     */
    public void onGroupOpened() {
        final modelGroup group = currentGroup.get();
        setSilently(drafts.draftOf(group != null ? group.getIdGroup() : null));
        applyRestriction(group);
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
        if (!wasShown) return;
        setSilently("");
    }

    /**
     * Détache le champ et le bouton et rend le contexte : plus rien ne s'annonce ni ne s'envoie.
     */
    public void release() {
        input.removeTextChangedListener(textWatcher);
        sendButton.setOnClickListener(null);
        context = null;
    }

    private void onTextEdited(@NonNull CharSequence text) {
        if (restoringDraft) return;
        final modelGroup group = currentGroup.get();
        final MessageListAdapter messages = adapterSource.get();
        if (group == null || messages == null) return;

        // le brouillon est le texte entier de la saisie : y ajouter la saisie répétait le texte à chaque frappe
        final String idGroup = group.getIdGroup();
        drafts.keep(idGroup, text);

        final modelKeyGroupUser key = fonctionUserPreferences.getCommonKey(idGroup);
        if (key == null) return;
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        switch (TypingPresence.signalFor(text.length(), messages.getTagFutureMessage(idUser))) {
            case TYPING -> announce(idGroup, idUser, key.getPresCall());
            case STOPPED -> {
                // le texte est vide : l'indicateur de saisie se retire. Effacer un caractère d'un texte
                // qui en garde d'autres ne le retire pas.
                announce(idGroup, idUser, key.getDeletePresCall());
                presence.reset();
            }
            case NONE -> {
            }
        }
    }

    private void announce(@NonNull String idGroup, @NonNull String idUser, @NonNull String key) {
        webSocketHiF.sendMsgMessage(TypingPresence.announcement(
                idGroup, presence.idMessage(), idUser, System.currentTimeMillis(), key));
    }

    private void onSend() {
        final modelGroup group = currentGroup.get();
        if (group == null) return;

        final String idGroup = group.getIdGroup();
        drafts.discard(idGroup);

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
        drafts.keep(idGroup, text);
        if (input.getText().length() == 0) setSilently(text);
        final Context ctx = context;
        if (ctx == null) return;
        com.project_t48.t8.fonction.fonctionSnackBarService.make(ctx, ctx.getString(GroupContentRules.refusal(refused)),
                com.google.android.material.snackbar.Snackbar.LENGTH_LONG).show();
    }

    private void sendText(@NonNull String idGroup, @NonNull String idMessage, @NonNull String text) {
        // sans la clé du groupe (pas encore reçue, groupe quitté), rien ne part : le message était enregistré sur le
        // serveur puis l'application tombait sur la clé absente. Le texte reste dans la saisie, prêt à repartir.
        final modelKeyGroupUser key = fonctionUserPreferences.getCommonKey(idGroup);
        if (key == null) {
            drafts.keep(idGroup, text);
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
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        listener.recordText(idGroup, idUser, idMessage, text);

        final modelMessageGroup message = new modelMessageGroup();
        message.setIdGroup(idGroup);
        message.setIdMessage(idMessage);
        message.setIdUser(idUser);
        message.setDate(System.currentTimeMillis());
        message.setMessage(text);
        message.setKeyMessage(key.getMessageKey());
        clearInput();
        webSocketHiF.sendMsgMessage(message);
        presence.reset();
    }

    private void sendAttachments(@NonNull String idMessage) {
        input.setEnabled(false); // on bloque les control
        sendButton.setEnabled(false);
        listener.sendAttachments(idMessage);
        presence.reset();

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
