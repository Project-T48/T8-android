package com.project_t48.t8.adapter;

import android.content.Context;
import android.graphics.Color;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.project_t48.t8.R;
import com.projectt48.T6.enums.enumRefMedia;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.model.modelMedia;


import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * The type Adapter picker.
 */
public class adapterPicker extends RecyclerView.Adapter {
    /**
     * Le côté, en pixels, des vignettes décodées : la grille les montre à une centaine de dp.
     */
    private static final int THUMBNAIL_SIZE = 100;
    /**
     * The List.
     */
    private final List<selected> list;
    /**
     * The Img.
     */
    private static final int IMG = 0, /**
     * The Vid.
     */
    VID = 1;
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
        this.listener = listener;
    }

    /**
     * Add.
     *
     * @param item the item
     */
    public void add(@NonNull ArrayList<selected> item) {
        final int start = this.list.size();
        this.list.addAll(item);
        notifyItemRangeInserted(start, item.size());
    }

    /**
     * Gets item.
     *
     * @param position the position
     * @return the item
     */
    @Nullable
    public selected getItem(int position) {
        if (list != null && position >= 0 && position < list.size()) {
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
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view;
        switch (viewType) {
            case IMG:
                view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_photo_picker, parent, false);
                return new adapterPicker.Image(view, listener);
            case VID:
                view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_video_picker, parent, false);
                return new adapterPicker.Video(view, listener);

            default:
                throw new IllegalStateException("type de ligne inconnu : " + viewType);
        }

    }

    /**
     * Les vidéos ont leur propre ligne : sans ce type, toutes les lignes étaient créées pour une image.
     *
     * @param position the position
     * @return the item view type
     */
    @Override
    public int getItemViewType(int position) {
        final selected item = getItem(position);
        return item != null && item.getMediaSelectedBrut() != null
                && item.getMediaSelectedBrut().getMediaType() == enumRefMedia.simpleVideo ? VID : IMG;
    }

    /**
     * On bind view holder.
     *
     * @param holder   the holder
     * @param position the position
     */
    public void onBindViewHolder(@NonNull final RecyclerView.ViewHolder holder, int position) {
        final selected selected = getItem(position);
        if (selected == null || selected.getMediaSelectedBrut() == null) return;
        if (holder instanceof Image) {
            ((Image) holder).ViewImage(activityContext, selected);
        } else if (holder instanceof Video) {
            ((Video) holder).ViewVideo(activityContext, selected);
        }
    }

    /**
     * Gets item count.
     *
     * @return the item count
     */
    public int getItemCount() {
        return list != null ? list.size() : 0;
    }

    /**
     * Colore la carte et la taille selon que la ligne est choisie ou non.
     */
    private static void applySelection(@NonNull CardView cardView, @NonNull TextView size, boolean selected) {
        fonctionUserPreferences.ApplyThemeForCardView(cardView, selected ? R.color.color_Red_Light : R.color.color_Blue_Grey_var_3);
        fonctionUserPreferences.ApplyThemeForView(size, selected ? R.color.color_light_Blue : R.color.color_Blue_Grey_var_3);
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
            this.listener = listener;
        }

        /**
         * View image.
         *
         * @param context  the context
         * @param selected the selected
         */
        private void ViewImage(@NonNull Context context, @NonNull selected selected) {
            final modelMedia item = selected.getMediaSelectedBrut();
            if (selected.getBitmap() == null) selected.setBitmap(item.getPath());
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            // Glide annule le chargement d'une vue réutilisée : la vignette d'une autre ligne ne s'y pose plus
            Glide.with(image).load(selected.getBitmap())
                    .override(THUMBNAIL_SIZE, THUMBNAIL_SIZE)
                    .centerCrop()
                    .error(R.drawable.bug_t8_black_192x192)
                    .into(image);

            // la position se lit au clic : la grille a pu changer depuis la liaison
            cardView.setOnClickListener(v -> {
                final int position = getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION)
                    listener.interfacePickerPhoto(item, position, cardView, size);
            });
            descriptif.setText(item.getName());
            size.setTextColor(ContextCompat.getColor(context, R.color.color_White));
            size.setText(String.valueOf(item.getSize()));
            applySelection(cardView, size, selected.isSelected());
            selected.setAnimation(false);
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
         * La vignette de la vidéo : une image fixe, sans lecteur ni décodeur matériel par ligne.
         */
        private final ImageView video;
        /**
         * The Listener.
         */
        private final InterfacePicker listener;
        /**
         * The Card view.
         */
        protected CardView cardView;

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
            this.listener = listener;
        }

        /**
         * View video.
         *
         * @param context  the context
         * @param selected the selected
         */
        private void ViewVideo(@NonNull Context context, @NonNull selected selected) {
            final modelMedia item = selected.getMediaSelectedBrut();
            final String path = item.getPath();
            if (selected.getUri() == null && path != null) {
                selected.setUri(Uri.parse(path));
            }

            // un chemin de fichier n'est pas une Uri pour Glide : il est donné comme fichier
            final Object source = path != null && path.startsWith("/") ? new File(path) : selected.getUri();
            Glide.with(video).load(source)
                    .override(THUMBNAIL_SIZE, THUMBNAIL_SIZE)
                    .centerCrop()
                    .error(R.drawable.bug_t8_black_192x192)
                    .into(video);

            cardView.setOnClickListener(v -> {
                final int position = getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION)
                    listener.interfacePickerPhoto(item, position, cardView, size);
            });
            descriptif.setText(item.getName());
            size.setTextColor(ContextCompat.getColor(context, R.color.color_White));
            size.setText(String.valueOf(item.getSize()));
            applySelection(cardView, size, selected.isSelected());
            selected.setAnimation(false);
        }

    }
}
