package com.project_t48.t8.adapter;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewStub;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.RequestBuilder;
import com.project_t48.t8.R;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.fonction.Views;
import com.project_t48.t8.fonction.fonctionCommonDownloadBitmap;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.media.MediaImage;

import java.io.File;

/**
 * The tile of a media: a thumbnail, an optional badge (an image's size, a video's duration) and an optional name
 * under the thumbnail. The media picker, the media of a message and the attachments being written each drew their
 * own, with their layout and their thumbnail code; the tile is now written once.
 *
 * <p>Each list sets its tile up at creation, through the chaining methods ({@link #size}, {@link #corners}, {@link
 * #titled}, {@link #badged}): the card's size and its corners belong to the screen that uses it. UI v2 part 5: the
 * card is a frame of glass ({@link Look#frame}), without shadow, the media clipped inside it to the same curve; a
 * chosen tile of the gallery is bordered by the ambiance ({@link #showChosen}). On binding, it gives the thumbnail,
 * the badge, the name and the click; on recycling, {@link #clearThumbnail()} gives the bitmap back.
 */
public class MediaTileHolder extends RecyclerView.ViewHolder {

    @NonNull
    private final ViewGroup tile;
    /** What the frame holds (the media, its badge, its name), clipped to the frame's inner curve. */
    @NonNull
    private final View frame;
    /** The radius of the frame, in pixels: the micro-card's until {@link #corners} says otherwise. */
    private int radiusPx;
    /** The glass shown around the media, in pixels: none until {@link #corners} asks for a frame. */
    private int insetPx;
    private boolean chosen;
    @NonNull
    private final ImageView thumb;
    @NonNull
    private final TextView badge;
    @NonNull
    private final TextView title;
    @NonNull
    private final ProgressBar progress;

