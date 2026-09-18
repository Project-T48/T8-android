package com.project_t48.t8.adapter;

import static com.projectt48.T6.enums.enumWs.notificationMessageWs;
import static com.projectt48.T6.enums.enumWs.presCallMessageWs;
import static com.project_t48.t8.fragment.fragment_include_view_recyclerView_service.isObsolete;
import static com.project_t48.t8.model.modelCommonWs.addMessageToGroup;
import static com.project_t48.t8.model.modelCommonWs.getImageUser;
import static com.project_t48.t8.model.modelCommonWs.getMapMessageGroups;
import static com.project_t48.t8.model.modelCommonWs.getUserService;

import android.content.Context;
import android.os.Handler;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.adapterFragment.adapterFragmentMediaContent;
import com.project_t48.t8.adapterFragment.adapterFragmentNormalMessage;
import com.project_t48.t8.adapterFragment.adapterFragmentPreCallView;
import com.project_t48.t8.adapterFragment.adapterFragmentProgressView;
import com.project_t48.t8.appelReseau.callDownloadImageUserWs;
import com.projectt48.T6.enums.enumWs;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionHelperRecyclerViewPosition;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionTimeDisplay;
import com.project_t48.t8.fragment.fragment_include_view_recyclerView_service;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelUserWs;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.Executors;

