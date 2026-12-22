package com.project_t48.t8.adapter;

import android.widget.TextView;

import androidx.annotation.NonNull;
import android.view.View;

import com.projectt48.T6.model.modelMedia;

/**
 * What the media picker announces when a tile is touched: the media, its place in the grid, and the two views the
 * selection colours (the card and the size or duration badge).
 */
public interface PickerSelectionListener {

    /**
     * A tile of the picker has just been touched.
     *
     * @param item     the tile's media
     * @param position its place in the grid at the time of the touch
     * @param tile     the tile's card
     * @param badge    the size or duration badge
     */
    void onMediaClicked(@NonNull modelMedia item, int position, @NonNull View tile, @NonNull TextView badge);
}
