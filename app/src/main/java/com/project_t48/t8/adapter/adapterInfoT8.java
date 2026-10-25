package com.project_t48.t8.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.model.modelInfoT8;


import java.util.List;

/**
 * The type Adapter info t 8.
 */
public class adapterInfoT8 extends RecyclerView.Adapter<adapterInfoT8.infoT8> {
    /**
     * The Info t 8 s.
     */
    private final List<modelInfoT8> infoT8s;
    /**
     * The Activity context.
     */
    private final Context activityContext;
    /**
     * Instantiates a new Adapter info t 8.
     *
     * @param activityContext the activity context
     * @param infoT8s         the info t 8 s
     */
    public adapterInfoT8(Context activityContext, List<modelInfoT8> infoT8s) {
        this.activityContext = activityContext;
        this.infoT8s = infoT8s;
    }

    /**
     * Gets item.
     *
     * @param position the position
     * @return the item
     */
    @Nullable
    public modelInfoT8 getItem(int position) {
        return infoT8s != null && position >= 0 && position < infoT8s.size() ? infoT8s.get(position) : null;
    }

    /**
     * On create view holder info t 8.
     *
     * @param parent   the parent
     * @param viewType the view type
     * @return the info t 8
     */
    @NonNull
    @Override
    public infoT8 onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        final View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_info_t8, parent, false);
        return new infoT8(view);
    }

    /**
     * On bind view holder.
     *
     * @param holder   the holder
     * @param position the position
     */
    public void onBindViewHolder(@NonNull final infoT8 holder, int position) {
        final modelInfoT8 item = getItem(position);

        if (item != null) {
            holder.imageInfo.setImageDrawable(ContextCompat.getDrawable(activityContext, item.getImageFond()));
            holder.textViewTitre.setText(item.getTitre());
            holder.textViewTitre.setTextColor(ContextCompat.getColor(activityContext, R.color.color_White));
            holder.textViewinfo.setText(item.getInfo());
            holder.textViewinfo.setTextColor(ContextCompat.getColor(activityContext, R.color.color_White));
            // une ligne réutilisée a pu masquer le bouton : il est remontré ou masqué à chaque liaison
            if (item.getInfoListener() != null && item.getListener() != null) {
                holder.buttonAction.setVisibility(View.VISIBLE);
                holder.buttonAction.setText(item.getInfoListener());
                holder.buttonAction.setOnClickListener(item.getListener());
            } else {
                holder.buttonAction.setVisibility(View.GONE);
                holder.buttonAction.setOnClickListener(null);
            }
            holder.buttonSkip.setText(R.string.button_info_ignored);
            // la position se lit au clic : la ligne a pu changer de place depuis la liaison
            holder.buttonSkip.setOnClickListener(v -> remove(holder.getBindingAdapterPosition()));
        }
    }

    /**
     * Add.
     *
     * @param message the message
     */
    public void add(modelInfoT8 message) {
        this.infoT8s.add(message);
        notifyItemInserted(infoT8s.size() - 1);
    }

    /**
     * Ignore une information : elle sort de la liste, puis la suppression est annoncée à sa place.
     *
     * @param position la position de la ligne
     */
    private void remove(int position) {
        if (position < 0 || position >= infoT8s.size()) return;
        infoT8s.remove(position);
        notifyItemRemoved(position);
    }

    /**
     * Gets item count.
     *
     * @return the item count
     */
    @Override
    public int getItemCount() {
        return infoT8s != null ? infoT8s.size() : 0;
    }

    /**
     * The type Info t 8.
     */
    static class infoT8 extends RecyclerView.ViewHolder {

        /**
         * The Text view titre.
         */
        TextView textViewTitre,
        /**
         * The Text viewinfo.
         */
        textViewinfo;
        /**
         * The Button action.
         */
        Button buttonAction,
        /**
         * The Button skip.
         */
        buttonSkip;
        /**
         * The Image info.
         */
        ImageView imageInfo;

        /**
         * Instantiates a new Info t 8.
         *
         * @param itemView the item view
         */
        infoT8(@NonNull View itemView) {
            super(itemView);
            textViewTitre = itemView.findViewById(R.id.title_action_info_t8);
            textViewinfo = itemView.findViewById(R.id.subTitle_action_info_t8);
            buttonAction = itemView.findViewById(R.id.button_action_info_t8);
            buttonSkip = itemView.findViewById(R.id.button_skip_action_info_t8);
            imageInfo = itemView.findViewById(R.id.image_action_info_t8);
        }
    }

}
