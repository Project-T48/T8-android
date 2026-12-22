package com.project_t48.t8.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.adapterFragment.EditHistoryHolder;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelUpdateMessage;

import java.util.Collections;
import java.util.List;

/**
 * The edit history of a message.
 *
 * <p>The message is the one the sheet displays: it is kept, and its history read again at each display, since the
 * server may replace the list of it. Searching for the message in the group's whole list, at each binding, also
 * dereferenced the waiting row of a reload.
 */
public class adapterUpdateMessage extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private final Context context;
    private final ChatSession session;
    private final modelMessageGroup message;

    /**
     * Instantiates a new Adapter message group.
     *
     * @param context the context
     * @param session the chat session, where the author's avatar comes from
     * @param message the message whose history is displayed
     */
    public adapterUpdateMessage(Context context, @NonNull ChatSession session, @NonNull modelMessageGroup message) {
        this.context = context;
        this.session = session;
        this.message = message;
    }

    @NonNull
    private List<modelUpdateMessage> updates() {
        final List<modelUpdateMessage> updates = message.getUpdates();
        return updates != null ? updates : Collections.emptyList();
    }

    @Nullable
    public modelUpdateMessage getItemNormal(int position) {
        final List<modelUpdateMessage> list = updates();
        return position >= 0 && position < list.size() ? list.get(position) : null;
    }

    /**
     * Gets item count.
     *
     * @return the item count
     */
    public int getItemCount() {
        return updates().size();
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
        final View view = LayoutInflater.from(context).inflate(R.layout.item_message_out, parent, false);
        return new EditHistoryHolder(view, context, session);
    }

    /**
     * On bind view holder.
     *
     * @param holder   the holder
     * @param position the position
     */
    public void onBindViewHolder(@NonNull final RecyclerView.ViewHolder holder, int position) {
        final modelUpdateMessage item = getItemNormal(position);
        if (item != null) {
            ((EditHistoryHolder) holder).bind(item, getItemNormal(position - 1), position);
        }
    }
}
