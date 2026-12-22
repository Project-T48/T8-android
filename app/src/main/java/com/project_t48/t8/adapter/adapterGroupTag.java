package com.project_t48.t8.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;

import java.util.ArrayList;
import java.util.List;

/**
 * The type Adapter group tag.
 */
public class adapterGroupTag extends RecyclerView.Adapter<adapterGroupTag.MyView> {

    /**
     * The List.
     */
    @NonNull
    private final ArrayList<String> list;

    /**
     * Instantiates a new Adapter group tag.
     */
    public adapterGroupTag() {
        list = new ArrayList<>();

    }

    /**
     * Add.
     *
     * @param item the item
     */
    public void add(String item) {
        // the list and its announcement change together, on the display thread: RecyclerView reads it at each drawing
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            list.add(item);
            notifyItemInserted(list.size() - 1);
        });
    }

    /**
     * Gets item.
     *
     * @param position the position
     * @return the item
     */
    @Nullable
    public String getItem(int position) {
        return position >= 0 && position < list.size() ? list.get(position) : null;
    }

    /**
     * Gets items.
     *
     * @return the items
     */
    @NonNull
    public ArrayList<String> getItems() {
        return list;
    }

    /**
     * Keeps only the labels present in {@code items}.
     *
     * <p>The loop advanced the iterator from a {@code runOnUiThread}: the {@code hasNext()} condition was evaluated
     * before any element had been consumed, and so stayed true forever. The method piled up display tasks without
     * end, until the iterator, woken in parallel with the loop, threw a {@code ConcurrentModificationException}.
     *
     * <p>The removal is now done in one block, and the notification goes out afterwards — the index of an element
     * already removed no longer means anything. Only the removed ranges are announced, from last to first ({@link
     * ListChanges}): the labels kept are not redrawn.
     */
    public void removeByList(@NonNull ArrayList<String> items) {
        final ArrayList<String> kept = new ArrayList<>(items);
        fonctionCallHandlerSecure.runOnUiThread(() ->
                ListChanges.announceRemoved(this, ListChanges.removeWhere(list, tag -> !kept.contains(tag))));
    }

    /**
     * Contain item boolean.
     *
     * @param item the item
     * @return the boolean
     */
    public boolean containItem(String item) {
        return list.contains(item);
    }

    /**
     * Remove all.
     */
    public void removeAll() {
        fonctionCallHandlerSecure.runOnUiThread(() ->
                ListChanges.announceRemoved(this, ListChanges.removeEverything(list)));
    }

    /**
     * Replaces all the labels; {@code null} empties the list.
     */
    public void setAll(@Nullable List<String> items) {
        final ArrayList<String> copy = items != null ? new ArrayList<>(items) : new ArrayList<>();
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            // a row bound again to the same group keeps its labels, without animation
            if (list.equals(copy)) return;
            final int previous = list.size();
            list.clear();
            list.addAll(copy);
            if (previous > 0) notifyItemRangeRemoved(0, previous);
            if (!copy.isEmpty()) notifyItemRangeInserted(0, copy.size());
        });
    }

    /**
     * On create view holder my view.
     *
     * @param parent   the parent
     * @param viewType the view type
     * @return the my view
     */
    @NonNull
    @Override
    public MyView onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        View itemView = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_tag_group, parent, false);

        return new MyView(itemView);
    }

    /**
     * On bind view holder.
     *
     * @param holder   the holder
     * @param position the position
     */
    @Override
    public void onBindViewHolder(@NonNull final MyView holder, final int position) {

        holder.textView.setText(getItem(position));

    }

    /**
     * Gets item count.
     *
     * @return the item count
     */
    @Override
    public int getItemCount() {
        return list.size();
    }

    /**
     * Add all.
     *
     * @param item the item
     */
    public void addAll(@NonNull ArrayList<String> item) {
        final ArrayList<String> copy = new ArrayList<>(item);
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            final int start = list.size();
            list.addAll(copy);
            notifyItemRangeInserted(start, copy.size());
        });
    }

    /**
     * The type My view.
     */
    public static class MyView extends RecyclerView.ViewHolder {

        /**
         * The Text view.
         */
        public TextView textView;

        /**
         * Instantiates a new My view.
         *
         * @param view the view
         */
        public MyView(@NonNull View view) {
            super(view);

            textView = view.findViewById(R.id.textview1);
            // v2 (part 4): a chip of the ambiance, which follows the user's choice (it cannot live in values/ nor in
            // values-night/, which only describe light and dark: AD-43)
            textView.setBackground(com.project_t48.t8.design.Look.of(view.getContext()).chip());

        }
    }

}


