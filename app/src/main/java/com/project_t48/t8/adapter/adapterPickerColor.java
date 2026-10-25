package com.project_t48.t8.adapter;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.interfaces.interfacePickerColor;


/**
 * The type Adapter picker color.
 */
public class adapterPickerColor extends RecyclerView.Adapter {
    /**
     * The Listener.
     */
    protected final interfacePickerColor listener;
    /**
     * The List.
     */
    private final int[] list;
    /**
     * La couleur choisie : un état de cet adaptateur, et non plus des champs statiques qui gardaient la
     * sélection (et les vues) d'un dialogue précédent.
     */
    private int selected = RecyclerView.NO_POSITION;

    /**
     * Instantiates a new Adapter picker color.
     *
     * @param activityContext the activity context
     * @param colors          the colors
     * @param view            the view
     * @param listener        the listener
     */
    public adapterPickerColor(Context activityContext, int[] colors,
                              RecyclerView view, interfacePickerColor listener) {
        this.list = colors;
        this.listener = listener;
    }

    /**
     * Gets item.
     *
     * @param position the position
     * @return the item
     */
    public int getItem(int position) {
        if (list != null && position >= 0 && position < list.length) {
            return list[position];
        }
        return 0;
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
        view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_color_picker, parent, false);
        return new colorPicker(view);

    }

    /**
     * On bind view holder.
     *
     * @param holder   the holder
     * @param position the position
     */
    public void onBindViewHolder(@NonNull final RecyclerView.ViewHolder holder, int position) {
        ((colorPicker) holder).ViewColor(getItem(position), position == selected);

    }

    /**
     * Gets item count.
     *
     * @return the item count
     */
    public int getItemCount() {
        return list != null ? list.length : 0;
    }

    /**
     * The type Color picker.
     */
    class colorPicker extends RecyclerView.ViewHolder {

        /**
         * The Card view.
         */
        protected CardView cardView,
        /**
         * The Color view.
         */
        colorView;
        /**
         * The Check.
         */
        protected ImageView check;

        /**
         * Instantiates a new Color picker.
         *
         * @param itemView the item view
         */
        colorPicker(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.cardview_color_picker_id);
            colorView = itemView.findViewById(R.id.cardview_color);
            check = itemView.findViewById(R.id.checkColor);
            check.setVisibility(View.GONE);
        }

        /**
         * View color.
         *
         * @param color   the color
         * @param checked vrai si c'est la couleur choisie
         */
        private void ViewColor(int color, boolean checked) {

            fonctionUserPreferences.ApplyThemeForCardView(cardView, Color.TRANSPARENT);
            fonctionUserPreferences.ApplyThemeForCardView(colorView, color);
            // la coche est posée à chaque liaison : une ligne réutilisée ne garde pas celle d'une autre couleur
            check.setVisibility(checked ? View.VISIBLE : View.GONE);
            colorView.setOnClickListener(v -> {
                // la position se lit au clic : la ligne a pu changer de place depuis la liaison
                final int position = getBindingAdapterPosition();
                if (position == RecyclerView.NO_POSITION) return;
                final int old = selected;
                selected = position;
                if (old != RecyclerView.NO_POSITION) notifyItemChanged(old);
                notifyItemChanged(position);
                listener.interfacePickerColor(getItem(position));
            });
        }
    }
}
