package com.project_t48.t8.adapter;

import static com.project_t48.t8.model.modelCommonWs.getMapMessageGroups;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.adapterFragment.adapterFragmentNormalUpdateMessage;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelUpdateMessage;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class adapterUpdateMessage extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private final int TYPE_SIMPLE = 1;

    private final Context context;

    private final String idGroup;
    private final String idMessage;

    /**
     * Instantiates a new Adapter message group.
     *
     * @param context           the context
     * @param messagesContainer the messages container
     */
    public adapterUpdateMessage(Context context, @NonNull RecyclerView messagesContainer, String idGroup, String idMessage) {

        this.idGroup = idGroup;
        this.idMessage = idMessage;
        this.context = context;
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

    @Override
    public int getItemViewType(int position) {
        return TYPE_SIMPLE;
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
        final View view = LayoutInflater.from(context).inflate(R.layout.item_message_group, parent, false);
        return new adapterFragmentNormalUpdateMessage(view, context);
    }

    /**
     * On bind view holder.
     *
     * @param holder   the holder
     * @param position the position
     */
    public void onBindViewHolder(@NotNull final RecyclerView.ViewHolder holder, int position) {
        if (getItemCount() > position) {
            ((adapterFragmentNormalUpdateMessage) holder).SimpleItem(getItemNormal(position), getItemNormal(position - 1), position);
        }
    }
}
