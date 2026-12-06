package com.project_t48.t8.chat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.fonction.fonctionHelperRecyclerViewPosition;
import com.project_t48.t8.interfaces.interfaceOnLoadMoreListener;

import java.util.function.IntSupplier;

/**
 * Charge les anciens messages quand la liste est remontée jusqu'en haut.
 *
 * <p>Il faut que la liste se soit arrêtée de défiler, que son premier élément soit entièrement visible,
 * qu'elle compte assez de lignes pour dépasser l'écran, et qu'aucun chargement ne soit déjà en cours : un
 * seul à la fois. L'indicateur de chargement est tenu ici ; l'écran le lève quand les messages sont
 * arrivés ou que le chargement a échoué.
 *
 * <p>Le même code, copié, attendait dans l'historique d'un message un chargement que personne ne
 * branchait ; il a été retiré avec cette copie.
 */
public final class LoadMoreScrollListener extends RecyclerView.OnScrollListener {

    /**
     * En dessous de ce nombre de lignes la liste tient à l'écran : remonter n'apprend rien de plus — unless the list
     * scrolls all the same (tall rows, media): then its top asks the older page too (owner, 2026-12-06: pages of 5 to
     * 100 messages).
     */
    static final int MIN_ITEMS = 15;

    private final IntSupplier itemCount;
    @Nullable
    private interfaceOnLoadMoreListener listener;
    /**
     * Vrai tant qu'un chargement d'anciens messages est en cours.
     */
    private boolean loading = false;

    /**
     * @param itemCount le nombre de lignes de la liste, à l'instant du défilement
     */
    public LoadMoreScrollListener(@NonNull IntSupplier itemCount) {
        this.itemCount = itemCount;
    }

    /**
     * Ce qui doit se charger, ou {@code null} : personne n'écoute, et rien ne se charge.
     */
    public void setListener(@Nullable interfaceOnLoadMoreListener listener) {
        this.listener = listener;
    }

    public boolean isLoading() {
        return loading;
    }

    public void setLoading(boolean loading) {
        this.loading = loading;
    }

    /**
     * Vrai quand le défilement qui vient de s'arrêter demande les anciens messages.
     *
     * @param scrollState          l'état du défilement ({@code RecyclerView.SCROLL_STATE_*})
     * @param firstCompletelyVisible la position du premier élément entièrement visible
     * @param scrolls              true when the list is taller than the screen (it can scroll down from its top)
     */
    static boolean shouldLoad(int scrollState, boolean loading, int firstCompletelyVisible, int itemCount,
                              boolean hasListener, boolean scrolls) {
        return scrollState == RecyclerView.SCROLL_STATE_IDLE && !loading && firstCompletelyVisible == 0
                && (itemCount >= MIN_ITEMS || scrolls) && hasListener;
    }

    @Override
    public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
        super.onScrollStateChanged(recyclerView, newState);
        if (newState != RecyclerView.SCROLL_STATE_IDLE || loading || listener == null) return;

        final int first = fonctionHelperRecyclerViewPosition.createHelper(recyclerView)
                .findFirstCompletelyVisibleItemPosition();
        if (shouldLoad(newState, loading, first, itemCount.getAsInt(), true, recyclerView.canScrollVertically(1))) {
            loading = true;
            listener.onLoadMore();
        }
    }
}
