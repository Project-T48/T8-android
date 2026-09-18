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
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.model.modelInfoT8;

import org.jetbrains.annotations.NotNull;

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
     * The View.
     */
    private View view;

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
        List list = this.infoT8s;
        if (list != null && list.size() > 0) {
            return (modelInfoT8) list.get(position);
        }
        return null;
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
        view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_info_t8, parent, false);
        return new infoT8(view);
    }

    /**
     * On bind view holder.
     *
     * @param holder   the holder
     * @param position the position
     */
    public void onBindViewHolder(@NotNull final infoT8 holder, int position) {
        modelInfoT8 item;

        if (getItem(position) != null) {
            item = getItem(position);
            holder.imageInfo.setImageDrawable(activityContext.getResources().getDrawable(item.getImageFond(), null));
            holder.textViewTitre.setText(item.getTitre());
            holder.textViewTitre.setTextColor(activityContext.getResources().getColor(R.color.color_White));
            holder.textViewinfo.setText(item.getInfo());
            holder.textViewinfo.setTextColor(activityContext.getResources().getColor(R.color.color_White));
            if (item.getInfoListener() != null && item.getListener() != null) {
                holder.buttonAction.setText(item.getInfoListener());
                holder.buttonAction.setOnClickListener(item.getListener());
            } else {
                holder.buttonAction.setVisibility(View.GONE);
                holder.buttonAction.setVisibility(View.GONE);
            }
            holder.buttonSkip.setText(R.string.button_info_ignored);
            holder.buttonSkip.setOnClickListener((v -> remove(item)));
        }
    }

    /**
     * Add.
     *
     * @param message the message
     */
    public void add(modelInfoT8 message) {
        this.infoT8s.add(message);
        notifyDataSetChanged();
    }

    /**
     * Add.
     *
     * @param messages the messages
     */
    public void add(@NonNull List<modelInfoT8> messages) {
        this.infoT8s.addAll(messages);
        notifyDataSetChanged();
    }

    /**
     * Remove.
     *
     * @param message the message
     */
    void remove(@NonNull List<modelInfoT8> message) {
        infoT8s.removeAll(message);
        notifyDataSetChanged();
    }

    /**
     * Remove.
     *
     * @param message the message
     */
    public void remove(modelInfoT8 message) {
        infoT8s.remove(message);
        notifyDataSetChanged();
    }

    /**
     * Gets item id.
     *
     * @param position the position
     * @return the item id
     */
    public long getItemId(int position) {
        return position;
    }

    /**
     * Gets item count.
     *
     * @return the item count
     */
    @Override
    public int getItemCount() {
        if (infoT8s != null && infoT8s.size() > 0) {
            return infoT8s.size();
        } else {
            return 0;
        }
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
