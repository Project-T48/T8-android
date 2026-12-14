package com.project_t48.t8.chat;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The wave of a voice note (HiF FORMATS.md): one rounded bar per peak, the played part in the ambiance, the rest in a
 * pale white. While recording, the bars of the last samples scroll in from the right.
 */
public final class WaveBars extends View {

    private final Paint played = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rest = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bar = new RectF();
    private List<Integer> peaks = new ArrayList<>();
    /** The share already played, 0 to 1. */
    private float progress;

    public WaveBars(@NonNull Context context, int accent) {
        super(context);
        played.setColor(accent);
        rest.setColor(0x99FFFFFF);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    /** The peaks to draw, 0 to 100. */
    public void setPeaks(@Nullable List<Integer> values) {
        peaks = values == null ? new ArrayList<>() : new ArrayList<>(values);
        invalidate();
    }

    public void setProgress(float share) {
        final float clamped = Math.max(0f, Math.min(1f, share));
        if (clamped == progress) return;
        progress = clamped;
        invalidate();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        final int count = peaks.size();
        if (count == 0) return;
        final float width = getWidth() - getPaddingLeft() - getPaddingRight();
        final float height = getHeight() - getPaddingTop() - getPaddingBottom();
        final float step = width / count;
        final float thickness = Math.max(2f, step * 0.6f);
        final float middle = getPaddingTop() + height / 2f;
        final float radius = thickness / 2f;
        for (int i = 0; i < count; i++) {
            final Integer peak = peaks.get(i);
            final float share = Math.max(0.06f, (peak == null ? 0 : peak) / 100f);
            final float half = height * share / 2f;
            final float left = getPaddingLeft() + i * step + (step - thickness) / 2f;
            bar.set(left, middle - half, left + thickness, middle + half);
            canvas.drawRoundRect(bar, radius, radius, (i + 0.5f) / count <= progress ? played : rest);
        }
    }
}
