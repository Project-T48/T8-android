package com.project_t48.t8.fonction;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.drawable.RoundedBitmapDrawable;
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/**
 * The type Fonction rounted.
 */
public class fonctionRounted {
    /**
     * The constant BITMAP_SCALE.
     */
    private static final float BITMAP_SCALE = 0.2f;
    /**
     * The constant BLUR_RADIUS.
     */
    private static final float BLUR_RADIUS = 15f;

    /**
     * Instantiates a new Fonction rounted.
     *
     * @param Image          the image
     * @param BackroundColor the backround color
     * @param context        the context
     * @param image          the image
     */
    public fonctionRounted(@Nullable Bitmap Image, String BackroundColor, @Nullable Context context, @Nullable ImageView image) {
        if (image != null && Image != null && context != null) {
            setBitmap(Image, BackroundColor, context, image);
        }
    }

    /**
     * Instantiates a new Fonction rounted.
     *
     * @param Image          the image
     * @param BackroundColor the backround color
     * @param context        the context
     * @param image          the image
     */
    public fonctionRounted(@Nullable Bitmap Image, int BackroundColor, @NonNull Context context, @Nullable ImageView image) {
        String RB, RS;
        RB = context.getResources().getString(BackroundColor);
        if (image != null && Image != null) {
            setBitmap(Image, RB, context, image);
        }
    }

    /**
     * Bitmap 2 input stream input stream.
     *
     * @param bm      the bm
     * @param quality the quality
     * @return the input stream
     */
    @NonNull
    public static InputStream bitmap2InputStream(@NonNull Bitmap bm, int quality) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        bm.compress(Bitmap.CompressFormat.PNG, quality, baos);
        InputStream is = new ByteArrayInputStream(baos.toByteArray());
        return is;
    }

    /**
     * Sets bitmap.
     *
     * @param image          the image
     * @param backroundColor the backround color
     * @param context        the context
     * @param image1         the image 1
     */
    private void setBitmap(@NonNull Bitmap image, String backroundColor, @NonNull Context context, @NonNull ImageView image1) {

        int borderWidth = 10;
        int shadowWidth = 5;
        int srcBitmapWidth = image.getWidth();
        int srcBitmapHeight = image.getHeight();

        int dstBitmapWidth = Math.min(srcBitmapWidth, srcBitmapHeight) + borderWidth * 2;

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;
        options.inScaled = true;
        options.inMutable = true;
        image = BitmapFactory.decodeStream(bitmap2InputStream(image, 70), null,
                options);
        Bitmap dstBitmap = Bitmap.createScaledBitmap(image, srcBitmapWidth, srcBitmapHeight,
                false);
        Canvas canvas = new Canvas(dstBitmap);
        Paint paint = new Paint();
        Rect rect = new Rect(0, 0, dstBitmap.getWidth(), dstBitmap.getHeight());
        RectF rectF = new RectF(rect);

        BitmapShader s = new BitmapShader(dstBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        paint.setShader(s);
        canvas.drawCircle(canvas.getWidth() >> 1, canvas.getHeight() >> 1, canvas.getWidth() >> 1, paint);
        paint.setAntiAlias(true);
        canvas.drawARGB(0, 0, 0, 0);
        paint.setColor(Color.parseColor(backroundColor));
        canvas.drawRoundRect(rectF, 12, 12, paint);
        paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
        canvas.drawBitmap(image, rect, rect, paint);
        if (context.getResources() != null) {
            RoundedBitmapDrawable roundedBitmapDrawable =
                    RoundedBitmapDrawableFactory.create(context.getResources(), dstBitmap);
            roundedBitmapDrawable.setCircular(true);
            roundedBitmapDrawable.setAntiAlias(true);
            image1.setImageDrawable(roundedBitmapDrawable);
        }
    }

}
