package com.project_t48.t8.chat;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.annotation.NonNull;

/**
 * Before then after (HiF FORMATS.md): the two photos one over the other, the « after » cut at a slider the reader
 * drags across; a line and a round handle mark it. The drag keeps the list of the media from scrolling under it.
 */
public final class BeforeAfterView extends FrameLayout {

    private final ImageView before;
    private final ImageView after;
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint handle = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect clip = new Rect();
    /** Where the slider stands, 0 (all « after ») to 1 (all « before »). */
    private float split = 0.5f;

    public BeforeAfterView(@NonNull Context context, int accent) {
        super(context);
        before = image(context);
        after = image(context);
        addView(before, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        addView(after, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        line.setColor(0xFFFFFFFF);
        line.setStrokeWidth(3 * context.getResources().getDisplayMetrics().density);
        handle.setColor(accent);
        ring.set(line);
        ring.setStyle(Paint.Style.STROKE);
        setWillNotDraw(false);
        setContentDescription(context.getString(com.project_t48.t8.R.string.format_before_after_description));
    }

    @NonNull
    private static ImageView image(@NonNull Context context) {
        final ImageView view = new ImageView(context);
        view.setScaleType(ImageView.ScaleType.CENTER_CROP);
        view.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        return view;
    }

    @NonNull
    public ImageView before() {
        return before;
    }

    @NonNull
    public ImageView after() {
        return after;
    }

    /** Back to the middle: a recycled row does not keep the slider of another message. */
    public void reset() {
        split = 0.5f;
        cut();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        cut();
    }

    /** The « before » shows left of the slider, the « after » right of it. */
    private void cut() {
        final int x = Math.round(getWidth() * split);
        clip.set(x, 0, getWidth(), getHeight());
        after.setClipBounds(clip);
        invalidate();
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(@NonNull MotionEvent event) {
        if (getWidth() <= 0) return false;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                getParent().requestDisallowInterceptTouchEvent(true);
                split = Math.max(0f, Math.min(1f, event.getX() / getWidth()));
                cut();
                return true;
            }
            case MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                getParent().requestDisallowInterceptTouchEvent(false);
                return true;
            }
            default -> {
                return true;
            }
        }
    }

    @Override
    protected void dispatchDraw(@NonNull Canvas canvas) {
        super.dispatchDraw(canvas);
        final float x = getWidth() * split;
        canvas.drawLine(x, 0, x, getHeight(), line);
        final float radius = 14 * getResources().getDisplayMetrics().density;
        canvas.drawCircle(x, getHeight() / 2f, radius, handle);
        canvas.drawCircle(x, getHeight() / 2f, radius, ring);
    }
}
