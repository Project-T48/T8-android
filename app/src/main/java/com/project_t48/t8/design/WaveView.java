package com.project_t48.t8.design;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * The wave at the head of a v2 window (owner, 2026-11-30: « une courbe (vague) à la teinte de l'ambiance en tête,
 * surmontée d'une surface en verre fortement grainé »): the ambiance, strong at the top, fading towards a curved edge,
 * grained like the glass. The window's title sits on it, in its pill. Decoration only: it says nothing to a screen
 * reader.
 */
public final class WaveView extends View {

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint grain = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private int top, edge;

    public WaveView(@NonNull Context context) {
        this(context, null);
    }

    public WaveView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        if (isInEditMode()) return;
        final Look look = Look.of(context);
        colors(look.ambiance().waveTop(), look.ambiance().waveEdge());
        grain.setShader(look.grain());
    }

    /** The colours of the wave: the ambiance by default, the error colour for a window that tells an error. */
    public void colors(int top, int edge) {
        this.top = top;
        this.edge = edge;
        updateShader(getHeight());
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        final float width = w;
        final float height = h;
        path.reset();
        path.moveTo(0f, 0f);
        path.lineTo(width, 0f);
        path.lineTo(width, height * 0.58f);
        // one smooth swell: high on the right, dipping in the middle, back up on the left (as on the boards)
        path.cubicTo(width * 0.70f, height * 0.36f, width * 0.34f, height * 1.04f, 0f, height * 0.78f);
        path.close();
        updateShader(h);
    }

    private void updateShader(int height) {
        if (height <= 0) return;
        fill.setShader(new LinearGradient(0f, 0f, 0f, height, top, edge, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawPath(path, fill);
        if (grain.getShader() != null) canvas.drawPath(path, grain);
    }
}
