package com.project_t48.t8.chat;

import android.content.Context;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.media.MediaImage;
import com.project_t48.t8.model.modelMediaContentRead;
import com.projectt48.T6.model.modelMessageGroup;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * The wall of a group (HiF FORMATS.md, owner 2026-12-13): the photos and videos of the messages held, newest first, in
 * a grid; a tile touched brings the chat back to its message. A media under a veil or seen once is left out, as it
 * stays covered in the chat. Not in the Vigil.
 */
public final class GroupWall {

    /** One tile: the message it comes from and its media. */
    record Tile(@NonNull String idMessage, @NonNull String url, boolean video) {
    }

    private GroupWall() {
    }

    /**
     * The tiles of these messages, newest first; {@code covered} says which messages keep their media covered for the
     * reader. Pure.
     */
    @NonNull
    static List<Tile> tiles(@NonNull List<modelMessageGroup> messages, @NonNull Predicate<modelMessageGroup> covered) {
        final List<Tile> tiles = new ArrayList<>();
        for (int i = messages.size() - 1; i >= 0; i--) {
            final modelMessageGroup message = messages.get(i);
            if (message == null || message.getIdMessage() == null || covered.test(message)) continue;
            for (modelMediaContentRead media : modelMediaContentRead.of(message)) {
                final boolean image = media.getType() == modelMediaContentRead.TYPE_IMAGE;
                final boolean video = media.getType() == modelMediaContentRead.TYPE_VIDEO;
                if ((image || video) && media.getUrl() != null) {
                    tiles.add(new Tile(message.getIdMessage(), media.getUrl(), video));
                }
            }
        }
        return tiles;
    }

    /** Shows the wall of the messages held for the group; {@code onPick} receives the message of a touched tile. */
    public static void show(@NonNull Context context, @NonNull List<modelMessageGroup> messages, @Nullable String viewer,
                            @NonNull Consumer<String> onPick) {
        final List<Tile> tiles = tiles(messages, message -> FormatViews.cover(context, message,
                viewer != null && viewer.equals(message.getIdUser())) != FormatViews.Cover.NONE);
        final WaveWindow window = WaveWindow.sheet(context).title(R.string.format_wall);
        if (tiles.isEmpty()) {
            window.message(R.string.format_wall_empty);
        } else {
            final RecyclerView grid = new RecyclerView(context);
            grid.setLayoutManager(new GridLayoutManager(context, 3));
            final int side = context.getResources().getDisplayMetrics().widthPixels / 3 - px(context, 12);
            final AlertDialog[] shown = new AlertDialog[1];
            grid.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
                @NonNull
                @Override
                public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                    final FrameLayout cell = new FrameLayout(context);
                    final RecyclerView.LayoutParams params = new RecyclerView.LayoutParams(side, side);
                    params.setMargins(px(context, 2), px(context, 2), px(context, 2), px(context, 2));
                    cell.setLayoutParams(params);
                    final ImageView image = new ImageView(context);
                    image.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    image.setBackground(Look.of(context).card(false));
                    cell.addView(image, new FrameLayout.LayoutParams(side, side));
                    final TextView play = new TextView(context);
                    play.setText("▶");
                    play.setTextAppearance(R.style.TextAppearance_T8_V2_Title);
                    cell.addView(play, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT,
                            FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
                    return new RecyclerView.ViewHolder(cell) {
                    };
                }

                @Override
                public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
                    final Tile tile = tiles.get(position);
                    final FrameLayout cell = (FrameLayout) holder.itemView;
                    final ImageView image = (ImageView) cell.getChildAt(0);
                    cell.getChildAt(1).setVisibility(tile.video() ? android.view.View.VISIBLE : android.view.View.GONE);
                    // a video has no thumbnail from a remote address (adapterInternalItemMessage): its tile and ▶
                    if (tile.video()) {
                        MediaImage.clear(image);
                        image.setImageDrawable(null);
                    } else {
                        MediaImage.show(image, tile.url(), side, side);
                    }
                    cell.setOnClickListener(view -> {
                        if (shown[0] != null) shown[0].dismiss();
                        onPick.accept(tile.idMessage());
                    });
                }

                @Override
                public int getItemCount() {
                    return tiles.size();
                }
            });
            grid.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    Math.min(context.getResources().getDisplayMetrics().heightPixels * 3 / 5,
                            ((tiles.size() + 2) / 3) * (side + px(context, 4)))));
            window.content(grid);
            window.action(R.string.complex_content_close, WaveWindow.Kind.NEUTRAL, null);
            shown[0] = window.show("mur du groupe");
            return;
        }
        window.action(R.string.complex_content_close, WaveWindow.Kind.NEUTRAL, null);
        window.show("mur du groupe : vide");
    }

    private static int px(@NonNull Context context, int dp) {
        return Math.round(dp * context.getResources().getDisplayMetrics().density);
    }
}
