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
        return itemsList.get(position);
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
        return itemsList.size();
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
         * Instantiates a new Single item row holder.
         *
         * @param view the view
         */
        SingleItemRowHolder(@NonNull View view) {
            super(view);
            this.progressBar = view.findViewById(R.id.progressBar_send_media_image);
            this.itemImage = view.findViewById(R.id.img_id_send_media_image);

        }
    }

}
