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
        // la liste et son annonce changent ensemble, sur le fil d'affichage : RecyclerView la lit à
        // chaque dessin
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
     * Ne garde que les étiquettes présentes dans {@code items}.
     *
     * <p>La boucle avançait l'itérateur depuis un {@code runOnUiThread} : la condition
     * {@code hasNext()} était évaluée avant que le moindre élément ait été consommé, et restait donc
     * vraie indéfiniment. La méthode empilait des tâches d'affichage sans fin, jusqu'à ce que
     * l'itérateur, réveillé en parallèle de la boucle, lève une {@code ConcurrentModificationException}.
     *
     * <p>Le retrait se fait maintenant d'un bloc, et la notification part ensuite — l'index d'un
     * élément déjà retiré ne veut plus rien dire. Seules les plages retirées sont annoncées, de la dernière à
     * la première ({@link ListChanges}) : les étiquettes gardées ne sont pas redessinées.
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
     * Remplace toutes les étiquettes ; {@code null} vide la liste.
     */
    public void setAll(@Nullable List<String> items) {
        final ArrayList<String> copy = items != null ? new ArrayList<>(items) : new ArrayList<>();
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            // une ligne reliée de nouveau au même groupe garde ses étiquettes, sans animation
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
            // la carte prend la couleur choisie par l'utilisateur : elle ne peut pas être dans values/ ni
            // dans values-night/, qui ne décrivent que le clair et le sombre (AD-43)
            fonctionUserPreferences.tintAccent(view.findViewById(R.id.cardview));

        }
    }

}


