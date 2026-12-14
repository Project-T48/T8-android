package com.project_t48.t8.chat;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A photo the author draws on before sending it (HiF FORMATS.md, « photo annotée »): the photo fitted in the view,
 * the strokes kept in the photo's own pixels so {@link #flatten()} lays them at full size. T8 sends the flattened
 * photo: the reader gets an ordinary image.
 */
public final class AnnotateView extends View {

    /** One stroke: its path in the photo's pixels, its colour, its width in the photo's pixels. */
    private record Stroke(Path path, int color, float width) {
    }

    /** The width of a stroke on screen, in dp. */
    private static final float STROKE_DP = 5f;

    private final List<Stroke> strokes = new ArrayList<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint photoPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Matrix toScreen = new Matrix();
    private final Matrix toPhoto = new Matrix();
    private final float[] point = new float[2];
    @Nullable
    private Bitmap photo;
    @Nullable
    private Stroke drawing;
    private int color = 0xFFFFFFFF;

    public AnnotateView(@NonNull Context context) {
        super(context);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        setContentDescription(context.getString(com.project_t48.t8.R.string.format_annotate_description));
    }

    public void setPhoto(@NonNull Bitmap bitmap) {
        photo = bitmap;
        strokes.clear();
        fit();
        invalidate();
    }

    public void setColor(int chosen) {
        color = chosen;
    }

    /** Takes the last stroke back. */
    public void undo() {
        if (strokes.isEmpty()) return;
        strokes.remove(strokes.size() - 1);
        invalidate();
    }

    public boolean drawn() {
        return !strokes.isEmpty();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        fit();
    }

    /** The photo fitted in the view, centred. */
    private void fit() {
        final Bitmap shown = photo;
        if (shown == null || getWidth() == 0 || getHeight() == 0) return;
        toScreen.setRectToRect(new RectF(0, 0, shown.getWidth(), shown.getHeight()),
                new RectF(0, 0, getWidth(), getHeight()), Matrix.ScaleToFit.CENTER);
        toScreen.invert(toPhoto);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(@NonNull MotionEvent event) {
        if (photo == null) return false;
        point[0] = event.getX();
        point[1] = event.getY();
        toPhoto.mapPoints(point);
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN -> {
                getParent().requestDisallowInterceptTouchEvent(true);
                final Path path = new Path();
                path.moveTo(point[0], point[1]);
                // a dot drawn by a tap still shows
                path.lineTo(point[0] + 0.1f, point[1]);
                drawing = new Stroke(path, color, toPhoto.mapRadius(STROKE_DP * getResources().getDisplayMetrics().density));
                strokes.add(drawing);
            }
            case MotionEvent.ACTION_MOVE -> {
                if (drawing != null) drawing.path().lineTo(point[0], point[1]);
            }
            case MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                drawing = null;
                getParent().requestDisallowInterceptTouchEvent(false);
            }
            default -> {
            }
        }
        invalidate();
        return true;
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        final Bitmap shown = photo;
        if (shown == null) return;
        canvas.save();
        canvas.concat(toScreen);
        canvas.drawBitmap(shown, 0, 0, photoPaint);
        drawStrokes(canvas);
        canvas.restore();
    }

    private void drawStrokes(@NonNull Canvas canvas) {
        for (Stroke stroke : strokes) {
            paint.setColor(stroke.color());
            paint.setStrokeWidth(stroke.width());
            canvas.drawPath(stroke.path(), paint);
        }
    }

    /** The photo with its strokes, at the photo's size; {@code null} without a photo. */
    @Nullable
    public Bitmap flatten() {
        final Bitmap shown = photo;
        if (shown == null) return null;
        final Bitmap flat = shown.copy(Bitmap.Config.ARGB_8888, true);
        drawStrokes(new Canvas(flat));
        return flat;
    }
}
