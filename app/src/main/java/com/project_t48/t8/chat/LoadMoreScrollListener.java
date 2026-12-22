package com.project_t48.t8.chat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.fonction.fonctionHelperRecyclerViewPosition;
import com.project_t48.t8.interfaces.interfaceOnLoadMoreListener;

import java.util.function.IntSupplier;

/**
 * Loads the old messages when the list is scrolled up to the top.
 *
 * <p>The list must have stopped scrolling, its first element must be entirely visible, it must have enough rows to
 * exceed the screen, and no loading may already be in progress: one at a time. The loading indicator is held here;
 * the screen clears it when the messages have arrived or the loading has failed.
 *
 * <p>The same code, copied, was waiting in a message's history for a loading that no one wired; it was removed with
 * that copy.
 */
public final class LoadMoreScrollListener extends RecyclerView.OnScrollListener {

    /**
     * Below this number of rows the list fits on the screen: scrolling up teaches nothing more — unless the list
     * scrolls all the same (tall rows, media): then its top asks the older page too (owner, 2026-12-06: pages of 5 to
     * 100 messages).
     */
    static final int MIN_ITEMS = 15;

    private final IntSupplier itemCount;
    @Nullable
    private interfaceOnLoadMoreListener listener;
    /**
     * True as long as a loading of old messages is in progress.
     */
    private boolean loading = false;

    /**
     * @param itemCount the number of rows of the list, at the moment of the scroll
     */
    public LoadMoreScrollListener(@NonNull IntSupplier itemCount) {
        this.itemCount = itemCount;
    }

    /**
     * What is to be loaded, or {@code null}: no one is listening, and nothing is loaded.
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
     * True when the scroll that has just stopped asks for the old messages.
     *
     * @param scrollState          the scroll state ({@code RecyclerView.SCROLL_STATE_*})
     * @param firstCompletelyVisible the position of the first entirely visible element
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