    public MediaTileHolder(@NonNull ViewGroup parent) {
        super(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_media_tile, parent, false));
        tile = itemView.findViewById(R.id.media_tile);
        frame = itemView.findViewById(R.id.media_frame);
        radiusPx = itemView.getResources().getDimensionPixelSize(R.dimen.v2_radius_micro);
        thumb = itemView.findViewById(R.id.media_thumb);
        badge = itemView.findViewById(R.id.media_badge);
        title = itemView.findViewById(R.id.media_title);
        progress = itemView.findViewById(R.id.media_progress);
        dressFrame();
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(
                Look.of(itemView.getContext()).ambiance().accent()));
    }

    /**
     * Lays the frame: its glass (chosen or not), answering the touch, and the media clipped to the inner curve.
     */
    private void dressFrame() {
        final Look look = Look.of(itemView.getContext());
        tile.setBackground(look.pressable(look.frame(radiusPx, chosen)));
        tile.setClipToOutline(true);
        tile.setPadding(insetPx, insetPx, insetPx, insetPx);
        final int inner = Math.max(0, radiusPx - insetPx);
        frame.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override
            public void getOutline(View view, android.graphics.Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), inner);
            }
        });
        frame.setClipToOutline(true);
    }

    private int px(int dp) {
        return fonctionModificationInterface.convertDpToPx(itemView.getContext(), dp);
    }

    /**
     * The card's size, in dp; {@link ViewGroup.LayoutParams#MATCH_PARENT} and {@link
     * ViewGroup.LayoutParams#WRAP_CONTENT} let the list decide.
     */
    @NonNull
    public MediaTileHolder size(int widthDp, int heightDp) {
        final ViewGroup.LayoutParams params = itemView.getLayoutParams();
        params.width = widthDp > 0 ? px(widthDp) : widthDp;
        params.height = heightDp > 0 ? px(heightDp) : heightDp;
        return this;
    }

    /**
     * The card's corners, in dp. {@code framed} shows the glass around the media (the media of a message: « un
     * encadrement vitré propre » of the boards); without it, the media touches the edge line. There is no shadow any
     * more (v2: clean contours, no halo).
     */
    @NonNull
    public MediaTileHolder corners(int radiusDp, boolean framed) {
        radiusPx = px(radiusDp);
        insetPx = framed ? px(FRAME_DP) : 0;
        dressFrame();
        return this;
    }

    /** The side of the tick of a chosen tile, in dp. */
    private static final int TICK_DP = 12;

    /** The glass shown around a framed media, in dp. */
    private static final int FRAME_DP = 4;

    /**
     * Shows whether the tile is chosen (the gallery): the frame bordered by the ambiance and its badge a chip of the
     * ambiance when it is, the neutral glass otherwise. One look per binding, a recycled tile included.
     */
    public void showChosen(boolean chosen) {
        this.chosen = chosen;
        dressFrame();
        final Look look = Look.of(itemView.getContext());
        badge.setBackground(chosen ? look.chip() : look.micro(true));
        // a tick says the choice too: never the colour alone
        android.graphics.drawable.Drawable tick = null;
        if (chosen) {
            tick = androidx.appcompat.content.res.AppCompatResources.getDrawable(itemView.getContext(), R.drawable.check);
            if (tick != null) {
                tick = tick.mutate();
                tick.setTint(look.color(R.color.v2_text));
                final int side = px(TICK_DP);
                tick.setBounds(0, 0, side, side);
            }
        }
        badge.setCompoundDrawablesRelative(tick, null, null, null);
        badge.setCompoundDrawablePadding(px(2));
    }

    /**
     * Shows the media's name under the thumbnail, on a line of this height.
     */
    @NonNull
    public MediaTileHolder titled(int heightDp) {
        title.getLayoutParams().height = px(heightDp);
        Views.setVisible(title, true);
        return this;
    }

    /**
     * Shows the badge (size or duration) at the top of the thumbnail, in a round micro-card.
     */
    @NonNull
    public MediaTileHolder badged() {
        badge.setBackground(Look.of(itemView.getContext()).micro(true));
        Views.setVisible(badge, true);
        return this;
    }

    /**
     * Shows the ✕ of an attachment not sent yet (part 5, owner 2026-12-01: « Vignettes avec ✕ pour retirer »), a
     * round micro-card in the corner of the frame; {@code onRemove} withdraws the attachment.
     */
    @NonNull
    public MediaTileHolder removable(@NonNull View.OnClickListener onRemove) {
        final android.widget.ImageButton remove = itemView.findViewById(R.id.media_remove);
        final Look look = Look.of(itemView.getContext());
        remove.setBackground(look.pressable(look.micro(true)));
        remove.setImageTintList(android.content.res.ColorStateList.valueOf(look.color(R.color.v2_text)));
        remove.setOnClickListener(onRemove);
        Views.setVisible(remove, true);
        return this;
    }

    /**
     * The tile cannot be touched: an attachment is seen, it has no action (except its ✕).
     */
    @NonNull
    public MediaTileHolder inert() {
        tile.setClickable(false);
        tile.setFocusable(false);
        return this;
    }

    /**
     * Describes the thumbnail to screen readers; without a description it stays silent.
     */
    @NonNull
    public MediaTileHolder describeThumb(@StringRes int description) {
        thumb.setContentDescription(itemView.getContext().getString(description));
        thumb.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        return this;
    }

    /**
     * Describes the whole tile to screen readers (a video plays with one touch on the tile).
     */
    @NonNull
    public MediaTileHolder describeTile(@StringRes int description) {
        tile.setContentDescription(itemView.getContext().getString(description));
        return this;
    }

    /**
     * Makes the tile that of a video to play: the top layer (background, play button, player, state) is inflated, and
     * the thumbnail gives way. The other tiles never inflate it.
     *
     * @return the root of the top layer, where {@code media_player}, {@code media_play} and {@code media_status} are
     */
    @NonNull
    public View inflateVideoLayer() {
        thumb.setVisibility(View.GONE);
        return ((ViewStub) itemView.findViewById(R.id.media_video_stub)).inflate();
    }

    @NonNull
    public View tile() {
        return tile;
    }

    @NonNull
    public ImageView thumb() {
        return thumb;
    }

    @NonNull
    public TextView title() {
        return title;
    }

    @NonNull
    public TextView badge() {
        return badge;
    }

    public void setTitle(@Nullable CharSequence text) {
        title.setText(text);
    }

    public void setBadge(@Nullable CharSequence text) {
        badge.setText(text);
    }

    /**
     * The progress of a sending, in per cent: the bar covers the thumbnail as long as the sending progresses, and
     * disappears when it has not started.
     */
    public void setProgress(int percent) {
        final boolean sending = percent > 0;
        Views.setVisible(progress, sending);
        if (sending) progress.setProgress(percent);
    }

    /**
     * What touching the tile does.
     */
    public void setOnTileClick(@Nullable View.OnClickListener listener) {
        tile.setOnClickListener(listener);
    }

    /**
     * What Glide receives for a media of the phone. A file path is not a Uri for it: it is given as a file; a content
     * address stays a string.
     */
    @Nullable
    static Object localSource(@Nullable String path) {
        return path != null && path.startsWith("/") ? new File(path) : path;
    }

    /**
     * The thumbnail of a media of the phone, a photo or a video (Glide takes an image from it), decoded at the
     * requested side and not at the original's size. Glide cancels the loading of a reused view: another row's
     * thumbnail no longer lands there.
     *
     * @param sizePx the side, in pixels, of the decoding
     * @param error  the image if the media cannot be read, or 0 to keep the background
     */
    public void showLocalThumbnail(@Nullable String path, int sizePx, @DrawableRes int error) {
        RequestBuilder<Drawable> request = Glide.with(thumb).load(localSource(path))
                .override(sizePx, sizePx)
                .centerCrop();
        if (error != 0) request = request.error(error);
        request.into(thumb);
    }

    /**
     * The image of a media of the resource server, which requires the session token: {@link MediaImage} requests it
     * (token and timeouts of {@link fonctionCommonDownloadBitmap}) and requests it again if the network or the
     * session is not ready. Only a media that really cannot be found shows the error image; the thumbnail's
     * background stands in while waiting.
     *
     * @param url the media's path on the resource server, as it is recorded
     */
    public void showRemoteThumbnail(@NonNull Context context, @Nullable String url,
                                    int widthPx, int heightPx) {
        MediaImage.show(thumb, url, widthPx, heightPx);
    }

    /**
     * A touch on a thumbnail that {@link MediaImage} gave up on (the « introuvable » image is shown) starts its
     * reading again rather than opening the preview of a missing media.
     *
     * @return true if the reading was started again, false if the thumbnail had not been given up on (the touch keeps
     *         its usual meaning)
     */
    public boolean retryThumbnail(@NonNull Context context, @Nullable String url, int widthPx, int heightPx) {
        if (!MediaImage.gaveUp(thumb)) return false;
        showRemoteThumbnail(context, url, widthPx, heightPx);
        return true;
    }

    /**
     * The tile gives its thumbnail back: the current request and its retry stop and the bitmap is released, the
     * recycled row does not show another's image.
     */
    public void clearThumbnail() {
        MediaImage.clear(thumb);
        thumb.setImageDrawable(null);
    }
}
