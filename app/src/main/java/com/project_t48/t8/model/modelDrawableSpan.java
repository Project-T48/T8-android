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
 *  androidx.annotation.NonNull
 *  androidx.annotation.Nullable
 */
package com.project_t48.t8.model;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.text.style.ImageSpan;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Objects;

public final class modelDrawableSpan
        extends ImageSpan {
    private final boolean useTextAlpha;
    private int paddingStart;
    private int paddingEnd;

    public modelDrawableSpan(@NonNull Drawable drawable, int paddingStart, int paddingEnd, boolean useTextAlpha) {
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

    public int getSize(@NonNull Paint paint, @NonNull CharSequence text, int start, int end, @Nullable Paint.FontMetricsInt fontMetricsInt) {
        Drawable drawable = getDrawable();
        Rect rect = drawable.getBounds();

        // the measuring may be done without metrics (Layout.getDesiredWidth): there is then nothing to adjust
        if (fontMetricsInt != null) {
            Paint.FontMetricsInt fmPaint = paint.getFontMetricsInt();
            int lineHeight = fmPaint.bottom - fmPaint.top;
            int drHeight = rect.bottom - rect.top;
            // an image taller than the line enlarges the line, on both sides; without this it was cropped. The
            // parameter is what gets modified: paint.getFontMetricsInt() only returns a copy of it.
            if (drHeight > lineHeight) {
                int centerY = fmPaint.top + lineHeight / 2;
                fontMetricsInt.ascent = centerY - drHeight / 2;
                fontMetricsInt.top = fontMetricsInt.ascent;
                fontMetricsInt.descent = centerY + drHeight / 2;
                fontMetricsInt.bottom = fontMetricsInt.descent;
            }
        }

        return rect.width() + this.paddingStart + this.paddingEnd;
    }

    public void draw(@NonNull Canvas canvas, @NonNull CharSequence text, int start, int end, float x, int top, int y, int bottom, @NonNull Paint paint) {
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
