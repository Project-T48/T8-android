package com.project_t48.t8.adapter;

import com.projectt48.T6.model.modelMessageGroup;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.recyclerview.widget.RecyclerView;

import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.common.MediaItem;
import androidx.media3.ui.PlayerView;
import com.project_t48.t8.R;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionRounted;
import com.project_t48.t8.model.modelMediaContentRead;

import java.util.ArrayList;

/**
 * The type Adapter internal item message.
 */
public class adapterInternalItemMessage extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    /**
     * The Type image.
     */
    public static final int TYPE_IMAGE = 3;
    /**
     * The Type video.
     */
    public static final int TYPE_VIDEO = 5;
    /**
     * The constant inflaterContentMedia.
     */
    private static inflaterContentMedia inflaterContentMedia;
    /**
     * The Model message group.
     */
    private final com.projectt48.T6.model.modelMessageGroup modelMessageGroup;
    /**
     * The Context.
     */
    private final Context context;
/**
 * The Adapter message group.
 */
    /**
     * The Items list.
     */
    private final ArrayList<modelMediaContentRead> itemsList = new ArrayList<>();

    /**
     * Instantiates a new Adapter internal item message.
     *
     * @param context              the context
     * @param modelMessageGroup    the model message group
     * @param inflaterContentMedia the inflater content media
     */
    public adapterInternalItemMessage(Context context, com.projectt48.T6.model.modelMessageGroup modelMessageGroup,
                                      inflaterContentMedia inflaterContentMedia) {
        this.modelMessageGroup = modelMessageGroup;
        this.context = context;
        adapterInternalItemMessage.inflaterContentMedia = inflaterContentMedia;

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
        View view;

        if (viewType == TYPE_VIDEO) {
            view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_list_video_text, parent,
                    false);
            return new itemVideo(view);
        }
        view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_list_image_text, parent, false);
        return new itemImage(view);

    }

    /**
     * Gets item view type.
     *
     * @param position the position
     * @return the item view type
     */
    public int getItemViewType(int position) {
        if (itemsList.get(position) != null) {
            return itemsList.get(position).getType();
        } else return -1;
    }

    /**
     * On bind view holder.
     *
     * @param holder   the holder
     * @param position the position
     */
    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        modelMediaContentRead mediaContentRead = itemsList.get(position);
        if (itemsList.get(position) != null) {
            switch (getItemViewType(position)) {
                case TYPE_IMAGE:
                    ((itemImage) holder).item(mediaContentRead);
                    break;
                case TYPE_VIDEO:
                    ((itemVideo) holder).item(mediaContentRead);
                default:
                    break;
            }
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

    // le lecteur d'une vidéo (décodeur matériel et fils de lecture) n'existe que tant que sa ligne est
    // à l'écran : créé à l'attache, libéré au détachement ou au recyclage
    @Override
    public void onViewAttachedToWindow(@NonNull RecyclerView.ViewHolder holder) {
        super.onViewAttachedToWindow(holder);
        if (holder instanceof itemVideo) ((itemVideo) holder).startPlayer();
    }

    @Override
    public void onViewDetachedFromWindow(@NonNull RecyclerView.ViewHolder holder) {
        super.onViewDetachedFromWindow(holder);
        if (holder instanceof itemVideo) ((itemVideo) holder).releasePlayer();
    }

    @Override
    public void onViewRecycled(@NonNull RecyclerView.ViewHolder holder) {
        super.onViewRecycled(holder);
        if (holder instanceof itemVideo) ((itemVideo) holder).releasePlayer();
    }

    /**
     * The interface Inflater content media.
     */
    public interface inflaterContentMedia {
        /**
         * Interface inflater content media.
         *
         * @param mediaContentRead the media content read
         * @param parent           the parent
         */
        void InterfaceInflaterContentMedia(modelMediaContentRead mediaContentRead, View parent);
    }

    /**
     * The type Item image.
     */
    class itemImage extends RecyclerView.ViewHolder {
        /**
         * The Tv title.
         */
        TextView tvTitle;
        /**
         * The Item image.
         */
        ImageView itemImage;
        /**
         * The View.
         */
        View view;
        /**
         * The Time layout.
         */
        ConstraintLayout timeLayout;

        /**
         * Instantiates a new Item image.
         *
         * @param view the view
         */
        itemImage(@NonNull View view) {
            super(view);
            this.tvTitle = view.findViewById(R.id.title_id);
            this.itemImage = view.findViewById(R.id.img_id);
            this.view = view;
            this.timeLayout = view.findViewById(R.id.timerLayout);
        }

        /**
         * Item.
         *
         * @param item the item
         */
        private void item(@NonNull modelMediaContentRead item) {
            if (getItemCount() > 1) {
                int width = Resources.getSystem().getDisplayMetrics().widthPixels;
                int margin = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 50, context.getResources().getDisplayMetrics());
                width = width - margin;
                view.setLayoutParams(new LinearLayout.LayoutParams(width, ViewGroup.LayoutParams.MATCH_PARENT));
            }
            tvTitle.setText(item.getDesc());
            timeLayout.setVisibility(View.GONE);

            int index = item.getUrl().lastIndexOf("/");
            String fileName = item.getUrl().substring(index + 1);

            new Thread(() -> {
                if (item.getBitmapForMessage() != null) {
                    fonctionCallHandlerSecure.runOnUiThread(() -> itemImage.setImageBitmap(item.getBitmapForMessage()));
                } else {
                    BitmapFactory.Options options = new BitmapFactory.Options();
                    options.inPreferredConfig = Bitmap.Config.RGB_565;
                    final Bitmap saved = item.getBitmapSave(fileName, modelMessageGroup.getIdGroup());
                    Bitmap bitmap = saved != null
                            ? BitmapFactory.decodeStream(fonctionRounted.bitmap2InputStream(saved, 50), null, options)
                            : null;
                    if (bitmap != null) {
                        fonctionCallHandlerSecure.runOnUiThread(() -> itemImage.setImageBitmap(bitmap));
                    }
                }
                view.setOnClickListener(v -> inflaterContentMedia.InterfaceInflaterContentMedia(item, view));

            }).start();
        }

    }

    /**
     * The type Item video.
     */
    class itemVideo extends RecyclerView.ViewHolder {
        /**
         * The Item view.
         */
        @NonNull
        private final View itemView;
        /**
         * The Message.
         */
        TextView Message;
        /**
         * The Player view.
         */
        PlayerView playerView;
        /**
         * La source de la ligne affichée, lue par le lecteur quand la ligne est attachée.
         */
        @Nullable
        private Uri source;
        /**
         * Le lecteur de la ligne, présent seulement tant qu'elle est à l'écran.
         */
        @Nullable
        private ExoPlayer player;

        /**
         * Instantiates a new Item video.
         *
         * @param itemView the item view
         */
        itemVideo(@NonNull View itemView) {
            super(itemView);
            Message = itemView.findViewById(R.id.title_id);
            playerView = itemView.findViewById(R.id.img_id);
            this.itemView = itemView;
        }

        /**
         * Item.
         *
         * @param item the item
         */
        private void item(@Nullable modelMediaContentRead item) {

            if (item != null) {
                if (getItemCount() > 1) {
                    int width = Resources.getSystem().getDisplayMetrics().widthPixels;
                    int margin = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 50, context.getResources().getDisplayMetrics());
                    width = width - margin;
                    itemView.setLayoutParams(new LinearLayout.LayoutParams(width, ViewGroup.LayoutParams.MATCH_PARENT));
                }

                if (!item.isDownload())
                    item.setDownload(true);
                releasePlayer();
                source = Uri.parse(context.getResources().getString(R.string.url_first_contact) + item.getUrl());
                // la ligne déjà à l'écran n'attend pas un nouvel attachement
                if (itemView.isAttachedToWindow()) startPlayer();
            }
        }

        private void startPlayer() {
            if (source == null || player != null) return;
            player = new ExoPlayer.Builder(context).build();
            player.setMediaItem(MediaItem.fromUri(source));
            player.prepare();

            playerView.setPlayer(player);
            player.setPlayWhenReady(false);
            player.seekTo(0, 0);
        }

        private void releasePlayer() {
            if (player == null) return;
            playerView.setPlayer(null);
            player.release();
            player = null;
        }
    }

}
