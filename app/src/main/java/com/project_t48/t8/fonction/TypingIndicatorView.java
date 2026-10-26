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
import androidx.core.content.ContextCompat;

import com.project_t48.t8.R;

/**
 * L'indicateur « en train d'écrire » d'une ligne de présence : quatre carrés de couleur qui
 * rebondissent à tour de rôle.
 *
 * <h2>Pourquoi pas une page web</h2>
 * La ligne affichait la même animation par une {@code WebView} chargeant une page des assets, une
 * par bulle (deux par ligne, créateur et ami), jamais détruites : chacune coûte plusieurs mégaoctets,
 * un fil de rendu et le chargement de la page à chaque liaison (AF-08 du rapport). Cette vue ne
 * garde que quatre couleurs et un animateur.
 *
 * <h2>Cycle de vie</h2>
 * L'animation tourne tant que la vue est attachée à une fenêtre visible, et s'arrête sinon : une
 * ligne recyclée ou sortie de l'écran ne consomme rien. Quand le téléphone coupe les animations
 * (réglage d'accessibilité), les carrés restent immobiles.
 */
public class TypingIndicatorView extends View {

    /**
     * Les carrés, dans l'ordre, du plus grand au plus petit.
     */
    private static final float[] SIZES_DP = {14f, 12f, 10f, 8f};
    private static final int COUNT = SIZES_DP.length;
    /**
     * Le temps d'un tour complet, pour les quatre carrés.
     */
    private static final long PERIOD_MS = 900L;
    /**
     * La hauteur du rebond, en dp.
     */
    private static final float BOUNCE_DP = 14f;
    private static final float RADIUS_DP = 2f;
    private static final float WIDTH_DP = 120f;
    private static final float HEIGHT_DP = 40f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF square = new RectF();
    private final int[] colors = new int[COUNT];
    private final float density;
    @Nullable
    private ValueAnimator animator;
    /**
     * Où en est le tour, de 0 à 1.
     */
    private float phase;

    public TypingIndicatorView(Context context) {
        this(context, null);
    }

    public TypingIndicatorView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        density = context.getResources().getDisplayMetrics().density;
        // les couleurs de l'animation d'origine, prises dans la palette de l'application
        colors[0] = ContextCompat.getColor(context, R.color.color_Light_Green);
        colors[1] = ContextCompat.getColor(context, R.color.color_Blue_Dark);
        colors[2] = ContextCompat.getColor(context, R.color.color_Red_Dark);
        colors[3] = ContextCompat.getColor(context, R.color.color_Blue_Grey_var_4);
    }

    /**
     * La hauteur du carré {@code index} au temps {@code phase}, de 0 (posé) à 1 (au plus haut).
     *
     * <p>Chaque carré rebondit une fois par tour, décalé d'un quart de tour du précédent : l'onde
     * traverse la rangée de gauche à droite. Séparée du dessin pour que ce contrat se vérifie sans
     * écran (donc sans appareil).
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
        final float radius = RADIUS_DP * density;
        final float baseline = getHeight() - getPaddingBottom();
        // les carrés tiennent côte à côte, répartis sur la largeur utile
        final float usable = getWidth() - getPaddingLeft() - getPaddingRight();
        final float slot = usable / COUNT;

        for (int i = 0; i < COUNT; i++) {
            final float size = SIZES_DP[i] * density;
            final float left = getPaddingLeft() + slot * i + (slot - size) / 2f;
            final float bottom = baseline - bounce * lift(phase, i, COUNT);
            square.set(left, bottom - size, left + size, bottom);
            paint.setColor(colors[i]);
            canvas.drawRoundRect(square, radius, radius, paint);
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
