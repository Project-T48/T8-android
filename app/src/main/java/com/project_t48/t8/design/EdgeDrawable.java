package com.project_t48.t8.design;

import android.animation.ValueAnimator;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * The box of a v2 field, with the lit edge of the T9 design system (vaadinUi base.css §10 and form.css; owner,
 * 2026-11-30): at rest a plain border; while the field has the keyboard, two lights (blue and red) chase each other
 * around it with dark gaps between them, one turn in 3 s, and a soft glow inside the border pulses; an invalid field
 * has a steady red edge; a disabled one is pale, with its plain border. Nothing moves when the user removed the
 * animations: the lights stand still.
 */
public final class EdgeDrawable extends Drawable implements Animatable, Runnable {

    /** One turn of the lights while the field is being typed in (T9 --edge-focus-duration). */
    static final long TURN_MS = 3000L;
    /** The angle the lights start from (T9 --edge-angle initial value). */
    static final float START_ANGLE = 200f;
    /** Lights, fades and gaps of a turn, in degrees (T9: light 100, fade 20, gap 40): 2 × 100 + 4 × 20 + 2 × 40. */
    static final float LIGHT = 100f, FADE = 20f, GAP = 40f;
    /** The glow's two halves start there (form.css: conic-gradient from 45deg). */
    static final float GLOW_ANGLE = 45f;
    /** The glow pulses between these opacities (T9 --edge-glow-min, --edge-glow-max). */
    static final float GLOW_MIN = .45f, GLOW_MAX = .8f;
    private static final long FRAME_MS = 16L;
    /** Half opacity, for a disabled field (form.css). */
    private static final int DISABLED_ALPHA = 0x80;

    /** What the edge shows. */
    public enum State {
        /** A plain border. */
        REST,
        /** The field has the keyboard: the lights turn. */
        LIT,
        /** A steady red edge. */
        INVALID
    }

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Path clip = new Path();
    private final Matrix matrix = new Matrix();
    private final int light1, light2, invalid;
    private final float edge, radius, glowWidth;
    @Nullable
    private SweepGradient ringShader, glowShader;
    private State state = State.REST;
    private boolean enabled = true;
    private boolean running;
    private long litSince;

    EdgeDrawable(int fillColor, int restColor, int light1, int light2, int invalidColor, float edge, float radius) {
        fill.setColor(fillColor);
        border.setColor(restColor);
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(edge);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(edge);
        glowWidth = edge * 3f;
        glow.setStyle(Paint.Style.STROKE);
        glow.setStrokeWidth(glowWidth);
        glow.setMaskFilter(new BlurMaskFilter(edge * 1.5f, BlurMaskFilter.Blur.NORMAL));
        this.light1 = light1;
        this.light2 = light2;
        this.invalid = invalidColor;
        this.edge = edge;
        this.radius = radius;
    }

    /** Shows {@code state}: the lights run only while the field is lit. */
    public void setState(@NonNull State state) {
        if (this.state == state) return;
        this.state = state;
        if (state == State.LIT) {
            litSince = SystemClock.uptimeMillis();
            start();
        } else {
            stop();
        }
        invalidateSelf();
    }

    /** Follows the field: disabled, its box is pale and nothing turns. */
    @Override
    public boolean isStateful() {
        return true;
    }

    @Override
    protected boolean onStateChange(@NonNull int[] states) {
        boolean now = false;
        for (int each : states) now |= each == android.R.attr.state_enabled;
        if (now == enabled) return false;
        enabled = now;
        if (enabled) start();
        else stop();
        invalidateSelf();
        return true;
    }

    @NonNull
    public State state() {
        return state;
    }

    @Override
    protected void onBoundsChange(@NonNull Rect bounds) {
        super.onBoundsChange(bounds);
        final float cx = bounds.exactCenterX(), cy = bounds.exactCenterY();
        // the two lights with their gaps (base.css §10 --edge-stops), and the glow's halves (form.css)
        ringShader = new SweepGradient(cx, cy, ringColors(light1, light2), ringStops());
        glowShader = new SweepGradient(cx, cy, new int[]{light1, light1, light2, light2, light1},
                new float[]{0f, .25f, .5f, .75f, 1f});
        // a CSS conic gradient starts at the top, Android's sweep at the right: a quarter turn back
        final Matrix glowTurn = new Matrix();
        glowTurn.setRotate(GLOW_ANGLE - 90f, cx, cy);
        glowShader.setLocalMatrix(glowTurn);
        ring.setShader(ringShader);
        glow.setShader(glowShader);
        final float half = edge / 2f;
        rect.set(bounds.left + half, bounds.top + half, bounds.right - half, bounds.bottom - half);
        clip.reset();
        clip.addRoundRect(new RectF(bounds), radius, radius, Path.Direction.CW);
    }

