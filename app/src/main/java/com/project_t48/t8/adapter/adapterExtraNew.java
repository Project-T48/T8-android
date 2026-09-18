package com.project_t48.t8.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.fonctionDate;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.model.modelExtraNews;

import org.jetbrains.annotations.NotNull;

import java.util.List;

public class adapterExtraNew extends RecyclerView.Adapter<adapterExtraNew.extraNew> {
    /**
     * The Info t 8 s.
     */
    private final List<modelExtraNews> extraNews;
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
     */
    public adapterExtraNew(Context activityContext, List<modelExtraNews> extraNews) {
        this.activityContext = activityContext;
        this.extraNews = extraNews;
    }

    /**
     * Gets item.
     *
     * @param position the position
     * @return the item
     */
    @Nullable
    public modelExtraNews getItem(int position) {
        List list = this.extraNews;
        if (list != null && list.size() > 0) {
            return (modelExtraNews) list.get(position);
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
    public extraNew onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_extra_new, parent, false);
        return new extraNew(view);
    }

    /**
     * On bind view holder.
     *
     * @param holder   the holder
     * @param position the position
     */
    public void onBindViewHolder(@NotNull final extraNew holder, int position) {
        modelExtraNews item;

        if (getItem(position) != null) {
            item = getItem(position);
            holder.textViewTitre.setText(item.getNameExtraNew());
            holder.textViewinfo.setText(item.getDescriptifExtraNew());
            holder.textViewDate.setText(new fonctionDate(activityContext).convertMilisecond(item.getDateExtraNew(), false));

        }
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
        if (extraNews != null && extraNews.size() > 0) {
            return extraNews.size();
        } else {
            return 0;
        }
    }

    /**
     * The type Info t 8.
     */
    static class extraNew extends RecyclerView.ViewHolder {

        /**
         * The Text view titre.
         */
        TextView textViewTitre,
        /**
         * The Text viewinfo.
         */
        textViewinfo, textViewDate;

        /**
         * Instantiates a new Info t 8.
         *
         * @param itemView the item view
         */
        extraNew(@NonNull View itemView) {
            super(itemView);
            fonctionUserPreferences.ApplyThemeForView(itemView.findViewById(R.id.layoutItemExtraNew), -1);
            textViewTitre = itemView.findViewById(R.id.idNewExtra);
            textViewinfo = itemView.findViewById(R.id.descNewExtra);
            textViewDate = itemView.findViewById(R.id.dateNewExtra);

        }
    }
}
