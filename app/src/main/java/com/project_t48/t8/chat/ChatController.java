package com.project_t48.t8.chat;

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
 * Le chat d'un panneau : la liste des messages du groupe affiché, la saisie, les pièces jointes et
 * l'historique. C'est la façade que le service du chat (et la bulle) utilise ; chaque rôle est tenu par un
 * composant à part, que le contrôleur crée, relie et ferme :
 *
 * <ul>
 *   <li>{@link ChatComposer} — le champ, le bouton d'envoi, les brouillons, l'annonce de saisie ;</li>
 *   <li>{@link AttachmentComposer} — les pièces jointes, du sélecteur et de la caméra ;</li>
 *   <li>{@link ChatHistoryLoader} — les anciens messages, en haut de la liste ;</li>
 *   <li>{@link MessageActions} — voter, modifier, enregistrer un message ;</li>
 *   <li>{@link MediaPreviewPopup} — l'aperçu d'une image ;</li>
 *   <li>{@link MessageExpiry} — la durée d'affichage des messages.</li>
 * </ul>
 *
 * <p>Il ne se construit que par {@link #create} et se ferme par {@link #release()} : la bulle qui le porte
 * le fait en se retirant.
 */
public class ChatController {

    /**
     * La durée d'affichage d'un message, par auteur : celle de son cercle. Lue par les fils du flux comme
     * par l'affichage ; l'adaptateur et le minuteur des lignes la partagent.
     */
    private final MessageExpiry expiry;

    /**
     * Le contexte de la vue, rendu par {@link #release()}.
     *
     * <p>Il était statique et réassigné par chaque constructeur : deux conversations ouvertes se
     * partageaient donc le contexte de la dernière, et le contexte survivait à la vue. Il est annoncé
     * « nullable » parce qu'il l'est : après la fermeture de la bulle, plus rien ne l'utilise.
     */
    @Nullable
    private volatile Context context;
    /**
     * Vrai après {@link #release()} : le contrôleur ne répond plus à rien. Lu par les fils du flux comme par
     * l'affichage.
     */
    private volatile boolean released = false;
    /**
     * The Parent.
     */
    @NonNull
    private final View parent;
    /**
     * La session de chat : les groupes connectés et leurs messages, les profils des auteurs.
     */
    @NonNull
    private final ChatSession session;
    /**
     * Le chargement des anciens messages, quand la liste remonte jusqu'en haut.
     */
    private final ChatHistoryLoader history;
    /**
     * Voter, modifier et enregistrer un message.
     */
    private final MessageActions actions;
    /**
     * L'aperçu d'une image d'un message.
     */
    private final MediaPreviewPopup preview;
    /**
     * Les pièces jointes du message en cours de rédaction : le sélecteur, la caméra, la bande de vignettes.
     */
    private final AttachmentComposer attachments;
    /**
     * La zone de saisie : le champ, le bouton d'envoi, le brouillon de chaque groupe, l'annonce de saisie.
     */
    private final ChatComposer composer;
    /** The form chosen for the next message (HiF FORMATS.md). */
    private final FormatDraft formats = new FormatDraft();
    /**
     * La liste des messages. Elle était publique et modifiable de partout ; personne ne la lisait de
     * l'extérieur, et l'état du chat ne se change que par les méthodes de cette classe.
     */
    private final RecyclerView messagesContainer;
    /**
     * The Adapter.
     */
    private volatile MessageListAdapter adapter;
    /**
     * Le groupe affiché : écrit sur le fil d'affichage, lu par les fils du flux.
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
     * Crée le contrôleur d'un panneau de chat. Il vit jusqu'à {@link #release()}, que l'appelant doit
     * faire quand le panneau disparaît (la bulle le fait en se retirant).
     *
     * @param context le contexte de la bulle
     * @param parent  le panneau du chat (la liste des messages, la saisie, les pièces jointes)
     * @param session la session de chat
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
            // durée calculée par HiF ; tant qu'il ne l'a pas dite, rien n'est caché
            final long display = fonctionCompilCircleRule.timeDisplayOf(session, idUser);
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
    }

    /**
     * Ferme le contrôleur : la bulle qui le portait n'existe plus. Les composants rendent leurs vues et
     * leur contexte, la liste lâche son adaptateur, et les appels et rappels qui arrivent après ne font
     * plus rien. Sans effet la seconde fois.
     *
     * <p>Le contrôleur retenait le contexte et les écouteurs de ses vues aussi longtemps que la bulle ;
     * c'est maintenant à elle de le fermer en se retirant.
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
     * Les lignes affichées se lient de nouveau, en place. Cet appel s'appelait {@code removeAllMessage} et ne
     * retirait rien : la liste du groupe reste telle quelle (la coupure du flux n'y touche pas, et l'ouverture
     * d'un autre groupe repose l'adaptateur), seul l'affichage est rafraîchi.
     */
    public void refreshMessages() {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            final MessageListAdapter messages = adapter;
            if (messages != null) messages.refreshRows();
        });
    }

    /**
     * Un message a été supprimé par son auteur : sa ligne disparaît de la liste du groupe, sans rien à sa
     * place. La liste et l'annonce à RecyclerView changent d'un seul tenant, sur le fil d'affichage.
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
            // aucun groupe n'a encore été affiché : la liste conservée est seule à retirer le message
            final ArrayList<modelMessageGroup> list = session.groups().messages(idGroup);
            if (list != null) MessageList.removeMessage(list, idMessage);
        });
    }

    /**
     * Un groupe a été supprimé par son créateur : son brouillon est oublié et, s'il était affiché, le
     * panneau n'en montre plus aucun (le service ouvre un autre groupe s'il en reste). Le groupe n'est plus
     * dans la session au moment où ceci s'exécute : la liste affichée se lit vide.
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

            // la liste du groupe affiché se lit vide : tout ce que RecyclerView montrait est à redessiner, et
            // le nombre de lignes d'avant n'est plus connu (la session a déjà retiré le groupe)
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
        // idExtra désigne le message signalé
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

            // c'était l'identifiant du message que l'on comparait à celui du groupe affiché ; c'est le
            // groupe où le message a été trouvé qui doit être celui de l'écran
            final String idGroupOfMessage = entry.getKey();
            fonctionCallHandlerSecure.runOnUiThread(() -> {
                final modelGroup shown = getCurrentGroup();
                final MessageListAdapter messages = adapter;
                if (messages != null && shown != null && idGroupOfMessage != null
                        && idGroupOfMessage.equals(shown.getIdGroup())) {
                    // la position se relit ici : la liste a pu bouger depuis la recherche (message arrivé,
                    // ligne d'attente d'un rechargement), et l'index trouvé désignait alors une autre ligne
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
            // fermé entre l'appel et l'exécution : rien à afficher
            final Context ctx = context;
            if (released || ctx == null) return;

            // a short transition instead of the circle drawn at each group opened (BULLE-V2 C6): the messages of the
            // group fade in; an animator, cut with the animations of the device
            parent.setVisibility(View.VISIBLE);
            messagesContainer.animate().cancel();
            messagesContainer.setAlpha(0f);
            messagesContainer.animate().alpha(1f)
                    .setDuration(ctx.getResources().getInteger(R.integer.motion_short)).start();
            currentModelGroup = group;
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
            // the typists of the group, heard while it was not shown (D15)
            renderTyping();
        });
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
     * Ajoute à la liste un message arrivé du flux, en bas. La ligne d'attente d'un rechargement est retirée
     * par l'adaptateur quand ce qu'elle attend arrive : en annoncer le retrait ici, sans la retirer de la
     * liste, désaccordait RecyclerView.
     */
    private void displayMessage(@NonNull MessageListAdapter messages, @NonNull modelMessageGroup message) {
        messages.add(messagesContainer, message, false);
    }

    /**
     * Règle la liste des messages, une seule fois : ses réglages ne dépendent pas du groupe affiché. Les
     * refaire à chaque groupe ouvert recréait son gestionnaire.
     */
    private void setUpList() {
        // dix lignes détachées gardées pour un aller-retour de défilement : quarante-cinq, avec deux écrans
        // de mise en page d'avance, retenaient pour une conversation de quoi remplir plusieurs écrans
        messagesContainer.setItemViewCacheSize(10);
        messagesContainer.setNestedScrollingEnabled(false);
        // le dernier message est en bas. Le gestionnaire garde ses animations prédictives coupées : la
        // liste est modifiée par le flux, et une insertion annoncée pendant une animation désaccorde
        // RecyclerView. Son espace de mise en page d'avance est celui par défaut (600 px).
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
        // un auteur encore inconnu est demandé au passage, sans attendre sur ce fil : le message
        // s'affiche quand même, la ligne montrera un auteur provisoire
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
