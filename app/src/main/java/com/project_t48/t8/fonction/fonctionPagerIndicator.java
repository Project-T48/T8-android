package com.project_t48.t8.fonction;

import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.Interpolator;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.jetbrains.annotations.NotNull;

public class fonctionPagerIndicator extends RecyclerView.ItemDecoration {

    /**
     * The Dp.
     */
    private final float DP = Resources.getSystem().getDisplayMetrics().density;

    /**
     * The Dot background size.
     */
    private final int dotBackgroundSize = (int) (DP * 15);

    /**
     * The Dot size.
     */
    private final float dotSize = DP * 6;
    /**
     * The Dot padding.
     */
    private final float dotPadding = DP * 12;

    /**
     * The M interpolator.
     */
    private final Interpolator mInterpolator = new AccelerateDecelerateInterpolator();

    /**
     * The M paint.
     */
    @NonNull
    private final Paint mPaint;
    /**
     * The Color default.
     */
    private final int colorDefault;
    /**
     * The Color active.
     */
    private final int colorActive;

    /**
     * Instantiates a new Pager indicator decoration.
     *
     * @param colorDefault the color default
     * @param colorActive  the color active
     */
    public fonctionPagerIndicator(int colorDefault, int colorActive) {
        this.colorDefault = colorDefault;
        this.colorActive = colorActive;
        mPaint = new Paint();
        mPaint.setStrokeWidth(dotSize);
        mPaint.setStyle(Paint.Style.FILL_AND_STROKE);
        mPaint.setAntiAlias(true);
    }

    /**
     * On draw over.
     *
     * @param c      the c
     * @param parent the parent
     * @param state  the state
     */
    @Override
    public void onDrawOver(@NotNull Canvas c, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
        super.onDrawOver(c, parent, state);

        int itemCount;
        if (parent.getAdapter().getItemCount() <= 0) {
            itemCount = 1;
        } else {
            itemCount = parent.getAdapter().getItemCount();
        }

        // center horizontally, calculate width and subtract half from center
        float totalLength = dotSize * itemCount;
        float paddingBetweenItems = Math.max(0, itemCount - 1) * dotPadding;
        float indicatorTotalWidth = totalLength + paddingBetweenItems;
        float indicatorStartX = (parent.getWidth() - indicatorTotalWidth) / 2F;

        // center vertically in the allotted space
        float indicatorPosY = parent.getHeight() - dotBackgroundSize / 2F;

        drawInactiveIndicators(c, indicatorStartX, indicatorPosY, itemCount);

        // find active page (which should be highlighted)
        fonctionPreCachingLayoutManager layoutManager = (fonctionPreCachingLayoutManager) parent.getLayoutManager();
        int activePosition = layoutManager.findFirstVisibleItemPosition();
        if (activePosition == RecyclerView.NO_POSITION) {
            return;
        }

        // find offset of active page (if the user is scrolling)
        final View activeChild = layoutManager.findViewByPosition(activePosition);
        int left = activeChild.getLeft();
        int width = activeChild.getWidth();
        int right = activeChild.getRight();

        // on swipe the active item will be positioned from [-width, 0]
        // interpolate offset for smooth animation
        float progress = mInterpolator.getInterpolation(left * -1 / (float) width);

        drawHighlights(c, indicatorStartX, indicatorPosY, activePosition, progress);
    }

    /**
     * Draw inactive indicators.
     *
     * @param c               the c
     * @param indicatorStartX the indicator start x
     * @param indicatorPosY   the indicator pos y
     * @param itemCount       the item count
     */
    private void drawInactiveIndicators(@NonNull Canvas c, float indicatorStartX, float indicatorPosY, int itemCount) {
        mPaint.setColor(colorDefault);

        // width of item indicator including padding
        final float itemWidth = dotSize + dotPadding;

        float start = indicatorStartX;
        for (int i = 0; i < itemCount; i++) {

            c.drawCircle(start, indicatorPosY, dotSize / 2F, mPaint);

            start += itemWidth;
        }
    }

    /**
     * Draw highlights.
     *
     * @param c                 the c
     * @param indicatorStartX   the indicator start x
     * @param indicatorPosY     the indicator pos y
     * @param highlightPosition the highlight position
     * @param progress          the progress
     */
    private void drawHighlights(@NonNull Canvas c, float indicatorStartX, float indicatorPosY,
                                int highlightPosition, float progress) {
        mPaint.setColor(colorActive);

        // width of item indicator including padding
        final float itemWidth = dotSize + dotPadding;

        float highlightStart = indicatorStartX + itemWidth * highlightPosition;
        if (progress == 0F) {
            // no swipe, draw a normal indicator

            c.drawCircle(highlightStart, indicatorPosY, dotSize / 2F, mPaint);

        } else {
            // calculate partial highlight
            float partialLength = dotSize * progress + dotPadding * progress;

            c.drawCircle(highlightStart + partialLength, indicatorPosY, dotSize / 2F, mPaint);
        }
    }

    /**
     * Gets item offsets.
     *
     * @param outRect the out rect
     * @param view    the view
     * @param parent  the parent
     * @param state   the state
     */
    @Override
    public void getItemOffsets(@NonNull Rect outRect, @NonNull View view, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
        super.getItemOffsets(outRect, view, parent, state);
        outRect.bottom = 0;
    }
}

/**
 * The type Auto scroll to timer.
 */
class autoScrollToTimer {

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    /**
     * The Position.
     */
    private int position = 0;

    /**
     * Instantiates a new Auto scroll to timer.
     *
     * @param recyclerView the recycler view
     * @param TimeDisplay  the time display
     */
    public autoScrollToTimer(@NonNull RecyclerView recyclerView, int TimeDisplay) {
        TimeDisplay = TimeDisplay * 1000;
        int finalTimeDisplay = TimeDisplay;
        Runnable runnable = new Runnable() {
            @Override
            public void run() {
                position++;
                fonctionCallHandlerSecure.runOnUiThread(() -> {
                    if (recyclerView.getAdapter().getItemCount() == position) {
                        position = 0;
                        recyclerView.smoothScrollToPosition(0);
                    } else {
                        recyclerView.smoothScrollToPosition(position);
                    }
                });
                mHandler.postDelayed(this, finalTimeDisplay);
            }
        };
        if (recyclerView != null && recyclerView.getAdapter() != null && recyclerView.getAdapter().getItemCount() > 1) {
            mHandler.postDelayed(runnable, TimeDisplay);
        }
    }
}
