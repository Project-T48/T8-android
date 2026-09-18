package com.project_t48.t8.fonction;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.Drawable;
import android.text.SpannableString;
import android.util.Log;
import android.util.TypedValue;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.swiperefreshlayout.widget.CircularProgressDrawable;

import com.project_t48.t8.R;
import com.project_t48.t8.enumClass.enumButtonGravity;
import com.project_t48.t8.model.modelDrawableSpan;
import com.project_t48.t8.model.modelSettingButtonDrawable;
import com.project_t48.t8.model.modelSettingProgressButton;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Map;

public final class fonctionDrawableButton {

    public static void showProgress(@NotNull TextView showProgress, @androidx.annotation.Nullable modelSettingProgressButton params, @androidx.annotation.Nullable modelSettingButtonDrawable modelSettingButtonDrawable) {

        if (params == null) {
            params = new modelSettingProgressButton();
            params.setProgressColor(showProgress.getContext().getResources().getColor(R.color.color_White));
            params.setProgressRadiusPx(30);
            params.setProgressStrokePx(30);
        }
        if (modelSettingButtonDrawable == null) {
            modelSettingButtonDrawable = new modelSettingButtonDrawable();
            modelSettingButtonDrawable.setButtonText(showProgress.getText().toString());
            modelSettingButtonDrawable.setGravity(enumButtonGravity.GRAVITY_TEXT_END);
        }
        fonctionDrawableButton.implementProgress(showProgress, params, modelSettingButtonDrawable);
    }

    public static boolean isProgressActive(@NotNull TextView isProgressActive) {
        return fonctionDrawableButton.isDrawableActive(isProgressActive);
    }

    public static boolean isDrawableActive(@NotNull TextView isDrawableActive) {
        return ((Map<?, ?>) fonctionProgressButton.getActiveViews()).containsKey(isDrawableActive);
    }

    public static void hideProgress(@NotNull TextView hideProgress, @Nullable String newText) {
        fonctionDrawableButton.hideDrawable(hideProgress, newText);
    }

    public static void hideProgress(@NotNull TextView hideProgress, @StringRes int newTextRes) {
        fonctionDrawableButton.hideDrawable(hideProgress, newTextRes);
    }

    public static void hideDrawable(@NotNull TextView hideDrawable, @Nullable String newText) {
        fonctionProgressButton.cleanUpDrawable(hideDrawable);
        if (fonctionButtonTextAnimator.isAnimatorAttached(hideDrawable)) {
            fonctionButtonTextAnimator.animateTextChange(hideDrawable, newText);
        } else {
            hideDrawable.setText(newText);
        }
    }

    public static void hideDrawable(@NotNull TextView hideDrawable, @StringRes int newTextRes) {
        fonctionDrawableButton.hideDrawable(hideDrawable, hideDrawable.getContext().getString(newTextRes));
    }

    private static void implementProgress(@NotNull TextView showProgress, @NotNull modelSettingProgressButton params, @NonNull modelSettingButtonDrawable modelSettingButtonDrawable) {

        Log.e("implementProgress", "implementProgressDrawable: " + modelSettingButtonDrawable.getButtonText());
        int ProgressStrokePx, DimensionPixelSize;
        int[] ProgressColor;
        Resources res = showProgress.getContext().getResources();
        if (params.getProgressStrokeRes() != null) {
            int it = ((Number) params.getProgressStrokeRes()).intValue();
            ProgressStrokePx = res.getDimensionPixelSize(it);
        } else {
            ProgressStrokePx = params.getProgressStrokePx();
        }
        if (params.getProgressRadiusRes() != null) {
            int it = ((Number) params.getProgressRadiusRes()).intValue();
            DimensionPixelSize = res.getDimensionPixelSize(it);
        } else {
            DimensionPixelSize = params.getProgressRadiusPx();
        }
        if (params.getProgressColorRes() != null) {
            Context context = showProgress.getContext();
            ProgressColor = new int[1];
            ProgressColor[0] = ContextCompat.getColor(context, params.getProgressColorRes());
        } else if (params.getProgressColor() != null) {
            ProgressColor = new int[1];
            ProgressColor[0] = params.getProgressColor();

        } else if (params.getProgressColors() != null) {
            ProgressColor = params.getProgressColors();
        } else {
            ProgressColor = new int[0];
        }

        CircularProgressDrawable progressDrawable = generateProgressDrawable(showProgress.getContext(), ProgressColor, ProgressStrokePx, DimensionPixelSize);
        implementProgressDrawable(showProgress, progressDrawable, modelSettingButtonDrawable);

    }

    private static void implementProgressDrawable(@NotNull TextView showDrawable, @NotNull Drawable drawable, @NotNull modelSettingButtonDrawable paramValues) {

        int n;
        Resources res;
        res = showDrawable.getContext().getResources();
        int it = paramValues.getButtonTextRes();
        String string = null;
        if (it == 0) {
            if (paramValues.getButtonText() != null && !paramValues.getButtonText().isEmpty()) {
                string = paramValues.getButtonText();
            } else {
                string = "";
            }

        } else {
            string = showDrawable.getContext().getString(it);
        }
        int n2 = paramValues.getTextMarginRes();
        it = ((Number) n2).intValue();
        if (it == 0) {
            n = paramValues.getTextMarginPx();
        } else {
            n = res.getDimensionPixelSize(it);
        }

        Log.e("implementProgress", "implementProgressDrawable: " + n);

        showDrawable(showDrawable, drawable, string, paramValues.getGravity(), n);
    }

