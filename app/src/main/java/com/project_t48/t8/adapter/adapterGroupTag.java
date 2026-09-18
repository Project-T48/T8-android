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
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionUserPreferences;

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
     * The Context.
     */
    private final Context context;

    /**
     * Instantiates a new Adapter group tag.
     *
     * @param context the context
     */
    public adapterGroupTag(Context context) {
        this.context = context;
        list = new ArrayList<>();

    }

    /**
     * Add.
     *
     * @param item the item
     */
    public void add(String item) {

        list.add(item);
        // les deux notifications se cumulaient : après un notifyDataSetChanged, l'insertion
        // déclarée en plus faisait compter un élément de trop à RecyclerView
        fonctionCallHandlerSecure.runOnUiThread(() -> notifyItemInserted(list.size() - 1));

    }

    /**
     * Gets item.
     *
     * @param position the position
     * @return the item
     */
    @Nullable
    public String getItem(int position) {
        List list = this.list;
        if (list.size() > 0) {
            return (String) list.get(position);
        }
        return null;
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
     * Ne garde que les étiquettes présentes dans {@code items}.
     *
     * <p>La boucle avançait l'itérateur depuis un {@code runOnUiThread} : la condition
     * {@code hasNext()} était évaluée avant que le moindre élément ait été consommé, et restait donc
     * vraie indéfiniment. La méthode empilait des tâches d'affichage sans fin, jusqu'à ce que
     * l'itérateur, réveillé en parallèle de la boucle, lève une {@code ConcurrentModificationException}.
     *
     * <p>Le retrait se fait maintenant d'un bloc, et la notification part ensuite — l'index d'un
     * élément déjà retiré ne veut plus rien dire.
     */
    public void removeByList(@NonNull ArrayList<String> items) {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            if (list.retainAll(items)) notifyDataSetChanged();
        });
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
        list.clear();
        fonctionCallHandlerSecure.runOnUiThread(() -> notifyDataSetChanged());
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

        list.addAll(item);
        notifyDataSetChanged();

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
            fonctionUserPreferences.ApplyThemeForView(view.findViewById(R.id.cardview), 1);

        }
    }

}


