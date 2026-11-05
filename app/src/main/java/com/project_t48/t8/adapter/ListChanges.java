package com.project_t48.t8.adapter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

/**
 * Les retraits d'une liste affichée, et ce qu'il faut en dire à RecyclerView.
 *
 * <p>{@code notifyDataSetChanged()} dit « tout a changé » : chaque ligne est liée de nouveau, sans animation, et
 * le défilement et les lignes en cours (un lecteur, une saisie) sont perdus. Quand la liste sait ce qu'elle a
 * retiré, elle peut le dire exactement. Cette classe est ce savoir, sans Android, pour qu'un test le vérifie :
 * elle retire de la liste et rend les plages retirées, <strong>de la dernière à la première</strong>. Dans cet
 * ordre, annoncer les plages l'une après l'autre est exact : retirer une plage plus loin ne déplace jamais celles
 * qui précèdent.
 *
 * <p>La liste et l'annonce vont ensemble, sur le fil d'affichage : annoncer des positions que la liste ne
 * reflète plus désaccorde RecyclerView (« Inconsistency detected »).
 */
final class ListChanges {

    /** {@code count} éléments consécutifs retirés à partir de {@code position}. */
    record Range(int position, int count) {
    }

    private ListChanges() {
    }

    /**
     * Retire de la liste tout élément pour lequel {@code doomed} est vrai.
     *
     * @return les plages retirées, de la dernière à la première ; vide quand rien n'est retiré
     */
    @NonNull
    static <T> List<Range> removeWhere(@NonNull List<T> list, @NonNull Predicate<? super T> doomed) {
        final int size = list.size();
        final boolean[] gone = new boolean[size];
        for (int i = 0; i < size; i++) gone[i] = doomed.test(list.get(i));

        final List<Range> ranges = new ArrayList<>();
        int i = size - 1;
        while (i >= 0) {
            if (!gone[i]) {
                i--;
                continue;
            }
            final int last = i;
            while (i >= 0 && gone[i]) i--;
            ranges.add(new Range(i + 1, last - i));
        }
        // du dernier rang au premier : chaque retrait laisse intacts les rangs qui le précèdent
        for (Range range : ranges) list.subList(range.position(), range.position() + range.count()).clear();
        return ranges;
    }

    /** Retire de la liste tout ce qu'elle contient. @return la plage retirée, ou aucune si elle était vide. */
    @NonNull
    static List<Range> removeEverything(@NonNull List<?> list) {
        if (list.isEmpty()) return Collections.emptyList();
        final Range all = new Range(0, list.size());
        list.clear();
        return List.of(all);
    }

    /**
     * Retire la première occurrence de l'élément.
     *
     * @return sa plage (un élément), ou {@code null} quand la liste ne le contient pas
     */
    @Nullable
    static Range removeFirst(@NonNull List<?> list, @Nullable Object item) {
        final int index = list.indexOf(item);
        if (index < 0) return null;
        list.remove(index);
        return new Range(index, 1);
    }

    /**
     * Ajoute les éléments en fin de liste.
     *
     * @return la plage ajoutée, ou {@code null} quand il n'y a rien à ajouter
     */
    @Nullable
    static <T> Range append(@NonNull List<T> list, @NonNull java.util.Collection<? extends T> items) {
        if (items.isEmpty()) return null;
        final int start = list.size();
        list.addAll(items);
        return new Range(start, items.size());
    }

    /** Dit à RecyclerView, dans l'ordre rendu, les plages retirées. */
    static void announceRemoved(@NonNull RecyclerView.Adapter<?> adapter, @NonNull List<Range> removed) {
        for (Range range : removed) adapter.notifyItemRangeRemoved(range.position(), range.count());
    }
}
