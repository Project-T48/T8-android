package com.project_t48.t8.adapter;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.projectt48.T6.model.modelMediaSend;

import java.util.ArrayList;

/**
 * The type Adapter send media content.
 */
public class adapterSendMediaContent extends RecyclerView.Adapter<MediaTileHolder> {

    /**
     * Le côté de la tuile d'une pièce jointe, en dp.
     */
    private static final int THUMBNAIL_DP = 50;

    /**
     * Les pièces jointes de cette liste. Elle appartient à l'adaptateur : partagée entre tous, elle
     * faisait partir les médias d'une conversation dans une autre.
     */
    private final ArrayList<modelMediaSend> itemsList = new ArrayList<>();
    /**
     * The M context.
     */
    private final Context mContext;

    /**
     * Instantiates a new Adapter send media content.
     *
     * @param context the context
     */
    public adapterSendMediaContent(Context context) {

        this.mContext = context;
    }

    /**
     * Add.
     *
     * @param message the message
     */
    public void add(modelMediaSend message) {
        // la liste et son annonce changent ensemble, sur le fil d'affichage : les médias arrivent de
        // fils secondaires pendant que RecyclerView lit la liste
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

            // le retrait ne prévenait personne : la liste raccourcissait sans que RecyclerView
            // l'apprenne, et le décompte divergeait dès l'opération suivante
            itemsList.remove(position);
            notifyItemRemoved(position);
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
     * Une copie des pièces jointes, dans l'ordre. À appeler sur le fil d'affichage.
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
        return new MediaTileHolder(viewGroup).size(THUMBNAIL_DP, THUMBNAIL_DP).inert()
                .describeThumb(R.string.attachment_image);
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
            // la vignette est décodée à sa taille, hors du fil d'affichage : createFromPath lisait la photo
            // en pleine résolution sur ce fil (près de 50 Mo pour 12 Mpx) à chaque liaison. Un chemin de
            // fichier n'est pas une Uri pour Glide ; une vidéo y donne l'une de ses images.
            final String path = item.getMediaSelectedBrut().getPath();
            final int side = Math.max(1, Math.round(THUMBNAIL_DP * mContext.getResources().getDisplayMetrics().density));
            holder.showLocalThumbnail(path, side, 0);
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