    public static void showDrawable(@NonNull TextView showDrawable, @NonNull Drawable drawable, String text, enumButtonGravity gravity, int textMarginPx) {
        int n;

        if (fonctionDrawableButton.isDrawableActive(showDrawable)) {
            fonctionProgressButton.cleanUpDrawable(showDrawable);
        }
        if (showDrawable.getTransformationMethod() != null) {
            Context context = showDrawable.getContext();
            showDrawable.setTransformationMethod(new fonctionCapsSpannedTransformation(context));
        } else {
            showDrawable.getTransformationMethod();
        }
        if (textMarginPx == enumButtonGravity.DEFAULT.getValue()) {
            Context context = showDrawable.getContext();
            n = fonctionDrawableButton.dpToPixels(context, 10.0f);
        } else {
            n = textMarginPx;
        }
        int drawableMargin = n;
        boolean animatorAttached = fonctionButtonTextAnimator.isAnimatorAttached(showDrawable);
        SpannableString newText = fonctionDrawableButton.getDrawableSpannable(drawable, text, gravity, drawableMargin, animatorAttached);
        if (animatorAttached) {
            fonctionButtonTextAnimator.animateTextChange(showDrawable, newText);
        } else {
            showDrawable.setText(newText);
        }
        fonctionDrawableButton.setupDrawableCallback(showDrawable, drawable);
        if (drawable instanceof Animatable) {
            ((Animatable) drawable).start();
        }
    }

    private static void setupDrawableCallback(@NonNull TextView textView, @NonNull Drawable drawable) {
        Drawable.Callback callback2 = new Drawable.Callback() {

            public void unscheduleDrawable(@NotNull Drawable who, @NotNull Runnable what) {

            }

            public void invalidateDrawable(@NotNull Drawable who) {
                textView.invalidate();
            }

            public void scheduleDrawable(@NotNull Drawable who, @NotNull Runnable what, long when) {

            }
        };
        fonctionProgressButton.getActiveViews().put(textView, new fonctionButtonTextAnimator.DrawableViewData(drawable, callback2));
        drawable.setCallback(callback2);
        if (drawable instanceof Animatable) {
            ((Animatable) drawable).start();
        }
    }

    @NonNull
    private static CircularProgressDrawable generateProgressDrawable(@NonNull Context context, @NonNull int[] progressColors, int progressRadiusPx, int progressStrokePx) {
        CircularProgressDrawable circularProgressDrawable = new CircularProgressDrawable(context);
        circularProgressDrawable.setStyle(CircularProgressDrawable.DEFAULT);

        if (progressColors.length != 0) {
            circularProgressDrawable.setColorSchemeColors(Arrays.copyOf(progressColors, progressColors.length));
        }
        if (progressRadiusPx != enumButtonGravity.DEFAULT.getValue()) {
            circularProgressDrawable.setCenterRadius((float) progressRadiusPx);
        }
        if (progressStrokePx != enumButtonGravity.DEFAULT.getValue()) {
            circularProgressDrawable.setStrokeWidth((float) progressStrokePx);
        }
        int size = (int) (circularProgressDrawable.getCenterRadius() + circularProgressDrawable.getStrokeWidth()) * 2;

        circularProgressDrawable.setBounds(0, 0, size, size);
        return circularProgressDrawable;
    }

    @NonNull
    private static SpannableString getDrawableSpannable(@NonNull Drawable drawable, String text, enumButtonGravity gravity, int drawableMarginPx, boolean useTextAlpha) {
        SpannableString spannableString;
        modelDrawableSpan modelDrawableSpan = new modelDrawableSpan(drawable, 0, 0, useTextAlpha);
        if (gravity == enumButtonGravity.GRAVITY_TEXT_START) {
            modelDrawableSpan.setPaddingEnd(drawableMarginPx);
            StringBuilder stringBuilder = new StringBuilder().append(' ');
            String string = text;
            if (string == null) {
                string = "";
            }
            SpannableString spannableString2 = new SpannableString(stringBuilder.append(string).toString());
            spannableString2.setSpan(modelDrawableSpan, 0, 1, 33);
            spannableString = spannableString2;
        } else if (gravity == enumButtonGravity.GRAVITY_TEXT_END) {

            modelDrawableSpan.setPaddingStart(drawableMarginPx);
            StringBuilder stringBuilder = new StringBuilder();
            String string = text;
            if (string == null) {
                string = "";
            }
            SpannableString spannableString3 = new SpannableString(stringBuilder.append(string).append(' ').toString());
            spannableString3.setSpan(modelDrawableSpan, spannableString3.length() - 1, spannableString3.length(), 33);
            spannableString = spannableString3;
        } else if (gravity == enumButtonGravity.GRAVITY_CENTER) {
            SpannableString spannableString4 = new SpannableString("  ");//3 empty block
            spannableString4.setSpan(modelDrawableSpan, 0, 1, 33);
            spannableString = spannableString4;
        } else {
            throw new IllegalArgumentException("Please set the correct gravity");
        }
        return spannableString;
    }

    private static int dpToPixels(@NonNull Context dpToPixels, float dpValue) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dpValue, dpToPixels.getResources().getDisplayMetrics());
    }

}
