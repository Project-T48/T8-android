package com.project_t48.t8.adapter;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.projectt48.T6.model.modelMediaSend;

import java.util.ArrayList;

/**
 * The type Adapter send media content. UI v2 part 5: the attachments not sent yet, in frames of glass with their ✕
 * (owner, 2026-12-01: « Vignettes avec ✕ pour retirer »), the progress of a sending as a ring.
 */
public class adapterSendMediaContent extends RecyclerView.Adapter<MediaTileHolder> {

    /**
     * The side of an attachment's tile, in dp.
     */
    private static final int THUMBNAIL_DP = 56;
    /** The space between two attachments, and above them in the strip, in dp. */
    private static final int GAP_DP = 8, TOP_DP = 4;

    /**
     * The attachments of this list. It belongs to the adapter: shared between all of them, it sent the media of one
     * conversation into another.
     */
    private final ArrayList<modelMediaSend> itemsList = new ArrayList<>();
    /**
     * The M context.
     */
    private final Context mContext;
    /** What the ✕ of an attachment does: the composer withdraws it. */
    @Nullable
    private java.util.function.Consumer<modelMediaSend> onRemove;

    /**
     * Instantiates a new Adapter send media content.
     *
     * @param context the context
     */
    public adapterSendMediaContent(Context context) {

        this.mContext = context;
    }

    /** What the ✕ of an attachment does (the composer withdraws it). */
    public void setOnRemove(@Nullable java.util.function.Consumer<modelMediaSend> onRemove) {
        this.onRemove = onRemove;
    }

    /**
     * Add.
     *
     * @param message the message
     */
    public void add(modelMediaSend message) {
        // the list and its announcement change together, on the display thread: media arrive from secondary threads
        // while RecyclerView reads the list
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            itemsList.add(message);
            notifyItemInserted(itemsList.size() - 1);
        });
    }

    /**
     * Remove.
     *
     * @param message the message
     */
    public void remove(modelMediaSend message) {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            final int position = itemsList.indexOf(message);
            if (position < 0) return;

            // the removal told no one: the list shortened without RecyclerView learning of it, and the count diverged
            // from the next operation on
            itemsList.remove(position);
            notifyItemRemoved(position);
        });
    }

    /** One attachment changed its file (annotated, copied without its sound): its tile is drawn again. */
    public void changed(modelMediaSend message) {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            final int position = itemsList.indexOf(message);
            if (position >= 0) notifyItemChanged(position);
        });
    }

    /**
     * Clear.
     */
    public void clear() {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            int size = itemsList.size();
            itemsList.clear();
            notifyItemRangeRemoved(0, size);
        });
    }

    /**
     * A copy of the attachments, in order. To be called on the display thread.
     */
    @NonNull
    public ArrayList<modelMediaSend> snapshot() {
        return new ArrayList<>(itemsList);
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
    public MediaTileHolder onCreateViewHolder(@NonNull ViewGroup viewGroup, int i) {
        final MediaTileHolder holder = new MediaTileHolder(viewGroup).size(THUMBNAIL_DP, THUMBNAIL_DP).inert()
                .describeThumb(R.string.attachment_image);
        // the attachment under the finger is read at the touch: the strip may have changed since the binding
        holder.removable(v -> {
            final int position = holder.getBindingAdapterPosition();
            if (position == RecyclerView.NO_POSITION || position >= itemsList.size() || onRemove == null) return;
            onRemove.accept(itemsList.get(position));
        });
        final float density = mContext.getResources().getDisplayMetrics().density;
        final ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) holder.itemView.getLayoutParams();
        params.setMarginEnd(Math.round(GAP_DP * density));
        params.topMargin = Math.round(TOP_DP * density);
        return holder;
    }

    /**
     * On bind view holder.
     *
     * @param holder   the holder
     * @param position the position
     */
    @Override
    public void onBindViewHolder(@NonNull MediaTileHolder holder, int position) {
        final modelMediaSend item = getItem(position);
        if (item != null) {
            getItem(position).setPosition(position);
            // the thumbnail is decoded at its size, off the display thread: createFromPath read the photo at full
            // resolution on that thread (nearly 50 MB for 12 Mpx) at each binding. A file path is not a Uri for
            // Glide; a video gives one of its images there.
            final String path = item.getMediaSelectedBrut().getPath();
            final int side = Math.max(1, Math.round(THUMBNAIL_DP * mContext.getResources().getDisplayMetrics().density));
            if (item.getMediaSelectedBrut().getMediaType() == com.projectt48.T6.enums.enumRefMedia.simpleSound) {
                // a sound has no picture: its note says what the tile is (the sound of a slideshow, HiF FORMATS.md)
                com.bumptech.glide.Glide.with(holder.thumb()).clear(holder.thumb());
                holder.thumb().setImageResource(R.drawable.media_sound);
            } else {
                holder.showLocalThumbnail(path, side, 0);
            }
            holder.setProgress(item.getPourcent());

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

    @Override
    public void onViewRecycled(@NonNull MediaTileHolder holder) {
        super.onViewRecycled(holder);
        holder.clearThumbnail();
    }

}
