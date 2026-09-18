/*
 * Decompiled with CFR 0.150.
 *
 * Could not load the following classes:
 *  android.graphics.Canvas
 *  android.graphics.Color
 *  android.graphics.Paint
 *  android.graphics.Paint$FontMetricsInt
 *  android.graphics.Rect
 *  android.graphics.drawable.Drawable
 *  android.text.style.ImageSpan
 *  kotlin.Metadata
 *  kotlin.jvm.internal.DefaultConstructorMarker
 *  kotlin.jvm.internal.Intrinsics
 *  org.jetbrains.annotations.NotNull
 *  org.jetbrains.annotations.Nullable
 */
package com.project_t48.t8.model;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.text.style.ImageSpan;

import org.jetbrains.annotations.NotNull;

import java.util.Objects;

public final class modelDrawableSpan
        extends ImageSpan {
    private final boolean useTextAlpha;
    private int paddingStart;
    private int paddingEnd;

    public modelDrawableSpan(@NotNull Drawable drawable, int paddingStart, int paddingEnd, boolean useTextAlpha) {
        super(Objects.requireNonNull(drawable));
        this.paddingStart = paddingStart;
        this.paddingEnd = paddingEnd;
        this.useTextAlpha = useTextAlpha;
    }

    public int getPaddingStart() {
        return this.paddingStart;
    }

    public void setPaddingStart(int n) {
        this.paddingStart = n;
    }

    public int getPaddingEnd() {
        return this.paddingEnd;
    }

    public void setPaddingEnd(int n) {
        this.paddingEnd = n;
    }

    public boolean getUseTextAlpha() {
        return this.useTextAlpha;
    }

    public int getSize(@NotNull Paint paint, @NotNull CharSequence text, int start, int end, @NotNull Paint.FontMetricsInt fontMetricsInt) {
        Drawable drawable = getDrawable();
        Rect rect = drawable.getBounds();
        Paint.FontMetricsInt fmPaint = paint.getFontMetricsInt();

        int lineHeight = fmPaint.bottom - fmPaint.top;
        int drHeight = Math.max(lineHeight, rect.bottom - rect.top);
        int centerY = fmPaint.top + lineHeight / 2;
        fmPaint.ascent = centerY - drHeight / 2;

        return rect.width() + this.paddingStart + this.paddingEnd;
    }

    public void draw(@NotNull Canvas canvas, @NotNull CharSequence text, int start, int end, float x, int top, int y, int bottom, @NotNull Paint paint) {
        Drawable drawable = getDrawable();
        canvas.save();
        Paint.FontMetricsInt fmPaint = paint.getFontMetricsInt();
        int lineHeight = fmPaint.descent - fmPaint.ascent;
        int centerY = y + fmPaint.descent - lineHeight / 2;
        int transY = centerY - drawable.getBounds().height() / 2;
        if (this.paddingStart != 0) {
            canvas.translate(x + (float) this.paddingStart, (float) transY);
        } else {
            canvas.translate(x, (float) transY);
        }
        if (this.useTextAlpha) {
            int colorAlpha = Color.alpha(paint.getColor());
            drawable.setAlpha(colorAlpha);
        }
        drawable.draw(canvas);
        canvas.restore();
    }
}
