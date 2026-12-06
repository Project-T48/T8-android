package com.project_t48.t8.design;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * A surface of v2 glass (HiF INTERFACE-V2-PARTIES.md §5): a translucent fill, an optional tint of the ambiance, the
 * grain, and a 1 dp hairline, all within the same rounded outline. Built by {@link Look}, never with colours of its own.
 *
 * <p>The grain is drawn in code, clipped to the rounded outline: a tiled bitmap in a layer list would spill out of the
 * corners.
 */
public final class GlassDrawable extends Drawable {

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint grain = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint highlight = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float highlightWidth;
    private int highlightAlpha;
    @Nullable
    private Path highlightPath;
    private final RectF rect = new RectF();
    private final float radius;
    private final float strokeWidth;
    private final boolean hasTint;
    private final boolean hasGrain;
    private final int fillAlpha, tintAlpha, strokeAlpha;
    private int alpha = 255;
    /** What the glass was built from, for its copies ({@link #getConstantState}). */
    private final int fillColor, tintColor, strokeColor;
    private final float rawStrokeWidth;
    @Nullable
    private final Shader grainShader;
    private int highlightColor;

    /**
     * @param fillColor   the glass
     * @param tintColor   laid over the glass (0 for none)
     * @param grainShader the grain tile, repeated ({@code null} for none)
     * @param strokeColor the hairline (0 for none)
     * @param strokeWidth the hairline's width, in pixels
     * @param radius      the corner radius, in pixels; larger than half the height, the surface is a pill
     */
    GlassDrawable(int fillColor, int tintColor, @Nullable Shader grainShader, int strokeColor, float strokeWidth,
                  float radius) {
        this.fillColor = fillColor;
        this.tintColor = tintColor;
        this.strokeColor = strokeColor;
        this.rawStrokeWidth = strokeWidth;
        this.grainShader = grainShader;
        fill.setColor(fillColor);
        tint.setColor(tintColor);
        stroke.setColor(strokeColor);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(strokeWidth);
        this.strokeWidth = strokeColor != 0 ? strokeWidth : 0f;
        this.radius = radius;
        hasTint = tintColor != 0;
        hasGrain = grainShader != null;
        if (grainShader != null) grain.setShader(grainShader);
        fillAlpha = fill.getAlpha();
        tintAlpha = tint.getAlpha();
        strokeAlpha = stroke.getAlpha();
    }

    /**
     * Adds the light along the top inner edge of the glass ({@code --shadow-hairline} of the T9 design system: an inset
     * line of {@code width} pixels, following the rounded corners).
     */
    @NonNull
    GlassDrawable highlight(int color, float width) {
        highlightColor = color;
        highlight.setColor(color);
        highlightAlpha = highlight.getAlpha();
        highlightWidth = color != 0 ? width : 0f;
        highlightPath = null;
        invalidateSelf();
        return this;
    }

    @Override
    protected void onBoundsChange(@NonNull Rect bounds) {
        super.onBoundsChange(bounds);
        highlightPath = null;
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        final Rect bounds = getBounds();
        if (bounds.isEmpty()) return;
        final float half = strokeWidth / 2f;
        rect.set(bounds.left + half, bounds.top + half, bounds.right - half, bounds.bottom - half);
        final float r = cornerRadius(bounds);
        canvas.drawRoundRect(rect, r, r, fill);
        if (hasTint) canvas.drawRoundRect(rect, r, r, tint);
        if (hasGrain) canvas.drawRoundRect(rect, r, r, grain);
        if (highlightWidth > 0f) canvas.drawPath(highlightPath(bounds, r), highlight);
        if (strokeWidth > 0f) canvas.drawRoundRect(rect, r, r, stroke);
    }

    /** The top crescent: the outline minus the same outline moved down by the highlight's width. */
    @NonNull
    private Path highlightPath(@NonNull Rect bounds, float r) {
        if (highlightPath == null) {
            final Path outer = new Path();
            outer.addRoundRect(new RectF(bounds), r, r, Path.Direction.CW);
            final Path lower = new Path();
            final RectF moved = new RectF(bounds);
            moved.offset(0f, highlightWidth);
            lower.addRoundRect(moved, r, r, Path.Direction.CW);
            outer.op(lower, Path.Op.DIFFERENCE);
            highlightPath = outer;
        }
        return highlightPath;
    }

    private float cornerRadius(@NonNull Rect bounds) {
        return Math.min(radius, Math.min(bounds.width(), bounds.height()) / 2f);
    }

    /** The rounded outline: a view clips its content to it ({@code clipToOutline}), the wave of a window included. */
    @Override
    public void getOutline(@NonNull Outline outline) {
        final Rect bounds = getBounds();
        outline.setRoundRect(bounds, cornerRadius(bounds));
        outline.setAlpha(alpha / 255f);
    }

    @Override
    public void setAlpha(int alpha) {
        this.alpha = alpha;
        fill.setAlpha(fillAlpha * alpha / 255);
        tint.setAlpha(tintAlpha * alpha / 255);
        stroke.setAlpha(strokeAlpha * alpha / 255);
        highlight.setAlpha(highlightAlpha * alpha / 255);
        grain.setAlpha(alpha);
        invalidateSelf();
    }

    @Override
    public int getAlpha() {
        return alpha;
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        fill.setColorFilter(colorFilter);
        tint.setColorFilter(colorFilter);
        stroke.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @SuppressWarnings("deprecation")
    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }

    /**
     * A copy of this glass: a ripple around it is copied when a view tints its background, and a glass without a copy
     * made Android write « Invalid drawable added to LayerDrawable! » for each action of a window (bug of 2026-12-06).
     */
    @NonNull
    @Override
    public ConstantState getConstantState() {
        return new Copy();
    }

    private final class Copy extends ConstantState {

        @NonNull
        @Override
        public Drawable newDrawable() {
            final GlassDrawable copy = new GlassDrawable(fillColor, tintColor, grainShader, strokeColor, rawStrokeWidth,
                    radius);
            if (highlightWidth > 0f) copy.highlight(highlightColor, highlightWidth);
            copy.setAlpha(alpha);
            return copy;
        }

        @Override
        public int getChangingConfigurations() {
            return 0;
        }
    }
}
