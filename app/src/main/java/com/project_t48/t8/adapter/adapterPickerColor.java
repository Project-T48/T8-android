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

import org.jetbrains.annotations.NotNull;

/**
 * The type Adapter picker color.
 */
public class adapterPickerColor extends RecyclerView.Adapter {
    /**
     * The Holders.
     */
    static RecyclerView.ViewHolder[] holders;
    /**
     * The constant oldPosition.
     */
    private static int oldPosition = -1;
    /**
     * The Listener.
     */
    protected final interfacePickerColor listener;
    /**
     * The List.
     */
    private final int[] list;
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
     * Instantiates a new Adapter picker color.
     *
     * @param activityContext the activity context
     * @param colors          the colors
     * @param view            the view
     * @param listener        the listener
     */
    public adapterPickerColor(Context activityContext, int[] colors,
                              RecyclerView view, interfacePickerColor listener) {
        this.activityContext = activityContext;
        this.list = colors;
        this.view = view;
        this.listener = listener;
    }

    /**
     * Update check color.
     *
     * @param position the position
     */
    private static void updateCheckColor(int position) {

        if (oldPosition > -1 && holders.length >= position && holders[position] != null)
            ((colorPicker) holders[position]).check.setVisibility(View.GONE);

    }

    /**
     * Gets item.
     *
     * @param position the position
     * @return the item
     */
    public int getItem(int position) {
        if (list != null) {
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
    public RecyclerView.ViewHolder onCreateViewHolder(@NotNull ViewGroup parent, int viewType) {
        View view;
        view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_color_picker, parent, false);
        return new colorPicker(view, listener);

    }

    /**
     * On bind view holder.
     *
     * @param holder   the holder
     * @param position the position
     */
    public void onBindViewHolder(@NotNull final RecyclerView.ViewHolder holder, int position) {
        if (holders == null) holders = new RecyclerView.ViewHolder[getItemCount()];
        holders[position] = holder;
        ((colorPicker) holder).ViewColor(activityContext, getItem(position), position);

    }

    /**
     * Gets item count.
     *
     * @return the item count
     */
    public int getItemCount() {
        if (list != null && list.length > 0) {
            return list.length;
        } else {
            return 1;
        }
    }

    /**
     * The type Color picker.
     */
    static class colorPicker extends RecyclerView.ViewHolder {

        /**
         * The Listener.
         */
        private final interfacePickerColor listener;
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
         * @param listener the listener
         */
        colorPicker(@NonNull View itemView, interfacePickerColor listener) {
            super(itemView);
            cardView = itemView.findViewById(R.id.cardview_color_picker_id);
            colorView = itemView.findViewById(R.id.cardview_color);
            check = itemView.findViewById(R.id.checkColor);
            check.setVisibility(View.GONE);
            this.listener = listener;
        }

        /**
         * View color.
         *
         * @param context  the context
         * @param color    the color
         * @param position the position
         */
        private void ViewColor(Context context, int color, int position) {

            fonctionUserPreferences.ApplyThemeForCardView(cardView, Color.TRANSPARENT);
            fonctionUserPreferences.ApplyThemeForCardView(colorView, color);
            colorView.setOnClickListener(v -> {
                updateCheckColor(oldPosition);
                oldPosition = position;
                check.setVisibility(View.VISIBLE);
                listener.interfacePickerColor(color);
            });
        }
    }
}