    /** The colours of a turn: light, fade, gap, light, fade, gap, back to the first light. */
    static int[] ringColors(int light1, int light2) {
        final int clear1 = light1 & 0x00FFFFFF, clear2 = light2 & 0x00FFFFFF;
        return new int[]{light1, light1, clear1, clear2, light2, light2, clear2, clear1, light1};
    }

    /** Where each colour of {@link #ringColors} stands on the turn, from 0 to 1. */
    static float[] ringStops() {
        final float[] degrees = {0f, LIGHT, LIGHT + FADE, LIGHT + FADE + GAP, LIGHT + 2 * FADE + GAP,
                2 * LIGHT + 2 * FADE + GAP, 2 * LIGHT + 3 * FADE + GAP, 2 * LIGHT + 3 * FADE + 2 * GAP, 360f};
        final float[] stops = new float[degrees.length];
        for (int i = 0; i < degrees.length; i++) stops[i] = degrees[i] / 360f;
        return stops;
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        final Rect bounds = getBounds();
        if (bounds.isEmpty()) return;
        if (!enabled) {
            final int layer = canvas.saveLayerAlpha(new RectF(bounds), DISABLED_ALPHA);
            canvas.drawRoundRect(rect, radius, radius, fill);
            canvas.drawRoundRect(rect, radius, radius, border);
            canvas.restoreToCount(layer);
            return;
        }
        canvas.drawRoundRect(rect, radius, radius, fill);
        switch (state) {
            case REST -> canvas.drawRoundRect(rect, radius, radius, border);
            case INVALID -> {
                ring.setShader(null);
                ring.setColor(invalid);
                canvas.drawRoundRect(rect, radius, radius, ring);
                ring.setShader(ringShader);
            }
            case LIT -> drawLit(canvas, bounds);
        }
        if (running) scheduleSelf(this, SystemClock.uptimeMillis() + FRAME_MS);
    }

    private void drawLit(@NonNull Canvas canvas, @NonNull Rect bounds) {
        final long elapsed = running ? SystemClock.uptimeMillis() - litSince : 0L;
        final float angle = START_ANGLE + 360f * (elapsed % TURN_MS) / TURN_MS;
        matrix.setRotate(angle - 90f, bounds.exactCenterX(), bounds.exactCenterY());
        if (ringShader != null) ringShader.setLocalMatrix(matrix);
        // the glow, inside the border only, pulsing twice a turn
        final double half = (elapsed % TURN_MS) / (TURN_MS / 2d);
        final double linear = half <= 1d ? half : 2d - half;
        final float pulse = running ? (float) (linear * linear * (3d - 2d * linear)) : 1f;
        glow.setAlpha(Math.round(255 * (GLOW_MIN + (GLOW_MAX - GLOW_MIN) * pulse)));
        canvas.save();
        canvas.clipPath(clip);
        canvas.drawRoundRect(rect, radius, radius, glow);
        canvas.restore();
        canvas.drawRoundRect(rect, radius, radius, ring);
    }

    @Override
    public void run() {
        invalidateSelf();
    }

    @Override
    public void start() {
        if (running || !enabled || state != State.LIT || !ValueAnimator.areAnimatorsEnabled()) return;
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

    @Override
    public boolean setVisible(boolean visible, boolean restart) {
        final boolean changed = super.setVisible(visible, restart);
        if (visible) start();
        else stop();
        return changed;
    }

    @Override
    public void setAlpha(int alpha) {
        fill.setAlpha(alpha);
        border.setAlpha(alpha);
        ring.setAlpha(alpha);
        invalidateSelf();
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        fill.setColorFilter(colorFilter);
        border.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @SuppressWarnings("deprecation")
    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
