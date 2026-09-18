package com.project_t48.t8.fonction;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.SurfaceView;

import androidx.annotation.NonNull;

/**
 * The type Fonction circular camera.
 */
public class fonctionCircularCamera extends SurfaceView {

    /**
     * The Clip path.
     */
    private Path clipPath;
/**
 * The Bitmap.
 */

    /**
     * Instantiates a new Fonction circular camera.
     *
     * @param context the context
     */
    public fonctionCircularCamera(Context context) {
        super(context);

        init();
    }

    /**
     * Instantiates a new Fonction circular camera.
     *
     * @param context the context
     * @param attrs   the attrs
     */
    public fonctionCircularCamera(Context context, AttributeSet attrs) {
        super(context, attrs);

        init();
    }

    /**
     * Instantiates a new Fonction circular camera.
     *
     * @param context      the context
     * @param attrs        the attrs
     * @param defStyleAttr the def style attr
     */
    public fonctionCircularCamera(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);

        init();
    }

    /**
     * Init.
     */
    private void init() {
        clipPath = new Path();
        //TODO: define the circle you actually want

        int width = (int) (getWidth() * this.getResources().getDisplayMetrics().density);
        if (width == 0) {
            width = this.getResources().getDisplayMetrics().widthPixels;
        }
        int height = (int) (getHeight() * this.getResources().getDisplayMetrics().density);
        if (height == 0) {
            height = this.getResources().getDisplayMetrics().heightPixels;
        }

        clipPath.addCircle(width / 2, height / 4, width / 2 - 50, Path.Direction.CW);
    }

    /**
     * Dispatch draw.
     *
     * @param canvas the canvas
     */
    @Override
    protected void dispatchDraw(@NonNull Canvas canvas) {
        canvas.clipPath(clipPath);
        super.dispatchDraw(canvas);
    }
}

