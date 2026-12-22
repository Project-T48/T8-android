package com.project_t48.t8.fonction;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.Nullable;

import com.project_t48.t8.design.Ambiance;
import com.project_t48.t8.design.Look;

/**
 * The « typing » indicator of a presence row: four dots that bounce in turn. UI v2 part 5: small round dots in the
 * ambiance, fading from the first to the last (the colour stays thin), inside the round micro-card of the line.
 *
 * <h2>Why not a web page</h2>
 * The row displayed the same animation through a {@code WebView} loading a page from the assets, one per bubble (two
 * per row, creator and friend), never destroyed: each costs several megabytes, a rendering thread and the loading of
 * the page at each binding (AF-08 of the report). This view only keeps four colours and an animator.
 *
 * <h2>Life cycle</h2>
 * The animation runs as long as the view is attached to a visible window, and stops otherwise: a row recycled or off
 * the screen consumes nothing. When the phone turns animations off (accessibility setting), the squares stay still.
 */
public class TypingIndicatorView extends View {

    /**
     * The squares, in order, from the largest to the smallest.
     */
    private static final float[] SIZES_DP = {7f, 6f, 5f, 4f};
    private static final int COUNT = SIZES_DP.length;
    /**
     * The time of a full round, for the four squares.
     */
    private static final long PERIOD_MS = 900L;
    /**
     * The height of the bounce, in dp.
     */
    private static final float BOUNCE_DP = 6f;
    private static final float WIDTH_DP = 44f;
    private static final float HEIGHT_DP = 16f;
    /** The opacity of each dot, from the first to the last. */
    private static final int[] ALPHAS = {0xFF, 0xD0, 0xA0, 0x70};

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF square = new RectF();
    private final int[] colors = new int[COUNT];
    private final float density;
    @Nullable
    private ValueAnimator animator;
    /**
     * Where the round is, from 0 to 1.
     */
    private float phase;

    public TypingIndicatorView(Context context) {
        this(context, null);
    }

    public TypingIndicatorView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        density = context.getResources().getDisplayMetrics().density;
        final int accent = Look.of(context).ambiance().accent();
        for (int i = 0; i < COUNT; i++) colors[i] = Ambiance.withAlpha(accent, ALPHAS[i]);
    }

    /**
     * The height of square {@code index} at time {@code phase}, from 0 (resting) to 1 (at the highest).
     *
     * <p>Each square bounces once per round, a quarter of a round after the previous one: the wave crosses the row
     * from left to right. Separated from the drawing so that this contract can be checked without a screen (hence
     * without a device).
     */
    static float lift(float phase, int index, int count) {
        float t = phase - (float) index / count;
        t -= (float) Math.floor(t);
        return (float) Math.abs(Math.sin(Math.PI * t));
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        setMeasuredDimension(
                resolveSize(Math.round(WIDTH_DP * density) + getPaddingLeft() + getPaddingRight(), widthMeasureSpec),
                resolveSize(Math.round(HEIGHT_DP * density) + getPaddingTop() + getPaddingBottom(), heightMeasureSpec));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        final float bounce = BOUNCE_DP * density;
        final float baseline = getHeight() - getPaddingBottom();
        // the squares fit side by side, spread over the usable width
        final float usable = getWidth() - getPaddingLeft() - getPaddingRight();
        final float slot = usable / COUNT;

        for (int i = 0; i < COUNT; i++) {
            final float size = SIZES_DP[i] * density;
            final float left = getPaddingLeft() + slot * i + (slot - size) / 2f;
            final float bottom = baseline - bounce * lift(phase, i, COUNT);
            square.set(left, bottom - size, left + size, bottom);
            paint.setColor(colors[i]);
            canvas.drawRoundRect(square, size / 2f, size / 2f, paint);
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        updateAnimation();
    }

    @Override
    protected void onDetachedFromWindow() {
        stopAnimation();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        updateAnimation();
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        updateAnimation();
    }

    private void updateAnimation() {
        if (isAttachedToWindow() && getWindowVisibility() == VISIBLE && isShown()
                && ValueAnimator.areAnimatorsEnabled()) {
            startAnimation();
        } else {
            stopAnimation();
        }
    }

    private void startAnimation() {
        if (animator != null) return;

        final ValueAnimator started = ValueAnimator.ofFloat(0f, 1f);
        started.setDuration(PERIOD_MS);
        started.setInterpolator(new LinearInterpolator());
        started.setRepeatCount(ValueAnimator.INFINITE);
        started.addUpdateListener(a -> {
            phase = (float) a.getAnimatedValue();
            invalidate();
        });
        animator = started;
        started.start();
    }

    private void stopAnimation() {
        if (animator == null) return;

        animator.cancel();
        animator = null;
    }
}