public class adapterMessageGroup extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    /**
     * The Type simple.
     */
    private final int TYPE_SIMPLE = 1, /**
     * The Type content.
     */
    TYPE_CONTENT = 2;
    /**
     * The Type reload first.
     */
    private final int TYPE_RELOAD_FIRST = -1;
    /**
     * The Type pres call.
     */
    private final int TYPE_PRES_CALL = -2;

    private final Context context;
    private final fragment_include_view_recyclerView_service recyclerViewService;
    private final adapterInternalItemMessage.inflaterContentMedia inflaterContentMedia;
    private final fonctionT8Dialog.ListenerActionButtonChat listenerActionButtonChat;
    /**
     * The Interface on load more listener.
     */
    private com.project_t48.t8.interfaces.interfaceOnLoadMoreListener interfaceOnLoadMoreListener;
    /**
     * The Loading.
     */
    @Nullable
    private Boolean loading = null;
    /**
     * The First visible item.
     */
    private int firstVisibleItem;

    /**
     * Instantiates a new Adapter message group.
     *
     * @param context                  the context
     * @param inflaterContentMedia     the inflater content media
     * @param listenerActionButtonChat the listener action button chat
     * @param messagesContainer        the messages container
     */
    public adapterMessageGroup(Context context, fragment_include_view_recyclerView_service recyclerViewService,
                               adapterInternalItemMessage.inflaterContentMedia inflaterContentMedia,
                               fonctionT8Dialog.ListenerActionButtonChat listenerActionButtonChat,
                               @NonNull RecyclerView messagesContainer) {
        this.recyclerViewService = recyclerViewService;
        this.inflaterContentMedia = inflaterContentMedia;
        this.listenerActionButtonChat = listenerActionButtonChat;
        RecyclerView.RecycledViewPool viewPool = new RecyclerView.RecycledViewPool();
        this.context = context;
        messagesContainer.setRecycledViewPool(viewPool);
        messagesContainer.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);
            }

            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                super.onScrollStateChanged(recyclerView, newState);
                if (newState == AbsListView.OnScrollListener.SCROLL_STATE_IDLE) {
                    fonctionHelperRecyclerViewPosition visibleThreshold = fonctionHelperRecyclerViewPosition.createHelper(recyclerView);
                    firstVisibleItem = visibleThreshold.findFirstCompletelyVisibleItemPosition() + 5;
                    if (isReloading() != null && !isReloading() && firstVisibleItem <= 5 && getItemCount() >= 15) {
                        if (interfaceOnLoadMoreListener != null) {
                            setReload(true);
                            firstVisibleItem = 1;
                            interfaceOnLoadMoreListener.onLoadMore();
                        }
                    }
                }
            }
        });
    }

    public Boolean isReloading() {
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
    public void setReload(Boolean loaded) {
        loading = loaded;
    }

    /**
     * Gets item.
     *
     * @param position the position
     * @return the item
     */
    @Nullable
    public modelMessageGroup getItemNormal(int position) {
        List<modelMessageGroup> list = getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup());
        if (list != null && !list.isEmpty() && position > -1) {
            return list.get(position);
        }
        return null;
    }

    /**
     * Gets item id.
     *
     * @return the item id
     */
    public int getItemIdPosition(String id) {
        int position = 0;
        List<modelMessageGroup> list = getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup());
        if (list != null && !list.isEmpty()) {
            for (int i = 0; i < list.size(); i++) {
                if (list.get(i).getIdMessage().equals(id)) {
                    position = i;
                }

            }
        }
        return position;
    }

    /**
     * Gets item view type.
     *
     * @param position the position
     * @return the item view type
     */
    @Override
    public int getItemViewType(int position) {
        int viewType = TYPE_SIMPLE;

        if (getItemCount() > position && getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()).get(position) != null) {
            if (getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()).get(position).getMediaSends() != null &&
                    !getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()).get(position).getMediaSends().isEmpty()) {
                viewType = TYPE_CONTENT;
                // on verifie si le message n'est pas contenue dans presCall
            } else if (getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()).get(position).getTagMessage() != null
                    && getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()).get(position).getTagMessage().equals(presCallMessageWs)) {
                viewType = TYPE_PRES_CALL;
            }
        } else {
            viewType = TYPE_RELOAD_FIRST;
        }

        return viewType;
    }

    /**
     * Gets item count.
     *
     * @return the item count
     */
    public int getItemCount() {
        if (getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()) != null)
            return getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()).size();
        else return 0;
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
    public RecyclerView.ViewHolder onCreateViewHolder(@NotNull ViewGroup parent, int viewType) {
        View view;
        switch (viewType) {
            case TYPE_RELOAD_FIRST -> {
                view = LayoutInflater.from(context).inflate(R.layout.progress_bar_add_first, parent, false);
                return new adapterFragmentProgressView(view);
            }
            case TYPE_CONTENT -> {
                view = LayoutInflater.from(context).inflate(R.layout.item_message_group_media_content, parent, false);
                return new adapterFragmentMediaContent(view, context, listenerActionButtonChat, inflaterContentMedia, recyclerViewService.getCurrentGroup());
            }
            case TYPE_PRES_CALL -> {
                view = LayoutInflater.from(context).inflate(R.layout.item_message_pres_call, parent, false);
                return new adapterFragmentPreCallView(view, context);
            }
            case TYPE_SIMPLE -> {
                view = LayoutInflater.from(context).inflate(R.layout.item_message_group, parent, false);
                return new adapterFragmentNormalMessage(view, context, listenerActionButtonChat, recyclerViewService.getCurrentGroup());
            }
            default -> throw new IllegalStateException("Unexpected value: " + viewType);
        }

    }

    /**
     * On bind view holder.
     *
     * @param holder   the holder
     * @param position the position
     */
    public void onBindViewHolder(@NotNull final RecyclerView.ViewHolder holder, int position) {
        if (getItemCount() > position) {
            Handler handler = new Handler();
            modelMessageGroup item = getItemNormal(position);
            switch (getItemViewType(position)) {
                case TYPE_RELOAD_FIRST ->
                        ((adapterFragmentProgressView) holder).progressBar.setIndeterminate(true);
                case TYPE_PRES_CALL ->
                        ((adapterFragmentPreCallView) holder).createView(item, getItemNormal(position - 1), position);
                case TYPE_CONTENT -> {
                    item = getItemNormal(position);
                    item.setDownload(false);
                    ((adapterFragmentMediaContent) holder).MediaItem(item, getItemNormal(position - 1), position); //si le corps
                    new fonctionTimeDisplay(this, item.getIdMessage(), item.getIdUser(), item.getDate(), handler);
                }
                case TYPE_SIMPLE -> {
                    item = getItemNormal(position);
                    item.setDownload(false);
                    ((adapterFragmentNormalMessage) holder).SimpleItem(item, getItemNormal(position - 1), position); //si le corps
                    new fonctionTimeDisplay(this, item.getIdMessage(), item.getIdUser(), item.getDate(), handler);
                }
                default ->
                        throw new IllegalStateException("Unexpected value: " + getItemViewType(position));
            }
        }
    }

    /**
     * Add all.
     *
     * @param messageGroups the message groups
     * @param reverseOrder  the reverse order
     */
    public void addAll(@Nullable ArrayList<modelMessageGroup> messageGroups, boolean reverseOrder) {
        if (messageGroups != null) {
            ArrayList<modelUserWs> userGroups = new ArrayList<>();
            for (int i = 0; i < messageGroups.size(); i++) {
                messageGroups.get(i).setObsolete(isObsolete(messageGroups.get(i).getDate(), messageGroups.get(i).getIdUser()));

                modelUserWs userGroup = getUserService(messageGroups.get(i).getIdUser());
                if (userGroup != null && getImageUser(userGroup.getIdUser()) == null
                        && userGroup.getPhotoUser() != null && !userGroup.getPhotoUser().isEmpty()
                        && !userGroups.contains(userGroup)) {
                    userGroups.add(userGroup);
                }
            }
            new callDownloadImageUserWs(context, fonctionModificationInterface.convertDpToPx(context, 50),
                    fonctionModificationInterface.convertDpToPx(context, 50), false, null, this)
                    .executeOrder(Executors.newSingleThreadExecutor(), userGroups);

            addMessageToGroup(recyclerViewService.getCurrentGroup().getIdGroup(), reverseOrder, messageGroups);
            fonctionCallHandlerSecure.runOnUiThread(() -> notifyItemInserted(getItemCount() - 1));
            setReload(false);
        }
    }

    /**
     * Remove user pres call.
     *
     * @param idUser the id user
     */
    public void removeUserPresCall(@NonNull String idUser) {
        if (recyclerViewService != null && recyclerViewService.getCurrentGroup() != null && recyclerViewService.getCurrentGroup().getIdGroup() != null && getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()) != null) {
            new Thread(() -> {
                for (Iterator<modelMessageGroup> it = getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()).iterator(); it.hasNext(); ) {
                    modelMessageGroup messageGroup = it.next();
                    if ((idUser.equals(messageGroup.getIdUser()) && messageGroup.getTagMessage() != null) && messageGroup.getTagMessage().equals(presCallMessageWs) && getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()) != null) {
                        // l'index se prend avant la suppression, la notification part après :
                        // l'ordre inverse annonçait un retrait alors que getItemCount() comptait
                        // encore l'élément, ce que RecyclerView refuse
                        final int removed = getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()).indexOf(messageGroup);
                        it.remove();
                        setReload(false);
                        notifyRemoval(removed);
                        break;
                    }
                }

            }).start();
        }
    }

    /**
     * Remove by id.
     *
     * @param idMessage the id message
     */
    public void obsoleteById(@Nullable String idMessage) {
        if (idMessage != null && getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()) != null) {
            for (int i = 0; i < getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()).size(); i++) {
                if (getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()).get(i) != null && getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()).get(i).getIdMessage() != null && getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()).get(i).getIdMessage().equals(idMessage)
                        && !getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()).get(i).isObsolete()) {
                    getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()).get(i).setObsolete(true);
                    int finalI = i;
                    fonctionCallHandlerSecure.runOnUiThread(() -> notifyItemChanged(finalI));
                    break;
                }
            }

        }
        setReload(false);
    }

    @NonNull
    public enumWs getTagFutureMessage(String idUser) {
        enumWs messageTag = presCallMessageWs;
        ArrayList<modelMessageGroup> messageGroups = getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup());
        if (messageGroups != null) {
            for (int i = 0, messageGroupsSize = messageGroups.size(); i < messageGroupsSize; i++) {
                modelMessageGroup messageGroup = messageGroups.get(i);

                if (messageGroup != null && messageGroup.getTagMessage() != null)
                    if (messageGroup.getTagMessage().equals(presCallMessageWs) && messageGroup.getIdUser().equals(idUser)) {
                        messageTag = notificationMessageWs;
                        break;
                    }
            }
        }
        return messageTag;
    }

    /**
     * Add.
     *
     * @param parent       the parent
     * @param message      the message
     * @param reverseOrder the reverse order
     */

    public synchronized void add(@NonNull RecyclerView parent, @Nullable modelMessageGroup message, boolean reverseOrder) {

        if (message != null) {
            modelMessageGroup preCallMessageUser = null;
            ArrayList<Integer> deleteOldFuturePresCallMessage = new ArrayList<>();
            modelUserWs userGroup = getUserService(message.getIdUser());

            if (userGroup != null && getImageUser(userGroup.getIdUser()) == null && userGroup.getPhotoUser() != null && !userGroup.getPhotoUser().isEmpty()) {

                ArrayList<modelUserWs> userWs = new ArrayList<modelUserWs>();
                userWs.add(userGroup);
                new callDownloadImageUserWs(context, fonctionModificationInterface.convertDpToPx(context, 50),
                        fonctionModificationInterface.convertDpToPx(context, 50), false, null, this)
                        .executeOrder(Executors.newSingleThreadExecutor(), userWs);

            }
            // on recherche dans la liste si le message contient l'ordre PresCall ou removePrecall on suprime le message ou update

            if (getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()) != null
                    && getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()).size() > 0 && message.getTagMessage() != null) {

                // on recherche les presCallMessage et on supprime les doublon s'ils existe dans le future
                for (int i = 0; getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()).size() > i; i++) {
                    modelMessageGroup tempo = getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()).get(i);
                    // un message sans drapeau existe : le vérifier ici évite de le déréférencer
                    if (tempo.getTagMessage() != null && tempo.getIdUser().equals(message.getIdUser())
                            && tempo.getTagMessage().equals(presCallMessageWs)) {
                        if (preCallMessageUser == null) preCallMessageUser = tempo;
                        else deleteOldFuturePresCallMessage.add(i);

                    }
                }
                // les positions sont retirées de la fin vers le début : dans l'autre sens, chaque
                // suppression décale les suivantes et ce sont d'autres messages qui disparaissent.
                // i est bien une position — indexOf(i) cherchait un Integer dans une liste de
                // messages et rendait toujours -1, alors que la suppression, elle, portait sur la
                // position.
                for (int index = deleteOldFuturePresCallMessage.size() - 1; index >= 0; index--) {
                    final int position = deleteOldFuturePresCallMessage.get(index);
                    if (getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()).size() <= position) continue;

                    setReload(false);
                    getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()).remove(position);
                    notifyRemoval(position);
                }
                if (preCallMessageUser != null) {
                    switch (message.getTagMessage()) {
                        case notificationMessageWs -> {
                            getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()).set(getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()).indexOf(preCallMessageUser), message);
                            setReload(false);
                            setMessage(parent, reverseOrder);
                        }
                        case removePresCallMessageWs -> {
                            modelMessageGroup finalPreCallMessageUser = preCallMessageUser;
                            final int removed = getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()).indexOf(finalPreCallMessageUser);
                            setReload(false);
                            getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()).remove(finalPreCallMessageUser);
                            notifyRemoval(removed);
                        }
                    }
                } else {
                    addMessageToGroup(recyclerViewService.getCurrentGroup().getIdGroup(), reverseOrder, message);
                    setReload(false);
                    setMessage(parent, reverseOrder);
                }
            } else {
                addMessageToGroup(recyclerViewService.getCurrentGroup().getIdGroup(), reverseOrder, message);
                setReload(false);
                setMessage(parent, reverseOrder);
            }
        }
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
     */
    private void setMessage(@NonNull RecyclerView parent, boolean reverseOrder) {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            final int position = reverseOrder ? 0 : getItemCount() - 1;
            notifyItemInserted(position);
            if (getItemCount() - 1 > 0) notifyItemChanged(getItemCount() - 1);

            // getItemCount() désigne une position au-delà du dernier élément
            parent.smoothScrollToPosition(reverseOrder ? 0 : Math.max(0, getItemCount() - 1));
        });
    }

    /**
     * Remove.
     *
     * @param message the message
     */
    public void remove(@NonNull List<modelMessageGroup> message) {
        final List<modelMessageGroup> messages = getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup());
        if (messages == null) return;

        // la liste changeait sans que personne ne le dise : l'adaptateur et RecyclerView ne
        // comptaient plus la même chose dès le retrait suivant
        if (messages.removeAll(message)) notifyDataSetChanged();
    }

    /**
     * Remove.
     *
     * @param i the
     */
    public void remove(int i) {
        if (getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()) != null) {
            getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()).remove(i);
            notifyItemRemoved(i);

        }
    }

    /**
     * Remove.
     *
     * @param message the message
     */
    public void remove(modelMessageGroup message) {
        final List<modelMessageGroup> messages = getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup());
        if (messages == null) return;

        // l'index se prend avant : le chercher après la suppression rendait -1, et
        // notifyItemRemoved(-1) fait sortir RecyclerView de ses bornes
        final int position = messages.indexOf(message);
        if (position < 0) return;

        messages.remove(position);
        notifyItemRemoved(position);
    }

    /**
     * Add reload.
     *
     * @param parent the parent
     */
    public void addReload(@NonNull RecyclerView parent) {
        if (getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()) != null) {
            getMapMessageGroups(recyclerViewService.getCurrentGroup().getIdGroup()).add(0, null);
            notifyItemInserted(0);
            parent.smoothScrollToPosition(0);
        }
    }

}

