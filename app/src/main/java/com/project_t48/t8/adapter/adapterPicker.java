package com.project_t48.t8.adapter;

import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.model.PickerItem;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.model.modelMedia;

import java.util.List;

/**
 * The grid of the media picker: one tile per photo or video of the phone, the video larger and rounder than the
 * photo. The thumbnail comes from Glide (which also takes an image from a video), the selection colours the card and
 * the badge, and the touch is announced to a {@link PickerSelectionListener}.
 */
public class adapterPicker extends RecyclerView.Adapter<MediaTileHolder> {
    /**
     * The side, in pixels, of the decoded thumbnails: the grid shows them at about a hundred dp.
     */
    private static final int THUMBNAIL_SIZE = 100;
    /**
     * The space around a tile, in dp. UI v2 part 5 (owner, 2026-12-01: « Panneau du bas en verre »): every tile is a
     * square of the same size, a photo as a video, without its name; its badge says its size or its duration.
     */
    private static final int GAP_DP = 3;
    /**
     * The two tile types.
     */
    private static final int IMG = 0, VID = 1;

    @NonNull
    private final List<PickerItem> list;
    @NonNull
    private final PickerSelectionListener listener;

    /**
     * @param items    the media already offered; the list is the adapter's own, {@link #add} completes it
     * @param listener receives the touch of a tile
     */
    public adapterPicker(@NonNull List<PickerItem> items, @NonNull PickerSelectionListener listener) {
        this.list = items;
        this.listener = listener;
    }

    /**
     * Adds media at the end of the grid.
     */
    public void add(@NonNull List<PickerItem> items) {
        final int start = this.list.size();
        this.list.addAll(items);
        notifyItemRangeInserted(start, items.size());
    }

    /**
     * The media at this place, or {@code null} outside the grid.
     */
    @Nullable
    public PickerItem getItem(int position) {
        return position >= 0 && position < list.size() ? list.get(position) : null;
    }

    @NonNull
    @Override
    public MediaTileHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType != IMG && viewType != VID) throw new IllegalStateException("type de ligne inconnu : " + viewType);
        final float density = parent.getResources().getDisplayMetrics().density;
        final int gap = Math.round(GAP_DP * density);
        final int side = squareSide(parent) - 2 * gap;
        final MediaTileHolder holder = new MediaTileHolder(parent).badged();
        final ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) holder.itemView.getLayoutParams();
        params.width = side;
        params.height = side;
        params.setMargins(gap, gap, gap, gap);
        return holder;
    }

    /**
     * The side of a cell of the grid, in pixels: its width shared by its columns (the selector chooses them by the
     * width); a grid not measured yet gives the side of 95 dp, as the selector counts its columns.
     */
    static int squareSide(@NonNull ViewGroup parent) {
        final float density = parent.getResources().getDisplayMetrics().density;
        int columns = 0;
        if (parent instanceof RecyclerView grid
                && grid.getLayoutManager() instanceof androidx.recyclerview.widget.GridLayoutManager layout) {
            columns = layout.getSpanCount();
        }
        final int width = parent.getWidth() - parent.getPaddingLeft() - parent.getPaddingRight();
        if (columns <= 0 || width <= 0) return Math.round(95 * density);
        return width / columns;
    }

    /**
     * Videos have their own tile, larger than the photos'.
     */
    @Override
    public int getItemViewType(int position) {
        final PickerItem item = getItem(position);
        return item != null && item.getMedia().getMediaType() == enumRefMedia.simpleVideo ? VID : IMG;
    }

    @Override
    public void onBindViewHolder(@NonNull MediaTileHolder holder, int position) {
        final PickerItem item = getItem(position);
        if (item == null) return;
        bindTile(holder, item);
    }

    @Override
    public void onViewRecycled(@NonNull MediaTileHolder holder) {
        super.onViewRecycled(holder);
        // the bitmap is given back: the recycled tile does not show another's thumbnail
        holder.clearThumbnail();
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    /**
     * Binds the tile of a photo or a video: its thumbnail (Glide takes an image from the video), its name, its size
     * or duration as a badge, and the colour of its selection.
     */
    private void bindTile(@NonNull MediaTileHolder holder, @NonNull PickerItem pickerItem) {
        final modelMedia item = pickerItem.getMedia();
        holder.showLocalThumbnail(item.getPath(), THUMBNAIL_SIZE, R.drawable.bug_t8_black_192x192);

        // the position is read at the click: the grid may have changed since the binding
        holder.setOnTileClick(v -> {
            final int position = holder.getBindingAdapterPosition();
            if (position != RecyclerView.NO_POSITION)
                listener.onMediaClicked(item, position, holder.tile(), holder.badge());
        });
        holder.thumb().setContentDescription(item.getName());
        holder.setBadge(badge(holder.itemView.getResources(), item));
        holder.showChosen(pickerItem.isSelected());
    }

    /**
     * The badge of a tile: the size of a photo in MB, the duration of a video in minutes (as the selector reads them,
     * fonctionUser.readImage / readVideo).
     */
    @NonNull
    static String badge(@NonNull android.content.res.Resources resources, @NonNull modelMedia item) {
        final long value = item.getSize() != null ? item.getSize() : 0L;
        return resources.getString(item.getMediaType() == enumRefMedia.simpleVideo ? R.string.picker_badge_minutes
                : R.string.picker_badge_size, value);
    }
}
