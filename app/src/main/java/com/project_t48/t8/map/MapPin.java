package com.project_t48.t8.map;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;

/**
 * The pin of a point, as T9's map draws its marker (map.css; owner, 2026-12-01: « comme la carte du web »): a drop of
 * the ambiance bordered with white, its tip on the point, a soft shadow under it. The same in both modes, as on the web:
 * it is read on the tiles, not on the page.
 */
final class MapPin {

    /** The radius of the drop: half the 24 px of T9's marker. */
    static final float RADIUS_DP = 12f;
    /** The white border, as T9's 3 px. */
    static final float BORDER_DP = 3f;
    /** The blur of the shadow, and the room it gets on the sides and above. */
    static final float SHADOW_DP = 4f;
    static final float SHADOW_DY_DP = 2f;
    /** T9's {@code rgba(15, 23, 42, .35)}. */
    static final int SHADOW_COLOR = 0x590F172A;

    private MapPin() {
    }

    /** How far below the centre of a drop of {@code radius} its tip is: the corner of a square turned by 45°. */
    static float tipBelowCentre(float radius) {
        return (float) (radius * Math.sqrt(2));
    }

    /** The height of the image in dp, its tip at the bottom: what a label above the pin must leave free. */
    static float heightDp() {
        return SHADOW_DP + RADIUS_DP + tipBelowCentre(RADIUS_DP);
    }

    /** The drop: its circle, and the corner pointing down to the point. */
    @NonNull
    static Path drop(float centreX, float centreY, float radius) {
        final float side = (float) (radius / Math.sqrt(2));
        final Path path = new Path();
        path.moveTo(centreX, centreY + tipBelowCentre(radius));
        path.lineTo(centreX + side, centreY + side);
        // from the lower right, over the top, to the lower left
        path.arcTo(new RectF(centreX - radius, centreY - radius, centreX + radius, centreY + radius), 45f, -270f, false);
        path.close();
        return path;
    }

    /** The image of the pin in {@code accent}, its tip at the middle of its bottom edge (the icon's anchor). */
    @NonNull
    static Bitmap bitmap(@NonNull Context context, @ColorInt int accent) {
        final float density = context.getResources().getDisplayMetrics().density;
        final float radius = RADIUS_DP * density;
        final float margin = SHADOW_DP * density;
        final int width = Math.round(2 * (radius + margin));
        final float centreX = width / 2f;
        final float centreY = margin + radius;
        final int height = Math.round(centreY + tipBelowCentre(radius));
        final Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        final Canvas canvas = new Canvas(bitmap);

        final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
        border.setColor(Color.WHITE);
        border.setShadowLayer(SHADOW_DP * density, 0, SHADOW_DY_DP * density, SHADOW_COLOR);
        canvas.drawPath(drop(centreX, centreY, radius), border);
        // the same drop, smaller by the border: the white stays as wide all around, the tip included
        final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setColor(accent);
        canvas.drawPath(drop(centreX, centreY, radius - BORDER_DP * density), fill);
        return bitmap;
    }
}
