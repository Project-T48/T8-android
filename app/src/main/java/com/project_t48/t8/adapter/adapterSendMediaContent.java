package com.project_t48.t8.adapter;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.projectt48.T6.model.modelMediaSend;

import java.util.ArrayList;
import java.util.List;

/**
 * The type Adapter send media content.
 */
public class adapterSendMediaContent extends RecyclerView.Adapter<adapterSendMediaContent.SingleItemRowHolder> {

    /**
     * The constant itemsList.
     */
    private static final ArrayList<modelMediaSend> itemsList = new ArrayList<>();
    /**
     * The M context.
     */
    private final Context mContext;

    /**
     * Instantiates a new Adapter send media content.
     *
     * @param context the context
     */
    public adapterSendMediaContent(Context context) {

        this.mContext = context;
    }

    /**
     * Add.
     *
     * @param message the message
     */
    public void add(modelMediaSend message) {
        itemsList.add(message);
    }

    /**
     * Add.
     *
     * @param message the message
     */
    public void add(@NonNull List<modelMediaSend> message) {
        itemsList.addAll(message);
    }

    /**
     * Remove.
     *
     * @param message the message
     */
    public void remove(@NonNull List<modelMediaSend> message) {
        itemsList.removeAll(message);
    }

    /**
     * Remove.
     *
     * @param message the message
     */
    public void remove(modelMediaSend message) {
        final int position = itemsList.indexOf(message);
        if (position < 0) return;

        // le retrait ne prévenait personne : la liste raccourcissait sans que RecyclerView
        // l'apprenne, et le décompte divergeait dès l'opération suivante
        itemsList.remove(position);
        notifyItemRemoved(position);
    }

    /**
     * Clear.
     */
    public void clear() {
        int size = itemsList.size();
        itemsList.clear();
        notifyItemRangeRemoved(0, size);
    }

    /**
     * Gets item.
     *
     * @param position the position
     * @return the item
     */
    public modelMediaSend getItem(int position) {
        if (itemsList != null) {
            return itemsList.get(position);
        } else {
            return null;
        }
    }

    /**
     * Gets items list.
     *
     * @return the items list
     */
    @NonNull
    public ArrayList<modelMediaSend> getItemsList() {
        return itemsList;
    }

    /**
     * On create view holder single item row holder.
     *
     * @param viewGroup the view group
     * @param i         the
     * @return the single item row holder
     */
    @NonNull
    @Override
    public SingleItemRowHolder onCreateViewHolder(@NonNull ViewGroup viewGroup, int i) {
        View v = LayoutInflater.from(viewGroup.getContext()).inflate(R.layout.item_list_media_image_send, null);
        SingleItemRowHolder mh = new SingleItemRowHolder(v);
        return mh;
    }

    /**
     * On bind view holder.
     *
     * @param holder   the holder
     * @param position the position
     */
    @Override
    public void onBindViewHolder(@NonNull SingleItemRowHolder holder, int position) {
        final modelMediaSend item = getItem(position);
        if (item != null) {
            getItem(position).setPosition(position);
            holder.itemImage.setImageDrawable(Drawable.createFromPath(item.getMediaSelectedBrut().getPath()));

            holder.progressBar.setIndeterminate(false);
            if (item.getPourcent() <= 0) {
                holder.progressBar.setVisibility(View.GONE);
            } else {
                if (holder.progressBar.getVisibility() == View.GONE) {
                    holder.progressBar.setVisibility(View.VISIBLE);
                }
                holder.progressBar.setProgress(item.getPourcent());
            }
            holder.result.setVisibility(View.GONE);

        } else {
            holder.itemView.setVisibility(View.GONE);
        }
    }

    /**
     * Gets item count.
     *
     * @return the item count
     */
    @Override
    public int getItemCount() {
        return (null != itemsList ? itemsList.size() : 0);
    }

    /**
     * The type Single item row holder.
     */
    class SingleItemRowHolder extends RecyclerView.ViewHolder {

        /**
         * The Item image.
         */
        private final ImageView itemImage;
        /**
         * The Progress bar.
         */
        private final ProgressBar progressBar;
        /**
         * The Result.
         */
        private final ImageView result;

        /**
         * Instantiates a new Single item row holder.
         *
         * @param view the view
         */
        SingleItemRowHolder(@NonNull View view) {
            super(view);
            this.progressBar = view.findViewById(R.id.progressBar_send_media_image);
            this.itemImage = view.findViewById(R.id.img_id_send_media_image);
            this.result = view.findViewById(R.id.image_result_send_media_image);

        }
    }

}
