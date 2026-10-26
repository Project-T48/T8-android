package com.project_t48.t8.adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.model.PickerItem;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.model.modelMedia;

import java.util.List;

/**
 * La grille du sélecteur de médias : une tuile par photo ou vidéo du téléphone, la vidéo plus grande et plus
 * arrondie que la photo. La vignette vient de Glide (qui tire aussi une image d'une vidéo), la sélection
 * colore la carte et le badge, et le toucher est annoncé à un {@link PickerSelectionListener}.
 */
public class adapterPicker extends RecyclerView.Adapter<MediaTileHolder> {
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
     * Les deux types de tuile.
     */
    private static final int IMG = 0, VID = 1;

    @NonNull
    private final List<PickerItem> list;
    @NonNull
    private final PickerSelectionListener listener;

    /**
     * @param items    les médias déjà proposés ; la liste est celle de l'adaptateur, {@link #add} la complète
     * @param listener reçoit le toucher d'une tuile
     */
    public adapterPicker(@NonNull List<PickerItem> items, @NonNull PickerSelectionListener listener) {
        this.list = items;
        this.listener = listener;
    }

    /**
     * Ajoute des médias à la fin de la grille.
     */
    public void add(@NonNull List<PickerItem> items) {
        final int start = this.list.size();
        this.list.addAll(items);
        notifyItemRangeInserted(start, items.size());
    }

    /**
     * Le média à cette place, ou {@code null} hors de la grille.
     */
    @Nullable
    public PickerItem getItem(int position) {
        return position >= 0 && position < list.size() ? list.get(position) : null;
    }

    @NonNull
    @Override
    public MediaTileHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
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
     * Les vidéos ont leur propre tuile, plus grande que celle des photos.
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
        // le bitmap est rendu : la tuile recyclée ne montre pas la vignette d'une autre
        holder.clearThumbnail();
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    /**
     * Lie la tuile d'une photo ou d'une vidéo : sa vignette (Glide tire une image de la vidéo), son nom,
     * sa taille ou sa durée en badge, et la couleur de sa sélection.
     */
    private void bindTile(@NonNull MediaTileHolder holder, @NonNull PickerItem pickerItem) {
        final modelMedia item = pickerItem.getMedia();
        holder.showLocalThumbnail(item.getPath(), THUMBNAIL_SIZE, R.drawable.bug_t8_black_192x192);

        // la position se lit au clic : la grille a pu changer depuis la liaison
        holder.setOnTileClick(v -> {
            final int position = holder.getBindingAdapterPosition();
            if (position != RecyclerView.NO_POSITION)
                listener.onMediaClicked(item, position, holder.tile(), holder.badge());
        });
        holder.setTitle(item.getName());
        holder.setBadge(String.valueOf(item.getSize()));
        applySelection(holder.tile(), holder.badge(), pickerItem.isSelected());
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
}
