package com.project_t48.t8.fonction;

import android.content.Context;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

public class fonctionPreCachingLayoutManager extends LinearLayoutManager {
    /**
     * The constant DEFAULT_EXTRA_LAYOUT_SPACE.
     */
    private static final int DEFAULT_EXTRA_LAYOUT_SPACE = 600;
    /**
     * The Context.
     */
    private final Context context;
    /**
     * The Extra layout space.
     */
    private int extraLayoutSpace = -1;

    /**
     * Instantiates a new Pre caching layout manager.
     *
     * @param context the context
     */
    public fonctionPreCachingLayoutManager(Context context) {
        super(context);
        this.context = context;
    }

    /**
     * Supports predictive item animations boolean.
     *
     * @return the boolean
     */
    @Override
    public boolean supportsPredictiveItemAnimations() {
        return false;
    }

    /**
     * Sets extra layout space.
     *
     * @param extraLayoutSpace the extra layout space
     */
    public void setExtraLayoutSpace(int extraLayoutSpace) {
        this.extraLayoutSpace = extraLayoutSpace;
    }

    /**
     * Gets extra layout space.
     *
     * @param state the state
     * @return the extra layout space
     */
    @Override
    protected int getExtraLayoutSpace(RecyclerView.State state) {
        if (extraLayoutSpace > 0) {
            return extraLayoutSpace;
        }
        return DEFAULT_EXTRA_LAYOUT_SPACE;
    }

}
