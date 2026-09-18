package com.project_t48.t8.adapter;

import static com.project_t48.t8.model.modelCommonWs.getMapMessageGroups;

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
import com.project_t48.t8.adapterFragment.adapterFragmentMediaContentUpdateMessage;
import com.project_t48.t8.adapterFragment.adapterFragmentNormalUpdateMessage;
import com.project_t48.t8.fonction.fonctionHelperRecyclerViewPosition;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelUpdateMessage;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class adapterUpdateMessage extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    /**
     * The Type simple.
     */
    private final int TYPE_SIMPLE = 1, /**
     * The Type content.
     */
    TYPE_CONTENT = 2;

    private final Context context;

    private final String idGroup;
    private final String idMessage;
    /**
     * The Interface on load more listener.
     */
    private com.project_t48.t8.interfaces.interfaceOnLoadMoreListener interfaceOnLoadMoreListener;

    private int firstVisibleItem;
    @Nullable
    private Boolean loading = null;

    /**
     * Instantiates a new Adapter message group.
     *
     * @param context           the context
     * @param messagesContainer the messages container
     */
    public adapterUpdateMessage(Context context, @NonNull RecyclerView messagesContainer, String idGroup, String idMessage) {

        this.idGroup = idGroup;
        this.idMessage = idMessage;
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

    public void setReload(Boolean loaded) {
        loading = loaded;
    }

    public void setInterfaceOnLoadMoreListener(com.project_t48.t8.interfaces.interfaceOnLoadMoreListener interfaceOnLoadMoreListener) {
        this.interfaceOnLoadMoreListener = interfaceOnLoadMoreListener;
    }

    @Nullable
    public modelUpdateMessage getItemNormal(int position) {

        List<modelUpdateMessage> list = new ArrayList<>();
        if (getMapMessageGroups(idGroup) != null) {
            for (modelMessageGroup messageGroup : getMapMessageGroups(idGroup)) {
                if (messageGroup.getIdMessage().equals(idMessage)) {
                    list.addAll(messageGroup.getUpdates());
                    break;
                }
            }
        }

        if (!list.isEmpty() && position > -1) {
            return list.get(position);
        }
        return null;
    }

    public long getItemId(int position) {
        return position;
    }

    @Override
    public int getItemViewType(int position) {
        int viewType = TYPE_SIMPLE;

        return viewType;
    }

    /**
     * Gets item count.
     *
     * @return the item count
     */
    public int getItemCount() {
        int size = 0;
        if (getMapMessageGroups(idGroup) != null) {
            for (modelMessageGroup messageGroup : getMapMessageGroups(idGroup)) {
                if (messageGroup.getIdMessage().equals(idMessage)) {
                    size = messageGroup.getUpdates().size();
                    break;
                }
            }
        }
        return size;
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
            case TYPE_CONTENT -> {
                view = LayoutInflater.from(context).inflate(R.layout.item_message_group_media_content, parent, false);
                return new adapterFragmentMediaContentUpdateMessage(view);
            }
            case TYPE_SIMPLE -> {
                view = LayoutInflater.from(context).inflate(R.layout.item_message_group, parent, false);
                return new adapterFragmentNormalUpdateMessage(view, context);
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
            modelUpdateMessage item = getItemNormal(position);
            switch (getItemViewType(position)) {
                case TYPE_CONTENT -> {
                    item = getItemNormal(position);
                    //((adapterFragmentMediaContentUpdateMessage) holder).MediaItem(item, getItemNormal(position - 1), position); //si le corps
                }
                case TYPE_SIMPLE -> {
                    item = getItemNormal(position);
                    ((adapterFragmentNormalUpdateMessage) holder).SimpleItem(item, getItemNormal(position - 1), position); //si le corps
                }
                default ->
                        throw new IllegalStateException("Unexpected value: " + getItemViewType(position));
            }
        }
    }
}
