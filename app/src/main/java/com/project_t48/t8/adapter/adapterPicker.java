package com.project_t48.t8.adapter;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.common.MediaItem;
import androidx.media3.ui.PlayerView;
import com.project_t48.t8.R;
import com.projectt48.T6.enums.enumRefMedia;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionDecodeBitmap;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.model.modelMedia;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * The type Adapter picker.
 */
public class adapterPicker extends RecyclerView.Adapter {
    /**
     * The List.
     */
    private final List<selected> list;
    /**
     * The Img.
     */
    private final int IMG = 0, /**
     * The Vid.
     */
    VID = 1;
    /**
     * The View.
     */
    private final RecyclerView view;
    /**
     * The Activity context.
     */
    private final Context activityContext;
    /**
     * The Listener.
     */
    protected InterfacePicker listener;

    /**
     * Instantiates a new Adapter picker.
     *
     * @param activityContext the activity context
     * @param group_modelList the group model list
     * @param view            the view
     * @param listener        the listener
     */
    public adapterPicker(Context activityContext, ArrayList<selected> group_modelList,
                         RecyclerView view, InterfacePicker listener) {
        this.activityContext = activityContext;
        this.list = group_modelList;
        this.view = view;
        this.listener = listener;
    }

    /**
     * Add.
     *
     * @param item the item
     */
    public void add(@NonNull ArrayList<selected> item) {
        this.list.addAll(item);
        view.post(this::notifyDataSetChanged);
        notifyDataSetChanged();
    }

    /**
     * Gets item.
     *
     * @param position the position
     * @return the item
     */
    @Nullable
    public selected getItem(int position) {
        if (list != null && list.size() > 0) {
            return list.get(position);
        }
        return null;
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
        View view;
        Log.e("Tag", " " + viewType);
        switch (viewType) {
            case IMG:
                view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_photo_picker, parent, false);
                return new adapterPicker.Image(view, listener);
            case VID:
                view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_video_picker, parent, false);
                return new adapterPicker.Video(view, listener);

            default:
                return null;
        }

    }

