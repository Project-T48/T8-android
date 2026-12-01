package com.project_t48.t8.design;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;

/**
 * T9's graded scale ({@code dataDisplay.css}, « GRADED SCALE »): a round bar going from a soft ambiance to the full
 * ambiance, and a marker where a value stands on it, filled with the glass and ringed with the text colour. Used for the
 * mean of a scale (part 8; owner, 2026-12-01: « la moyenne sur la barre graduée de T9 »).
 */
public class GradedBar extends View {

    /** As T9: a bar of 10 px, a marker of 18 px with a ring of 3 px. */
    private static final float BAR_DP = 10f;
    private static final float MARKER_DP = 18f;
    private static final float RING_DP = 3f;
    /** The start of the gradient, as T9's {@code --accent-soft}. */
    private static final int SOFT_ALPHA = 0x40;

    private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF track = new RectF();
    private final float density;
    private float position;

    public GradedBar(@NonNull Context context) {
        this(context, null);
    }

    public GradedBar(@NonNull Context context, @Nullable AttributeSet attributes) {
        super(context, attributes);
        density = context.getResources().getDisplayMetrics().density;
        final Look look = Look.of(context);
        fill.setColor(look.color(R.color.v2_glass_strong));
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(RING_DP * density);
        ring.setColor(look.color(R.color.v2_text));
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    /** Where the marker stands, from 0 (the start) to 1 (the end). */
    public void setPosition(float position) {
        this.position = Math.max(0f, Math.min(1f, position));
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        final int height = Math.round((MARKER_DP + RING_DP) * density) + getPaddingTop() + getPaddingBottom();
        setMeasuredDimension(getDefaultSize(getSuggestedMinimumWidth(), widthMeasureSpec),
                resolveSize(height, heightMeasureSpec));
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        final int accent = Look.of(getContext()).ambiance().accent();
        final float radius = (MARKER_DP + RING_DP) * density / 2f;
        final float middle = height / 2f;
        final float half = BAR_DP * density / 2f;
        // the marker never leaves the view: the bar starts and ends half a marker in
        track.set(getPaddingStart() + radius, middle - half, width - getPaddingEnd() - radius, middle + half);
        bar.setShader(new LinearGradient(track.left, 0, track.right, 0, Ambiance.withAlpha(accent, SOFT_ALPHA), accent,
                Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        if (track.width() <= 0) return;
        canvas.drawRoundRect(track, track.height() / 2f, track.height() / 2f, bar);
        final boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        final float x = rtl ? track.right - position * track.width() : track.left + position * track.width();
        final float radius = MARKER_DP * density / 2f;
        canvas.drawCircle(x, track.centerY(), radius, fill);
        canvas.drawCircle(x, track.centerY(), radius, ring);
    }
}
