package com.project_t48.t8.design;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;

import java.util.List;
import java.util.Random;

/**
 * The page behind every v2 screen, the one of the web interfaces (T9 design system of vaadinUi, base.css §1; owner,
 * 2026-11-30): the page colour, three soft glows (top left, right, bottom) and the coloured bubbles of
 * {@link BlobLayout} at 40 %, whose edges the glass above softens. No grain: in T9 the grain belongs to the glass.
 *
 * <p>Animated, the bubbles drift slowly (the screens of the entry, as the web's {@code @AnimatedBackground} pages); the
 * drawing stops while the screen is hidden and never runs when the user removed the animations.
 */
public final class Backdrop extends Drawable implements Animatable, Runnable {

    /** The opacity of the bubbles (T9 --blob-opacity). */
    static final float BLOB_OPACITY = .4f;
    /** A slow drift needs no more than about 30 images a second. */
    private static final long FRAME_MS = 33L;

    /** A glow: its colour, its centre and its radii as fractions of the page, faded out at 70 % (base.css §1). */
    private record Glow(int color, float x, float y, float rx, float ry) {
    }

    private final int page;
    private final Glow[] glows;
    private final int[] blobColors;
    private final List<BlobLayout.Blob> blobs;
    private final boolean animated;
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint[] blobPaints;
    private final Shader[] glowShaders;
    private final Matrix matrix = new Matrix();
    private final long born = SystemClock.uptimeMillis();
    private boolean running;
    private int alpha = 255;

    private Backdrop(@NonNull Context context, boolean animated, @NonNull Random random) {
        page = context.getColor(R.color.v2_backdrop);
        glows = new Glow[]{
                new Glow(context.getColor(R.color.v2_ambient_1), .08f, .08f, .45f, .40f),
                new Glow(context.getColor(R.color.v2_ambient_2), .92f, .28f, .40f, .40f),
                new Glow(context.getColor(R.color.v2_ambient_3), .50f, 1f, .50f, .45f)};
        blobColors = new int[]{context.getColor(R.color.v2_wave_blue), context.getColor(R.color.v2_wave_red),
                context.getColor(R.color.v2_violet), context.getColor(R.color.v2_wave_green)};
        blobs = BlobLayout.draw(random);
        this.animated = animated && ValueAnimator.areAnimatorsEnabled();
        glowShaders = new Shader[glows.length];
        for (int i = 0; i < glows.length; i++) {
            final int color = glows[i].color();
            glowShaders[i] = new RadialGradient(0f, 0f, 1f, new int[]{color, color & 0x00FFFFFF},
                    new float[]{0f, .7f}, Shader.TileMode.CLAMP);
        }
        // one unit-radius bubble per colour, moved and sized by its matrix: solid to 75 %, then fading (closest-side)
        blobPaints = new Paint[blobs.size()];
        for (int i = 0; i < blobs.size(); i++) {
            final int color = Ambiance.withAlpha(blobColors[blobs.get(i).color()], Math.round(255 * BLOB_OPACITY));
            final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setShader(new RadialGradient(0f, 0f, 1f, new int[]{color, color, color & 0x00FFFFFF},
                    new float[]{0f, .75f, 1f}, Shader.TileMode.CLAMP));
            blobPaints[i] = paint;
        }
    }

    /** The page of {@code context}'s mode, with a new drawing of its bubbles. */
    @NonNull
    public static Backdrop of(@NonNull Context context, boolean animated) {
        return new Backdrop(context, animated, new Random());
    }

    /**
     * Lays the page behind the whole screen of {@code context} (its window's background: under the bars too, and in
     * the frozen copy a v2 window blurs). The screen's own views stay transparent over it.
     */
    @NonNull
    public static Backdrop install(@NonNull Context context, @NonNull View parent, boolean animated) {
        final Backdrop backdrop = of(context, animated);
        parent.setBackground(backdrop);
        if (backdrop.animated) backdrop.start();
        return backdrop;
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        final Rect bounds = getBounds();
        if (bounds.isEmpty()) return;
        final float width = bounds.width();
        final float height = bounds.height();
        canvas.save();
        canvas.translate(bounds.left, bounds.top);
        canvas.drawColor(page);
        for (int i = 0; i < glows.length; i++) {
            final Glow glow = glows[i];
            matrix.setScale(glow.rx() * width, glow.ry() * height);
            matrix.postTranslate(glow.x() * width, glow.y() * height);
            glowShaders[i].setLocalMatrix(matrix);
            glowPaint.setShader(glowShaders[i]);
            canvas.drawRect(0f, 0f, width, height, glowPaint);
        }
        final float vmax = Math.max(width, height) / 100f;
        final double seconds = (SystemClock.uptimeMillis() - born) / 1000d;
        for (int i = 0; i < blobs.size(); i++) {
            final BlobLayout.Blob blob = blobs.get(i);
            final double moved = running ? BlobLayout.progress(blob, seconds) : 0d;
            final float cx = (float) (blob.x() * width + moved * blob.dx() * width / 100d);
            final float cy = (float) (blob.y() * height + moved * blob.dy() * height / 100d);
            final float radius = (float) (blob.size() * vmax / 2f * (1d + moved * (blob.scale() - 1d)));
            matrix.setScale(radius, radius);
            matrix.postTranslate(cx, cy);
            blobPaints[i].getShader().setLocalMatrix(matrix);
            canvas.drawCircle(cx, cy, radius, blobPaints[i]);
        }
        canvas.restore();
        if (running) scheduleSelf(this, SystemClock.uptimeMillis() + FRAME_MS);
    }

    /** The next image of the drift. */
    @Override
    public void run() {
        invalidateSelf();
    }

    @Override
    public void start() {
        if (!animated || running) return;
        running = true;
        invalidateSelf();
    }

    @Override
    public void stop() {
        running = false;
        unscheduleSelf(this);
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    /** Hidden (another screen in front, the phone locked), the drift stops; it goes on when the screen comes back. */
    @Override
    public boolean setVisible(boolean visible, boolean restart) {
        final boolean changed = super.setVisible(visible, restart);
        if (visible) start();
        else stop();
        return changed;
    }

    @Override
    public void setAlpha(int alpha) {
        this.alpha = alpha;
        invalidateSelf();
    }

    @Override
    public int getAlpha() {
        return alpha;
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        // the page keeps its colours
    }

    @SuppressWarnings("deprecation")
    @Override
    public int getOpacity() {
        return PixelFormat.OPAQUE;
    }
}