/**
 * Gets item view type.
 *
 * @param position the position
 * @return the item view type
 */

    /**
     * On bind view holder.
     *
     * @param holder   the holder
     * @param position the position
     */
    public void onBindViewHolder(@NotNull final RecyclerView.ViewHolder holder, int position) {
        if (getItem(position) != null) {
            final selected selected = list.get(position);
            if (selected.getMediaSelectedBrut().getMediaType() == enumRefMedia.simpleImage) {
                ((Image) holder).ViewImage(activityContext, selected, position);
            } else if (selected.getMediaSelectedBrut().getMediaType() == enumRefMedia.simpleVideo) {
                ((Video) holder).ViewVideo(activityContext, selected, position); //si le corps comtient des mediaContent
            }
        }
    }

    /**
     * Gets item count.
     *
     * @return the item count
     */
    public int getItemCount() {
        if (list != null && list.size() > 0) {
            return list.size();
        } else {
            return 1;
        }
    }

    /**
     * The interface Interface picker.
     */
    public interface InterfacePicker {
        /**
         * Interface picker photo.
         *
         * @param item     the item
         * @param position the position
         * @param cardView the card view
         * @param size     the size
         */
        void interfacePickerPhoto(modelMedia item, int position, CardView cardView, TextView size);
    }

    /**
     * The type Selected.
     */
    public static class selected {
        boolean selected;
        /**
         * The Animation.
         */
        boolean animation;
        Uri uri;
        /**
         * The Selected.
         */
        private modelMedia mediaSelectedBrut;
        private String urlBitmap, idItem;

        public modelMedia getMediaSelectedBrut() {
            return mediaSelectedBrut;
        }

        public void setMediaSelectedBrut(modelMedia mediaSelectedBrut) {
            this.mediaSelectedBrut = mediaSelectedBrut;
        }

        /**
         * Gets uri.
         *
         * @return the uri
         */
        public Uri getUri() {
            return uri;
        }

        /**
         * Sets uri.
         *
         * @param uri the uri
         */
        public void setUri(Uri uri) {
            this.uri = uri;
        }

        /**
         * Gets bitmap.
         *
         * @return the bitmap
         */
        public String getBitmap() {
            return urlBitmap;
        }

        public void setBitmap(String urlBitmap) {
            this.urlBitmap = urlBitmap;
        }

        public boolean isAnimation() {
            return animation;
        }

        /**
         * Sets animation.
         *
         * @param animation the animation
         */
        public void setAnimation(boolean animation) {
            this.animation = animation;
        }

        /**
         * Is selected boolean.
         *
         * @return the boolean
         */
        public boolean isSelected() {
            return selected;
        }

        /**
         * Sets selected.
         *
         * @param selected the selected
         */
        public void setSelected(boolean selected) {
            this.selected = selected;
        }

        public String getIdItem() {
            return idItem;
        }

        public void setIdItem(String idItem) {
            this.idItem = idItem;
        }
    }

    /**
     * The type Image.
     */
    static class Image extends RecyclerView.ViewHolder {

        /**
         * The Descriptif.
         */
        private final TextView descriptif;
        /**
         * The Size.
         */
        private final TextView size;
        /**
         * The Item view.
         */
        @NonNull
        private final View itemView;
        /**
         * The Image.
         */
        private final ImageView image;
        /**
         * The Listener.
         */
        private final InterfacePicker listener;
        /**
         * The Card view.
         */
        protected CardView cardView;
        /**
         * The Date.
         */
        private TextView date;

        /**
         * Instantiates a new Image.
         *
         * @param itemView the item view
         * @param listener the listener
         */
        Image(@NonNull View itemView, InterfacePicker listener) {
            super(itemView);
            cardView = itemView.findViewById(R.id.cardview_id);
            image = itemView.findViewById(R.id.img_id);
            descriptif = itemView.findViewById(R.id.title_id);
            size = itemView.findViewById(R.id.Size_img);
            this.itemView = itemView;
            this.listener = listener;
        }

        /**
         * View image.
         *
         * @param context  the context
         * @param selected the selected
         * @param position the position
         */
        private void ViewImage(@NonNull Context context, @NonNull selected selected, int position) {
            modelMedia item = selected.getMediaSelectedBrut();
            if (selected.getBitmap() == null) {
                new Thread(() -> new fonctionDecodeBitmap(context).loadBitmapForPicker(item.getPath(), image, selected)).start();
            } else {
                new Thread(() -> {
                    Bitmap bitmap = fonctionDecodeBitmap.decodeSampledBitmapFromResource(selected.getBitmap(), 100,
                            100);
                    fonctionCallHandlerSecure.runOnUiThread(() -> image.setImageBitmap(bitmap));
                }).start();
            }
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            fonctionUserPreferences.ApplyThemeForCardView(cardView, R.color.color_Blue_Grey_var_3);

            cardView.setOnClickListener(v -> listener.interfacePickerPhoto(item, position, cardView, size));
            descriptif.setText(item.getName());
            fonctionUserPreferences.ApplyThemeForView(size, Color.TRANSPARENT);
            size.setTextColor(context.getResources().getColor(R.color.color_White));
            size.setText(item.getSize().toString());
            if (selected.isSelected()) {
                fonctionUserPreferences.ApplyThemeForCardView(cardView, R.color.color_Red_Light);
                fonctionUserPreferences.ApplyThemeForView(size, R.color.color_light_Blue);
            } else {
                fonctionUserPreferences.ApplyThemeForCardView(cardView, R.color.color_Blue_Grey_var_3);
                fonctionUserPreferences.ApplyThemeForView(size, R.color.color_Blue_Grey_var_3);
            }
            if (selected.isAnimation()) {
                itemView.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
                    @Override
                    public void onLayoutChange(@NonNull View view, int i, int i1, int i2, int i3, int i4, int i5, int i6, int i7) {
                        view.removeOnLayoutChangeListener(this);
                    }
                });
                selected.setAnimation(false);
            }
        }

    }

    /**
     * The type Video.
     */
    static class Video extends RecyclerView.ViewHolder {

        /**
         * The Descriptif.
         */
        private final TextView descriptif;
        /**
         * The Size.
         */
        private final TextView size;
        /**
         * The Item view.
         */
        @NonNull
        private final View itemView;
        /**
         * The Video.
         */
        private final PlayerView video;
        /**
         * The Listener.
         */
        private final InterfacePicker listener;
        /**
         * The Card view.
         */
        protected CardView cardView;
        /**
         * The Date.
         */
        private TextView date;

        /**
         * Instantiates a new Video.
         *
         * @param itemView the item view
         * @param listener the listener
         */
        Video(@NonNull View itemView, InterfacePicker listener) {
            super(itemView);
            cardView = itemView.findViewById(R.id.cardview_video_picker_id);
            video = itemView.findViewById(R.id.video_id);
            descriptif = itemView.findViewById(R.id.title_video_picker_id);
            size = itemView.findViewById(R.id.Size_video_picker);
            this.itemView = itemView;
            this.listener = listener;
        }

        /**
         * View video.
         *
         * @param context  the context
         * @param selected the selected
         * @param position the position
         */
        private void ViewVideo(@NonNull Context context, @NonNull selected selected, int position) {
            modelMedia item = selected.getMediaSelectedBrut();
            if (selected.getUri() == null) {
                selected.setUri(Uri.parse(item.getPath()));
            }

            ExoPlayer player = new ExoPlayer.Builder(context).build();
            video.setPlayer(player);
            player.setPlayWhenReady(false);
            player.seekTo(0, 0);
            player.addMediaItem(MediaItem.fromUri(selected.getUri()));
            player.prepare();

            fonctionUserPreferences.ApplyThemeForCardView(cardView, R.color.color_Blue_Grey_var_3);
            cardView.setOnClickListener(v -> listener.interfacePickerPhoto(item, position, cardView, size));
            descriptif.setText(item.getName());
            fonctionUserPreferences.ApplyThemeForView(size, Color.TRANSPARENT);
            size.setTextColor(context.getResources().getColor(R.color.color_White));
            size.setText(String.valueOf(item.getSize()));
            if (selected.isSelected()) {
                fonctionUserPreferences.ApplyThemeForCardView(cardView, R.color.color_Red_Light);
                fonctionUserPreferences.ApplyThemeForView(size, R.color.color_light_Blue);
            } else {
                fonctionUserPreferences.ApplyThemeForCardView(cardView, R.color.color_Blue_Grey_var_3);
                fonctionUserPreferences.ApplyThemeForView(size, R.color.color_Blue_Grey_var_3);
            }
            if (selected.isAnimation()) {
                itemView.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
                    @Override
                    public void onLayoutChange(@NonNull View view, int i, int i1, int i2, int i3, int i4, int i5, int i6, int i7) {
                        view.removeOnLayoutChangeListener(this);
                    }
                });
                selected.setAnimation(false);
            }
        }

    }
}
