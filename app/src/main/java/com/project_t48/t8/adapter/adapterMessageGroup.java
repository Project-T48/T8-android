package com.project_t48.t8.adapter;

import static com.projectt48.T6.enums.enumWs.notificationMessageWs;
import static com.projectt48.T6.enums.enumWs.presCallMessageWs;
import static com.projectt48.T6.enums.enumWs.removePresCallMessageWs;
import static com.project_t48.t8.model.modelCommonWs.addMessageToGroup;
import static com.project_t48.t8.model.modelCommonWs.getMapMessageGroups;
import static com.project_t48.t8.model.modelCommonWs.setUserService;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.adapterFragment.MediaMessageHolder;
import com.project_t48.t8.adapterFragment.LoadingRowHolder;
import com.project_t48.t8.adapterFragment.TextMessageHolder;
import com.project_t48.t8.adapterFragment.TypingRowHolder;
import com.project_t48.t8.chat.MessageExpiry;
import com.projectt48.T6.enums.enumWs;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionHelperRecyclerViewPosition;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionTimeDisplay;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.fragment.fragment_include_view_recyclerView_service;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;


import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;

public class adapterMessageGroup extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    /**
     * Les types de ligne : l'attente d'un rechargement, un message de texte (à droite s'il est de
     * l'utilisateur courant, à gauche sinon), un message avec média (de même), un auteur qui écrit (du
     * même côté que ses messages). Le type d'une ligne est son rang dans cette énumération.
     */
    private enum RowType {
        RELOAD, TEXT_OUT, TEXT_IN, MEDIA_OUT, MEDIA_IN, TYPING_OUT, TYPING_IN
    }

    private final Context context;
    private final fragment_include_view_recyclerView_service recyclerViewService;
    private final MessageExpiry expiry;
    private final adapterInternalItemMessage.inflaterContentMedia inflaterContentMedia;
    private final fonctionT8Dialog.ListenerActionButtonChat listenerActionButtonChat;
    /**
     * The Interface on load more listener.
     */
    private com.project_t48.t8.interfaces.interfaceOnLoadMoreListener interfaceOnLoadMoreListener;
    /**
     * Vrai tant qu'un chargement d'anciens messages est en cours.
     */
    private boolean loading = false;

    /**
     * Instantiates a new Adapter message group.
     *
     * @param context                  the context
     * @param expiry                   la durée d'affichage des messages, partagée avec le minuteur des lignes
     * @param inflaterContentMedia     the inflater content media
     * @param listenerActionButtonChat the listener action button chat
     * @param messagesContainer        the messages container
     */
    public adapterMessageGroup(Context context, fragment_include_view_recyclerView_service recyclerViewService,
                               @NonNull MessageExpiry expiry,
                               adapterInternalItemMessage.inflaterContentMedia inflaterContentMedia,
                               fonctionT8Dialog.ListenerActionButtonChat listenerActionButtonChat,
                               @NonNull RecyclerView messagesContainer) {
        this.recyclerViewService = recyclerViewService;
        this.expiry = expiry;
        this.inflaterContentMedia = inflaterContentMedia;
        this.listenerActionButtonChat = listenerActionButtonChat;
        this.context = context;
        messagesContainer.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                super.onScrollStateChanged(recyclerView, newState);
                if (newState != RecyclerView.SCROLL_STATE_IDLE) return;

                // arrivé en haut de la liste : les anciens messages se chargent, un chargement à la fois
                final fonctionHelperRecyclerViewPosition helper = fonctionHelperRecyclerViewPosition.createHelper(recyclerView);
                if (!loading && helper.findFirstCompletelyVisibleItemPosition() == 0 && getItemCount() >= 15
                        && interfaceOnLoadMoreListener != null) {
                    setReload(true);
                    interfaceOnLoadMoreListener.onLoadMore();
                }
            }
        });
    }

    public boolean isReloading() {
        return loading;
    }

    /**
     * Sets interface on load more listener.
     *
     * @param interfaceOnLoadMoreListener the interface on load more listener
     */
    public void setInterfaceOnLoadMoreListener(com.project_t48.t8.interfaces.interfaceOnLoadMoreListener interfaceOnLoadMoreListener) {
        this.interfaceOnLoadMoreListener = interfaceOnLoadMoreListener;
    }

    /**
     * Sets reload.
     *
     * @param loaded the loaded
     */
    public void setReload(boolean loaded) {
        loading = loaded;
    }

    /**
     * Les messages du groupe affiché, ou {@code null} quand aucun groupe ne l'est.
     */
    @Nullable
    private ArrayList<modelMessageGroup> messages() {
        final modelGroup group = recyclerViewService.getCurrentGroup();
        return group != null && group.getIdGroup() != null ? getMapMessageGroups(group.getIdGroup()) : null;
    }

    @Nullable
    private String currentIdGroup() {
        final modelGroup group = recyclerViewService.getCurrentGroup();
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
        if (list == null) return null;
        // la liste raccourcit sous le verrou d'un autre fil : taille et lecture vont ensemble
        synchronized (list) {
            return position >= 0 && position < list.size() ? list.get(position) : null;
        }
    }

    /**
     * La position du message, ou -1 quand la liste affichée ne le contient pas.
     *
     * @return the item position
     */
    public int getItemIdPosition(String id) {
        final List<modelMessageGroup> list = messages();
        if (list == null || id == null) return -1;
        synchronized (list) {
            for (int i = 0; i < list.size(); i++) {
                // la ligne d'attente d'un rechargement est un null dans la liste
                final modelMessageGroup message = list.get(i);
                if (message != null && id.equals(message.getIdMessage())) return i;
            }
        }
        return -1;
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
     * Vrai quand le message est de l'utilisateur courant : sa ligne est à droite.
     */
    private static boolean isMine(@NonNull modelMessageGroup message) {
        return fonctionUserPreferences.getIdUserCurrent().equals(message.getIdUser());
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
                return new MediaMessageHolder(view, context, type == RowType.MEDIA_OUT, listenerActionButtonChat,
                        inflaterContentMedia, recyclerViewService.getCurrentGroup());
            }
            case TYPING_OUT, TYPING_IN -> {
                final boolean mine = type == RowType.TYPING_OUT;
                return new TypingRowHolder(inflateSide(inflater, parent, mine), context, mine);
            }
            case TEXT_OUT, TEXT_IN -> {
                final boolean mine = type == RowType.TEXT_OUT;
                return new TextMessageHolder(inflateSide(inflater, parent, mine), context, mine,
                        listenerActionButtonChat, recyclerViewService.getCurrentGroup());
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
            final ArrayList<modelMessageGroup> list = getMapMessageGroups(idGroup);
            if (list == null) {
                setReload(false);
                return;
            }

            final boolean placeholder;
            final int start;
            final ArrayList<modelMessageGroup> fresh = new ArrayList<>();
            synchronized (list) {
                // la ligne d'attente d'un rechargement disparaît avec l'arrivée de ce qu'elle attendait
                placeholder = list.removeIf(Objects::isNull);
                // un message déjà dans la liste n'y entre pas une seconde fois : le flux réémet
                // après une reconnexion
                final HashSet<String> known = new HashSet<>();
                for (modelMessageGroup message : list) {
                    if (message.getIdMessage() != null) known.add(message.getIdMessage());
                }
                for (modelMessageGroup message : toAdd) {
                    if (message.getIdMessage() == null || known.add(message.getIdMessage())) fresh.add(message);
                }
                start = reverseOrder ? 0 : list.size();
                addMessageToGroup(idGroup, reverseOrder, fresh);
            }
            // la liste affichée est celle du groupe courant : si l'écran en montre déjà un autre,
            // il n'y a rien à annoncer
            if (idGroup.equals(currentIdGroup())) {
                if (placeholder) notifyItemRemoved(0);
                // toute la plage est annoncée : une seule insertion annoncée pour N éléments ajoutés
                // laissait RecyclerView avec N - 1 éléments de retard
                if (!fresh.isEmpty()) notifyItemRangeInserted(start, fresh.size());
            }
            setReload(false);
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
            final ArrayList<modelMessageGroup> messages = getMapMessageGroups(idGroup);
            if (messages == null) return;

            int removed = -1;
            synchronized (messages) {
                for (int i = 0; i < messages.size(); i++) {
                    final modelMessageGroup messageGroup = messages.get(i);
                    if (messageGroup != null && idUser.equals(messageGroup.getIdUser())
                            && presCallMessageWs.equals(messageGroup.getTagMessage())) {
                        // l'index se prend avant la suppression, la notification part après :
                        // l'ordre inverse annonçait un retrait alors que getItemCount() comptait
                        // encore l'élément, ce que RecyclerView refuse
                        removed = i;
                        messages.remove(i);
                        break;
                    }
                }
            }
            if (removed >= 0) {
                setReload(false);
                notifyRemoval(removed);
            }
        });
    }

    /**
     * Remove by id.
     *
     * @param idMessage the id message
     */
    public void obsoleteById(@Nullable String idMessage) {
        final ArrayList<modelMessageGroup> list = messages();
        if (idMessage == null || list == null) return;

        // l'expiration d'un message ne touche pas à un rechargement en cours : l'indicateur reste tel quel
        int expired = -1;
        synchronized (list) {
            for (int i = 0; i < list.size(); i++) {
                final modelMessageGroup message = list.get(i);
                if (message != null && idMessage.equals(message.getIdMessage()) && !message.isObsolete()) {
                    message.setObsolete(true);
                    expired = i;
                    break;
                }
            }
        }
        if (expired >= 0) {
            final int position = expired;
            fonctionCallHandlerSecure.runOnUiThread(() -> notifyItemChanged(position));
        }
    }

    @NonNull
    public enumWs getTagFutureMessage(String idUser) {
        final ArrayList<modelMessageGroup> messageGroups = messages();
        if (messageGroups != null && idUser != null) {
            synchronized (messageGroups) {
                for (modelMessageGroup messageGroup : messageGroups) {
                    if (messageGroup != null && presCallMessageWs.equals(messageGroup.getTagMessage())
                            && idUser.equals(messageGroup.getIdUser())) {
                        return notificationMessageWs;
                    }
                }
            }
        }
        return presCallMessageWs;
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
    private static void requestAuthors(@NonNull Collection<String> idUsers) {
        final ArrayList<String> ids = new ArrayList<>();
        for (String idUser : idUsers) {
            if (idUser != null) ids.add(idUser);
        }
        if (!ids.isEmpty()) setUserService(ids);
    }

    /**
     * Range un message arrivé dans la liste du groupe, sur le fil d'affichage.
     *
     * <p>Un auteur qui tape a une ligne « présence d'appel » : le message qu'il envoie la remplace, sa
     * fin de saisie la retire, une seconde annonce de saisie est ignorée.
     */
    private void insertMessage(@NonNull RecyclerView parent, @NonNull String idGroup,
                               @NonNull modelMessageGroup message, boolean reverseOrder) {
        final ArrayList<modelMessageGroup> list = getMapMessageGroups(idGroup);
        if (list == null) return;

        // l'écran montre peut-être un autre groupe depuis l'arrivée du message : rien à annoncer alors,
        // et seul un vrai message est gardé pour l'affichage futur
        if (!idGroup.equals(currentIdGroup())) {
            if (message.getTagMessage() == notificationMessageWs) addMessageToGroup(idGroup, reverseOrder, message);
            return;
        }

        final enumWs tag = message.getTagMessage();
        int presCall = -1;
        final ArrayList<Integer> duplicates = new ArrayList<>();
        boolean alreadyThere = false;
        synchronized (list) {
            for (int i = 0; i < list.size(); i++) {
                final modelMessageGroup row = list.get(i);
                if (row == null) continue;
                // un message déjà affiché ne revient pas une seconde fois (écho du serveur, reconnexion du flux)
                if (row.getTagMessage() != presCallMessageWs && message.getIdMessage() != null
                        && message.getIdMessage().equals(row.getIdMessage())) {
                    alreadyThere = true;
                } else if (tag != null && row.getTagMessage() == presCallMessageWs
                        && Objects.equals(row.getIdUser(), message.getIdUser())) {
                    if (presCall < 0) presCall = i;
                    else duplicates.add(i);
                }
            }
        }
        if (alreadyThere) return;

        // les doublons de présence sont retirés de la fin vers le début : dans l'autre sens, chaque
        // suppression décale les suivantes et ce sont d'autres messages qui disparaissent
        for (int index = duplicates.size() - 1; index >= 0; index--) {
            final int position = duplicates.get(index);
            final boolean removed;
            synchronized (list) {
                removed = position < list.size();
                if (removed) list.remove(position);
            }
            if (removed) {
                setReload(false);
                notifyRemoval(position);
            }
        }

        if (presCall >= 0 && tag != null) {
            switch (tag) {
                case notificationMessageWs -> {
                    // la ligne de saisie devient le message : même nombre de lignes, c'est une mise à jour
                    synchronized (list) {
                        list.set(presCall, message);
                    }
                    setReload(false);
                    notifyItemChanged(presCall);
                }
                case removePresCallMessageWs -> {
                    synchronized (list) {
                        list.remove(presCall);
                    }
                    setReload(false);
                    notifyRemoval(presCall);
                }
                case presCallMessageWs -> {
                    // l'indicateur de saisie de cet auteur est déjà affiché
                }
                default -> appendMessage(parent, idGroup, message, reverseOrder);
            }
        } else if (tag != removePresCallMessageWs) {
            // une fin de saisie sans indicateur affiché n'a rien à retirer et ne s'affiche pas
            appendMessage(parent, idGroup, message, reverseOrder);
        }
    }

    private void appendMessage(@NonNull RecyclerView parent, @NonNull String idGroup,
                               @NonNull modelMessageGroup message, boolean reverseOrder) {
        addMessageToGroup(idGroup, reverseOrder, message);
        setReload(false);
        setMessage(parent, reverseOrder);
    }

    /**
     * Annonce le retrait d'un message, une fois la liste effectivement à jour.
     *
     * <p>Le second argument de {@code notifyItemRangeChanged} est un nombre d'éléments, pas une
     * position de fin : les appels passaient {@code getItemCount()} en partant d'une position
     * quelconque, ce qui déclarait des changements au-delà de la liste.
     *
     * @param position l'index qu'occupait le message ; ignoré s'il est négatif — le message n'y
     *                 était pas
     */
    private void notifyRemoval(int position) {
        if (position < 0) return;

        fonctionCallHandlerSecure.runOnUiThread(() -> {
            notifyItemRemoved(position);
            if (position < getItemCount()) {
                notifyItemRangeChanged(position, getItemCount() - position);
            }
        });
    }

    /**
     * Annonce l'arrivée d'un message et fait défiler jusqu'à lui.
     *
     * <p>Un seul message est ajouté par appel. La branche inversée annonçait pourtant
     * {@code getItemCount()} insertions en tête : RecyclerView ajoutait ce nombre à son propre
     * compte, qui divergeait aussitôt de celui de l'adaptateur.
     *
     * <p>Seule la ligne qui suit un message inséré en tête dépend de lui (son avatar se masque selon
     * le message précédent) : c'est elle qui se met à jour, et non la ligne qui vient d'arriver.
     */
    private void setMessage(@NonNull RecyclerView parent, boolean reverseOrder) {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            final int position = reverseOrder ? 0 : getItemCount() - 1;
            notifyItemInserted(position);
            if (reverseOrder && getItemCount() > 1) notifyItemChanged(1);

            // getItemCount() désigne une position au-delà du dernier élément
            parent.smoothScrollToPosition(reverseOrder ? 0 : Math.max(0, getItemCount() - 1));
        });
    }

    /**
     * Add reload.
     *
     * @param parent the parent
     */
    public void addReload(@NonNull RecyclerView parent) {
        final ArrayList<modelMessageGroup> list = messages();
        if (list == null) return;

        synchronized (list) {
            // une seule ligne d'attente, même si le défilement redemande un chargement avant la fin du premier
            if (!list.isEmpty() && list.get(0) == null) return;
            list.add(0, null);
        }
        notifyItemInserted(0);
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
        final ArrayList<modelMessageGroup> list = messages();
        boolean removed = false;
        if (list != null) {
            synchronized (list) {
                removed = list.removeIf(Objects::isNull);
            }
        }
        final boolean announce = removed;
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            if (announce) notifyItemRemoved(0);
            setReload(false);
        });
    }

}
