package com.project_t48.t8.adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.model.modelMedia;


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
     * La tuile d'une photo et celle d'une vidéo : leur taille en dp, dont la ligne du nom sous la
     * vignette. La vidéo est plus grande et plus arrondie.
     */
    private static final int PHOTO_WIDTH_DP = 95, PHOTO_HEIGHT_DP = 125, PHOTO_TITLE_DP = 30;
    private static final int VIDEO_WIDTH_DP = 125, VIDEO_HEIGHT_DP = 175, VIDEO_TITLE_DP = 50,
            VIDEO_RADIUS_DP = 25;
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
        switch (viewType) {
            case IMG:
                return new MediaTileHolder(parent).size(PHOTO_WIDTH_DP, PHOTO_HEIGHT_DP)
                        .titled(PHOTO_TITLE_DP).badged();
            case VID:
                return new MediaTileHolder(parent).size(VIDEO_WIDTH_DP, VIDEO_HEIGHT_DP)
                        .corners(VIDEO_RADIUS_DP, 0, false).titled(VIDEO_TITLE_DP).badged();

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
        bindTile((MediaTileHolder) holder, selected);
    }

    @Override
    public void onViewRecycled(@NonNull RecyclerView.ViewHolder holder) {
        super.onViewRecycled(holder);
        // le bitmap est rendu : la tuile recyclée ne montre pas la vignette d'une autre
        ((MediaTileHolder) holder).clearThumbnail();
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
     * Lie la tuile d'une photo ou d'une vidéo : sa vignette (Glide tire une image de la vidéo), son nom,
     * sa taille ou sa durée en badge, et la couleur de sa sélection.
     */
    private void bindTile(@NonNull MediaTileHolder holder, @NonNull selected selected) {
        final modelMedia item = selected.getMediaSelectedBrut();
        holder.showLocalThumbnail(item.getPath(), THUMBNAIL_SIZE, R.drawable.bug_t8_black_192x192);

        // la position se lit au clic : la grille a pu changer depuis la liaison
        holder.setOnTileClick(v -> {
            final int position = holder.getBindingAdapterPosition();
            if (position != RecyclerView.NO_POSITION)
                listener.interfacePickerPhoto(item, position, holder.tile(), holder.badge());
        });
        holder.setTitle(item.getName());
        holder.setBadge(String.valueOf(item.getSize()));
        applySelection(holder.tile(), holder.badge(), selected.isSelected());
        selected.setAnimation(false);
    }

    /**
     * Colore la carte et la taille selon que la ligne est choisie ou non : une seule couleur par vue et par
     * liaison (AD-216). Ces couleurs sont les mêmes en clair et en sombre, le thème n'y a rien à dire ; un
     * état activé et un sélecteur ne conviennent pas ici, car activer la carte activerait aussi ses vues, et
     * le layout de la tuile sert à deux autres listes qui n'ont pas de sélection.
     */
    private static void applySelection(@NonNull CardView cardView, @NonNull TextView size, boolean selected) {
        final Context context = cardView.getContext();
        cardView.setCardBackgroundColor(ContextCompat.getColor(context, selected ? R.color.color_Red_Light : R.color.color_Blue_Grey_var_3));
        size.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(context, selected ? R.color.color_light_Blue : R.color.color_Blue_Grey_var_3)));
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
}
