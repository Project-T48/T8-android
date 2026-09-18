package com.project_t48.t8.fonction;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.project_t48.t8.R;

/**
 * The type Fonction custom progress bar.
 */
public class fonctionCustomProgressBar extends View {
    /**
     * The M text bounds.
     */
    private final Rect mTextBounds = new Rect();
    /**
     * The M arc paint background.
     */
    private Paint mArcPaintBackground;
    /**
     * The M arc paint primary.
     */
    private Paint mArcPaintPrimary;
    /**
     * The M progress.
     */
    private int mProgress;
    /**
     * The M text paint.
     */
    private Paint mTextPaint;
    /**
     * The Center x.
     */
    private int centerX;
    /**
     * The Center y.
     */
    private int centerY;
    /**
     * The M width arc bg.
     */
    private int mWidthArcBG;
    /**
     * The M width acr primary.
     */
    private int mWidthAcrPrimary;
    /**
     * The M text size progress.
     */
    private int mTextSizeProgress;
    /**
     * The Text display.
     */
    @Nullable
    private String textDisplay = null;

    /**
     * Instantiates a new Fonction custom progress bar.
     *
     * @param context the context
     */
    public fonctionCustomProgressBar(Context context) {
        super(context);
        init();
    }

    /**
     * Instantiates a new Fonction custom progress bar.
     *
     * @param context the context
     * @param attrs   the attrs
     */
    public fonctionCustomProgressBar(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    /**
     * Instantiates a new Fonction custom progress bar.
     *
     * @param context      the context
     * @param attrs        the attrs
     * @param defStyleAttr the def style attr
     */
    public fonctionCustomProgressBar(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    /**
     * Instantiates a new Fonction custom progress bar.
     *
     * @param context      the context
     * @param attrs        the attrs
     * @param defStyleAttr the def style attr
     * @param defStyleRes  the def style res
     */
    public fonctionCustomProgressBar(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        init();
    }

    /**
     * On measure.
     *
     * @param widthMeasureSpec  the width measure spec
     * @param heightMeasureSpec the height measure spec
     */
    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int viewWidthHeight = MeasureSpec.getSize(getResources().getDimensionPixelSize(R.dimen.width_height_progress));
        centerX = viewWidthHeight / 2;
        centerY = viewWidthHeight / 2;
        setMeasuredDimension(viewWidthHeight, viewWidthHeight);
    }

    /**
     * Init pixel size.
     */
    private void initPixelSize() {
        mWidthArcBG = getResources().getDimensionPixelSize(R.dimen.width_arc_background);
        mWidthAcrPrimary = getResources().getDimensionPixelSize(R.dimen.width_arc_primary);
        mTextSizeProgress = getResources().getDimensionPixelSize(R.dimen.text_size_progress);

    }

    /**
     * Init.
     */
    private void init() {
        initPixelSize();
        mArcPaintBackground = new Paint();
        mArcPaintBackground.setDither(true);
        mArcPaintBackground.setStyle(Paint.Style.STROKE);
        mArcPaintBackground.setColor(ContextCompat.getColor(getContext(), R.color.color_Blue_Grey_var_2));
        mArcPaintBackground.setStrokeWidth(mWidthAcrPrimary);
        mArcPaintBackground.setAntiAlias(true);

        mArcPaintPrimary = new Paint();
        mArcPaintPrimary.setDither(true);
        mArcPaintPrimary.setStyle(Paint.Style.STROKE);
        mArcPaintPrimary.setColor(ContextCompat.getColor(getContext(), R.color.color_Red_Light));
        mArcPaintPrimary.setStrokeWidth(mWidthArcBG);
        mArcPaintPrimary.setAntiAlias(true);

        mTextPaint = new Paint();
        mTextPaint.setAntiAlias(true);
        mTextPaint.setTextSize(mTextSizeProgress);
        mTextPaint.setStyle(Paint.Style.STROKE);
        mTextPaint.setColor(ContextCompat.getColor(getContext(), android.R.color.white));
        mTextPaint.setStrokeWidth(2);
    }

    /**
     * Sets progress.
     *
     * @param progress the progress
     */
    public void setProgress(int progress) {
        mProgress = progress;
        invalidate();
        requestLayout();
    }

    /**
     * On draw.
     *
     * @param canvas the canvas
     */
    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        RectF rect = new RectF(10, 10, canvas.getWidth() - 10, canvas.getHeight() - 10);
        canvas.drawArc(rect, 0, -270, false, mArcPaintBackground);
        mProgress = (mProgress < 0 ? -mProgress : mProgress);
        float finalProgress = (270 * (mProgress / 100f));

        canvas.drawArc(rect, -270, finalProgress, false, mArcPaintPrimary);
        drawTextCentred(canvas);
    }

    /**
     * Draw text centred.
     *
     * @param canvas the canvas
     */
    public void drawTextCentred(@NonNull Canvas canvas) {

        String text;
        if (getTextDisplay() != null) text = getTextDisplay();
        else text = mProgress + "%";
        mTextPaint.getTextBounds(text, 0, text.length(), mTextBounds);
        canvas.drawText(text, centerX - mTextBounds.exactCenterX(), centerY - mTextBounds.exactCenterY(), mTextPaint);
    }

    /**
     * Gets text display.
     *
     * @return the text display
     */
    public String getTextDisplay() {
        return textDisplay;
    }

    /**
     * Sets text display.
     *
     * @param textDisplay the text display
     */
    public void setTextDisplay(String textDisplay) {
        this.textDisplay = textDisplay;
    }
}
