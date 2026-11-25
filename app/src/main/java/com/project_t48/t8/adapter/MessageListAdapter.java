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
import com.project_t48.t8.adapterFragment.TypingRowHolder;
import com.project_t48.t8.chat.MessageExpiry;
import com.project_t48.t8.chat.LoadMoreScrollListener;
import com.project_t48.t8.chat.MessageListModel;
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

/**
 * La liste des messages du groupe affiché.
 *
 * <p>Les règles de la liste — ce qui entre, ce qui remplace quoi, la présence d'appel — sont dans
 * {@link MessageListModel}, qui travaille sur la liste du groupe et dit ce qui a changé. L'adaptateur
 * fait ce qui est d'Android : les types de ligne, les lignes, l'annonce des changements à RecyclerView, le
 * défilement jusqu'au dernier message, et le chargement des anciens messages quand la liste est remontée
 * jusqu'en haut.
 *
 * <p>La liste est celle du groupe, que le flux et le service modifient aussi : toute modification et son
 * annonce se font d'un bloc sur le fil d'affichage, de sorte que RecyclerView ne lit jamais une liste en
 * cours de changement.
 */
public class MessageListAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    /**
     * Les types de ligne : l'attente d'un rechargement, un message de texte (à droite s'il est de
     * l'utilisateur courant, à gauche sinon), un message avec média (de même), un auteur qui écrit (du
     * même côté que ses messages). Le type d'une ligne est son rang dans cette énumération.
     */
    private enum RowType {
        RELOAD, TEXT_OUT, TEXT_IN, MEDIA_OUT, MEDIA_IN, TYPING_OUT, TYPING_IN
    }

    /**
     * La charge utile d'un {@link #refreshRows()} : sa seule présence dit à RecyclerView de garder la ligne et de
     * la lier de nouveau.
     */
    private static final Object ROWS_REFRESHED = Boolean.TRUE;

    /**
     * La charge utile de {@link #pointsChanged} : seul le compteur de points de la ligne est réécrit.
     */
    private static final Object POINTS_CHANGED = new Object();

    /**
     * La charge utile de {@link #textChanged} : seul le texte de la ligne est réécrit.
     */
    private static final Object TEXT_CHANGED = new Object();

    private final Context context;
    /**
     * La session de chat : les messages du groupe, les profils des auteurs et leurs avatars.
     */
    private final ChatSession session;
    /**
     * Le groupe affiché, ou {@code null} : l'adaptateur lit ses messages dans la table du flux.
     */
    private final Supplier<modelGroup> currentGroup;
    private final MessageExpiry expiry;
    private final adapterInternalItemMessage.inflaterContentMedia inflaterContentMedia;
    private final fonctionT8Dialog.ListenerActionButtonChat listenerActionButtonChat;
    /**
     * Demande les anciens messages quand la liste est remontée en haut, et sait si un chargement est en
     * cours.
     */
    private final LoadMoreScrollListener loadMore = new LoadMoreScrollListener(this::getItemCount);

    /**
     * Instantiates a new Adapter message group.
     *
     * @param context                  the context
     * @param session                  la session de chat
     * @param currentGroup             le groupe affiché, ou {@code null}
     * @param expiry                   la durée d'affichage des messages, partagée avec le minuteur des lignes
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
     * Vrai tant qu'un chargement d'anciens messages est en cours.
     */
    public boolean isReloading() {
        return loadMore.isLoading();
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
     * Lève l'indicateur de chargement : les messages sont arrivés, ou la liste a changé d'une autre façon.
     */
    private void endReload() {
        loadMore.setLoading(false);
    }

    /**
     * Les messages du groupe affiché, ou {@code null} quand aucun groupe ne l'est.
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
        return list != null ? MessageListModel.itemAt(list, position) : null;
    }

    /**
     * La position du message, ou -1 quand la liste affichée ne le contient pas.
     *
     * @return the item position
     */
    public int getItemIdPosition(String id) {
        final List<modelMessageGroup> list = messages();
        return list != null ? MessageListModel.indexOf(list, id) : -1;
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
        if (message.getMediaSends() != null && !message.getMediaSends().isEmpty()) return (isMine(message) ? RowType.MEDIA_OUT : RowType.MEDIA_IN).ordinal();
        // on verifie si le message n'est pas contenue dans presCall
        if (message.getTagMessage() != null && message.getTagMessage().equals(presCallMessageWs)) {
            return (isMine(message) ? RowType.TYPING_OUT : RowType.TYPING_IN).ordinal();
        }
        return (isMine(message) ? RowType.TEXT_OUT : RowType.TEXT_IN).ordinal();
    }

    /**
     * The account on the server of this chat (HiF DISCUSSION.md phase 3): the main server's, or the account's id on a
     * favourite instance.
     */
    @NonNull
    private final Supplier<String> currentUser;

    /**
     * Vrai quand le message est de l'utilisateur courant : sa ligne est à droite.
     */
    private boolean isMine(@NonNull modelMessageGroup message) {
        // pendant une déconnexion le compte courant est déjà effacé alors que des lignes se lient encore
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
            case MEDIA_OUT, MEDIA_IN -> {
                final View view = inflater.inflate(R.layout.item_message_group_media_content, parent, false);
                return new MediaMessageHolder(view, context, session, type == RowType.MEDIA_OUT, listenerActionButtonChat,
                        inflaterContentMedia, currentGroup);
            }
            case TYPING_OUT, TYPING_IN -> {
                final boolean mine = type == RowType.TYPING_OUT;
                return new TypingRowHolder(inflateSide(inflater, parent, mine), context, session, mine);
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
     * Le layout de la ligne, du côté de l'utilisateur courant ou de celui des autres membres.
     */
    @NonNull
    private static View inflateSide(@NonNull LayoutInflater inflater, @NonNull ViewGroup parent, boolean mine) {
        return inflater.inflate(mine ? R.layout.item_message_out : R.layout.item_message_in, parent, false);
    }

    /**
     * Une ligne dont seuls les points ont changé ne réécrit que son compteur. Liée en entier, une ligne à média
     * refaisait sa liste de médias : la vidéo qu'on regardait s'arrêtait au premier vote d'un autre membre.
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
     * Le texte d'un message a changé (une modification reçue) : sa ligne réécrit son texte, rien d'autre — une
     * vidéo du message continue de jouer. À appeler sur le fil d'affichage.
     */
    public void textChanged(@Nullable String idMessage) {
        if (idMessage == null) return;
        final int position = getItemIdPosition(idMessage);
        if (position >= 0) notifyItemChanged(position, TEXT_CHANGED);
    }

    /**
     * Les points d'un message ont changé (un vote) : son compteur se réécrit, rien d'autre de la ligne. À appeler
     * sur le fil d'affichage.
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
                // rien à lier : la barre tourne d'elle-même
            }
            case TYPING_OUT, TYPING_IN ->
                    ((TypingRowHolder) holder).bind(item, getItemNormal(position - 1));
            case MEDIA_OUT, MEDIA_IN -> {
                // la liste a pu raccourcir depuis l'annonce : une ligne sans message ne se lie pas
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
     * Annonce à RecyclerView ce que la liste dit avoir changé, une fois la liste à jour. À appeler sur le
     * fil d'affichage.
     *
     * <p>Un retrait redessine les lignes qui le suivent : leur avatar dépend du message précédent. Le
     * second argument de {@code notifyItemRangeChanged} est un nombre d'éléments, pas une position de
     * fin : les appels passaient {@code getItemCount()} en partant d'une position quelconque, ce qui
     * déclarait des changements au-delà de la liste.
     */
    private void announce(@NonNull List<MessageListModel.Change> changes) {
        for (MessageListModel.Change change : changes) {
            switch (change.kind) {
                case INSERTED -> notifyItemRangeInserted(change.position, change.count);
                case WAIT_ROW_REMOVED -> notifyItemRemoved(change.position);
                case REMOVED -> {
                    notifyItemRemoved(change.position);
                    if (change.position < getItemCount()) {
                        notifyItemRangeChanged(change.position, getItemCount() - change.position);
                    }
                }
                case CHANGED -> notifyItemChanged(change.position);
                case REFRESHED -> {
                    // les points et le texte seulement : une vidéo du message continue de jouer
                    notifyItemChanged(change.position, POINTS_CHANGED);
                    notifyItemChanged(change.position, TEXT_CHANGED);
                }
            }
        }
    }

    /**
     * Toutes les lignes affichées se lient de nouveau, en place : ce que dit la liste n'a pas changé de rang ni
     * de nombre, mais la façon de la montrer oui (une préférence du lecteur, par exemple). À appeler sur le fil
     * d'affichage.
     *
     * <p>Le nombre annoncé est celui que l'adaptateur rend lui-même, comme dans {@link #announce}. Avec une
     * charge utile, RecyclerView garde chaque ligne : sans elle, l'animation de changement créait une seconde
     * ligne par ligne visible — pour une ligne à média, un second lecteur — le temps du fondu.
     */
    public void refreshRows() {
        final int count = getItemCount();
        if (count > 0) notifyItemRangeChanged(0, count, ROWS_REFRESHED);
    }

    /**
     * La liste du groupe affiché a disparu de la session sans que l'adaptateur sache combien de lignes elle
     * comptait : il n'y a pas de nombre exact à annoncer, donc tout est à redessiner. C'est le seul endroit où
     * {@code notifyDataSetChanged} reste juste ; annoncer un retrait de {@code getItemCount()} lignes, ici nul,
     * laisserait RecyclerView compter les lignes d'avant. À appeler sur le fil d'affichage.
     */
    public void listGone() {
        notifyDataSetChanged();
    }

    /**
     * Add all.
     *
     * @param messageGroups the message groups
     * @param reverseOrder  the reverse order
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

        // la liste et ses annonces changent d'un seul tenant, sur le fil d'affichage : annoncer
        // depuis un autre fil laissait RecyclerView compter autre chose que l'adaptateur
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            final ArrayList<modelMessageGroup> list = session.groups().messages(idGroup);
            if (list != null) {
                final List<MessageListModel.Change> changes = MessageListModel.addAll(list, toAdd, reverseOrder);
                // la liste affichée est celle du groupe courant : si l'écran en montre déjà un autre,
                // il n'y a rien à annoncer
                if (idGroup.equals(currentIdGroup())) announce(changes);
            }
            endReload();
        });
    }

    /**
     * Fusionne dans la liste affichée ce que le serveur dit du groupe après une reprise du flux : les
     * messages arrivés pendant la coupure, et les points ou modifications des messages déjà là. Voir
     * {@link MessageListModel#resume}.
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

        // comme addAll : la liste et ses annonces changent d'un seul tenant, sur le fil d'affichage
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            final ArrayList<modelMessageGroup> list = session.groups().messages(idGroup);
            if (list == null) return;
            final List<MessageListModel.Change> changes = MessageListModel.resume(list, incoming);
            if (idGroup.equals(currentIdGroup())) announce(changes);
        });
    }

    /**
     * Remove user pres call.
     *
     * @param idUser the id user
     */
    public void removeUserPresCall(@NonNull String idUser) {
        final String idGroup = currentIdGroup();
        if (idGroup == null) return;

        // la liste et l'annonce du retrait vont ensemble, sur le fil d'affichage : le fil brut qui
        // faisait ce travail modifiait la liste pendant que RecyclerView la lisait
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            final ArrayList<modelMessageGroup> messages = session.groups().messages(idGroup);
            if (messages == null) return;

            final List<MessageListModel.Change> changes = MessageListModel.removePresence(messages, idUser);
            if (changes.isEmpty()) return;
            endReload();
            announce(changes);
        });
    }

    /**
     * Retire le message supprimé par son auteur. La liste du groupe et l'annonce à RecyclerView changent
     * d'un seul tenant, sur le fil d'affichage ; si l'écran montre un autre groupe, la liste conservée
     * change sans rien annoncer.
     */
    public void removeMessage(@NonNull String idGroup, @NonNull String idMessage) {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            final ArrayList<modelMessageGroup> list = session.groups().messages(idGroup);
            if (list == null) return;

            final List<MessageListModel.Change> changes = MessageListModel.removeMessage(list, idMessage);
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
        // la liste et son annonce changent ensemble, sur le fil d'affichage, comme partout ailleurs
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            final ArrayList<modelMessageGroup> list = messages();
            if (list == null) return;
            // l'expiration d'un message ne touche pas à un rechargement en cours : l'indicateur reste tel quel
            final List<MessageListModel.Change> changes = MessageListModel.markObsolete(list, idMessage);
            if (!changes.isEmpty()) announce(changes);
        });
    }

    /**
     * What an "is typing" frame, or the message that ends it, did to the list shown (defect D15 of the tests of
     * 2026-11-25: lines left empty or doubled after typing was erased and taken up again, and nothing said why).
     */
    private static void traceTyping(@NonNull List<modelMessageGroup> list, @NonNull modelMessageGroup message,
                                    @NonNull List<MessageListModel.Change> changes) {
        final enumWs tag = message.getTagMessage();
        final String who = "auteur " + message.getIdUser() + ", message " + message.getIdMessage();
        final String trace = com.project_t48.t8.chat.ChatComposer.TYPING_TAG;
        if (tag == presCallMessageWs) {
            if (changes.isEmpty()) {
                Log.d(trace, "il écrit répété, ligne gardée : " + who);
                return;
            }
            final int lines = typingLines(list, message.getIdUser());
            if (lines > 1) Log.w(trace, "il écrit : " + lines + " lignes pour le même auteur : " + who);
            else Log.i(trace, "il écrit : ligne ajoutée : " + who);
        } else if (tag == enumWs.removePresCallMessageWs) {
            if (changes.isEmpty()) {
                Log.w(trace, "fin de saisie sans ligne affichée (arrivée avant son annonce ?) : " + who);
            } else {
                Log.i(trace, "fin de saisie : ligne retirée : " + who);
            }
        } else if (tag == notificationMessageWs && !changes.isEmpty()
                && changes.get(0).kind == MessageListModel.Change.Kind.CHANGED) {
            Log.i(trace, "message à la place de sa ligne « il écrit » : " + who);
        }
    }

    private static int typingLines(@NonNull List<modelMessageGroup> list, @Nullable String idUser) {
        int lines = 0;
        synchronized (list) {
            for (modelMessageGroup row : list) {
                if (row != null && row.getTagMessage() == presCallMessageWs
                        && java.util.Objects.equals(idUser, row.getIdUser())) {
                    lines++;
                }
            }
        }
        return lines;
    }

    /** How often the "is typing" lines of the group shown are checked for their age while some are shown. */
    private static final long TYPING_CHECK_MS = 10_000;

    private final Handler typingTimer = new Handler(Looper.getMainLooper());
    private boolean typingCheckPending = false;
    private final Runnable typingCheck = () -> {
        typingCheckPending = false;
        final ArrayList<modelMessageGroup> list = messages();
        if (list == null) return;
        final List<MessageListModel.Change> changes = MessageListModel.expireTyping(list, System.currentTimeMillis());
        if (!changes.isEmpty()) {
            // defect D15 (tests of 2026-11-25): a line that expires never got its end, or got it first
            Log.w(com.project_t48.t8.chat.ChatComposer.TYPING_TAG, changes.size()
                    + " ligne(s) « il écrit » retirée(s) après une minute sans nouvelle ni fin");
            announce(changes);
        }
        followTyping();
    };

    /**
     * Keeps checking the "is typing" lines of the group shown while it shows some (defect D8 of the tests of
     * 2026-11-24): a line not announced again for a minute goes away, its end may never come. Called when a group is
     * shown and when an announcement arrives.
     */
    public void followTyping() {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            if (typingCheckPending) return;
            final ArrayList<modelMessageGroup> list = messages();
            if (list == null || !MessageListModel.hasTyping(list)) return;
            typingCheckPending = true;
            typingTimer.postDelayed(typingCheck, TYPING_CHECK_MS);
        });
    }

    /**
     * Ajoute un message arrivé du flux.
     *
     * <p>Le travail se fait d'un bloc sur le fil d'affichage : la liste que RecyclerView lit ne change
     * jamais ailleurs, et les annonces correspondent à ce qu'elle contient.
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
     * Demande d'un coup les profils des auteurs que la mémoire ne connaît pas encore.
     *
     * <p>La liste ne cherche plus les avatars : chaque ligne charge le sien en se liant
     * ({@code UserAvatarLoader}), dès que le profil est connu. Il restait ici un appel
     * {@code getUserService} par message — une demande réseau et, sur un fil de travail, une attente
     * de 5 s par auteur — suivi d'un téléchargement qui rafraîchissait les lignes de l'auteur ; une
     * seule demande groupée suffit.
     */
    private void requestAuthors(@NonNull Collection<String> idUsers) {
        final ArrayList<String> ids = new ArrayList<>();
        for (String idUser : idUsers) {
            if (idUser != null) ids.add(idUser);
        }
        if (!ids.isEmpty()) session.users().request(ids);
    }

    /**
     * Range un message arrivé dans la liste du groupe, sur le fil d'affichage, puis fait défiler jusqu'à
     * lui s'il s'affiche. Les règles de la présence d'appel sont celles de {@link MessageListModel}.
     */
    private void insertMessage(@NonNull RecyclerView parent, @NonNull String idGroup,
                               @NonNull modelMessageGroup message, boolean reverseOrder) {
        final ArrayList<modelMessageGroup> list = session.groups().messages(idGroup);
        if (list == null) return;

        // l'écran montre peut-être un autre groupe depuis l'arrivée du message : rien à annoncer alors,
        // et seul un vrai message est gardé pour l'affichage futur
        if (!idGroup.equals(currentIdGroup())) {
            if (message.getTagMessage() == notificationMessageWs) session.groups().addMessage(idGroup, reverseOrder, message);
            return;
        }

        final List<MessageListModel.Change> changes = MessageListModel.insert(list, message, reverseOrder);
        traceTyping(list, message, changes);
        if (message.getTagMessage() == presCallMessageWs) followTyping();
        if (changes.isEmpty()) return;
        endReload();
        announce(changes);

        for (MessageListModel.Change change : changes) {
            if (change.kind == MessageListModel.Change.Kind.INSERTED) {
                // getItemCount() désigne une position au-delà du dernier élément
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

        // une seule ligne d'attente, même si le défilement redemande un chargement avant la fin du premier
        final List<MessageListModel.Change> changes = MessageListModel.addWaitRow(list);
        if (changes.isEmpty()) return;
        announce(changes);
        parent.smoothScrollToPosition(0);
    }

    /**
     * Retire la ligne d'attente d'un rechargement, et lève l'indicateur de chargement.
     *
     * <p>Elle n'était retirée nulle part : le null inséré par {@link #addReload} restait dans la liste
     * partagée du groupe, où chaque parcours le rencontrait. {@link #addAll} la retire quand les
     * messages arrivent ; ceci couvre l'échec du chargement.
     */
    public void removeReload() {
        // retirée hors du fil d'affichage puis annoncée plus tard, la ligne manquait déjà à la liste quand
        // RecyclerView la comptait encore : les deux se font maintenant d'un bloc, sur le fil d'affichage
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            final ArrayList<modelMessageGroup> list = messages();
            final List<MessageListModel.Change> changes = list != null
                    ? MessageListModel.removeWaitRow(list) : Collections.<MessageListModel.Change>emptyList();
            announce(changes);
            endReload();
        });
    }

}
