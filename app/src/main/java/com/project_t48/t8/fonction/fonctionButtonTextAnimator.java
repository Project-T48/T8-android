/*
 * Decompiled with CFR 0.150.
 *
 * Could not load the following classes:
 *  android.animation.Animator
 *  android.animation.Animator$AnimatorListener
 *  android.animation.ArgbEvaluator
 *  android.animation.ObjectAnimator
 *  android.animation.TypeEvaluator
 *  android.content.Context
 *  android.content.res.ColorStateList
 *  android.text.SpannableString
 *  android.widget.TextView
 *  androidx.core.content.ContextCompat
 *  androidx.core.graphics.ColorUtils
 *  kotlin.Metadata
 *  kotlin.Unit
 *  kotlin.collections.CollectionsKt
 *  kotlin.jvm.JvmOverloads
 *  kotlin.jvm.functions.Function1
 *  kotlin.jvm.internal.Intrinsics
 *  org.jetbrains.annotations.NotNull
 *  org.jetbrains.annotations.Nullable
 */
package com.project_t48.t8.fonction;

import android.animation.Animator;
import android.animation.ArgbEvaluator;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.text.SpannableString;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import com.project_t48.t8.model.modelSettingAnimationAndButton;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.Map;

public final class fonctionButtonTextAnimator {
    public static void attachTextChangeAnimator(@NotNull TextView attachTextChangeAnimator, @NotNull modelSettingAnimationAndButton params) {

        fonctionButtonTextAnimator.implementsTextChangeAnimator(attachTextChangeAnimator, params);
    }

    public static void implementsTextChangeAnimator(@NotNull TextView attachTextChangeAnimator, @Nullable modelSettingAnimationAndButton params) {

        if (params == null) {
            params = new modelSettingAnimationAndButton();
        }
        if (params.getUseCurrentTextColor()) {
            params.setTextColorList(attachTextChangeAnimator.getTextColors());
        } else if (params.getTextColorRes() != null) {
            Context context = attachTextChangeAnimator.getContext();
            Integer n = params.getTextColorRes();
            params.setTextColor(ContextCompat.getColor(context, n));
        }
        fonctionProgressButton.addTextAnimationAttachViewListener(attachTextChangeAnimator);
        fonctionProgressButton.getAttachedViews().put(attachTextChangeAnimator, params);
    }

    public static void detachTextChangeAnimator(@NotNull TextView detachTextChangeAnimator) {
        if (fonctionProgressButton.getAttachedViews().containsKey(detachTextChangeAnimator)) {
            fonctionButtonTextAnimator.cancelAnimations(detachTextChangeAnimator);
            fonctionProgressButton.getAttachedViews().remove(detachTextChangeAnimator);
            fonctionProgressButton.removeTextAnimationAttachViewListener(detachTextChangeAnimator);
        }
    }

    public static void animateTextChange(@NotNull TextView animateTextChange, @Nullable String newText) {
        SpannableString spannableString;
        if (newText != null) {
            spannableString = new SpannableString(newText);
        } else {
            spannableString = null;
        }
        fonctionButtonTextAnimator.animateTextChange(animateTextChange, spannableString);
    }

    public static void animateTextChange(@NotNull TextView animateTextChange, @Nullable SpannableString newText) {

        int gravity = animateTextChange.getGravity();
        int ForegroudGravity = 0;
        ForegroudGravity = animateTextChange.getForegroundGravity();
        boolean allCaps = false;
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            allCaps = animateTextChange.isAllCaps();
        }

        fonctionButtonTextAnimator.cancelAnimations(animateTextChange);
        modelSettingAnimationAndButton params = fonctionProgressButton.getAttachedViews().get(animateTextChange);
        int textColor = fonctionButtonTextAnimator.getAnimateTextColor(animateTextChange);
        Object object = new int[]{ColorUtils.setAlphaComponent(textColor, 0), textColor};
        ObjectAnimator animateTextChange1 = ObjectAnimator.ofInt(animateTextChange, "textColor", (int[]) object);
        assert params != null;
        animateTextChange1.setDuration(params.getFadeInMills());
        animateTextChange1.setEvaluator(new ArgbEvaluator());
        animateTextChange1.addListener(new Animator.AnimatorListener() {

            public void onAnimationRepeat(@Nullable Animator animation) {
            }

            public void onAnimationEnd(@NotNull Animator animation) {
                fonctionButtonTextAnimator.accessCleaAnimator(animateTextChange, animation);
                fonctionButtonTextAnimator.accessResetColor(animateTextChange);
            }

            public void onAnimationCancel(@NotNull Animator animation) {
                fonctionButtonTextAnimator.accessResetColor(animateTextChange);
                fonctionButtonTextAnimator.accessCleaAnimator(animateTextChange, animation);
            }

            public void onAnimationStart(@NotNull Animator animation) {

                fonctionButtonTextAnimator.accessAddAnimator(animateTextChange, animation);
            }
        });
        animateTextChange1.start();
        Object object2 = new int[]{textColor, ColorUtils.setAlphaComponent(textColor, 0)};
        ObjectAnimator animateTextChange2 = ObjectAnimator.ofInt(animateTextChange, "textColor", (int[]) object2);
        animateTextChange2.setDuration(params.getFadeOutMills());
        animateTextChange2.setEvaluator(new ArgbEvaluator());
        boolean finalAllCaps = allCaps;
        int finalForegroudGravity = ForegroudGravity;
        animateTextChange2.addListener(new Animator.AnimatorListener() {

            public void onAnimationRepeat(@NotNull Animator animation) {

            }

            public void onAnimationEnd(@NotNull Animator animation) {
                animateTextChange.setText(newText);
                animateTextChange1.start();
                accessCleaAnimator(animateTextChange, animation);
            }

            public void onAnimationCancel(@NotNull Animator animation) {
                animateTextChange.setText(newText);
                animateTextChange.setAllCaps(finalAllCaps);
                animateTextChange.setGravity(gravity);
                animateTextChange.setForegroundGravity(finalForegroudGravity);
                accessResetColor(animateTextChange);
                accessCleaAnimator(animateTextChange, animation);
            }

            public void onAnimationStart(@NotNull Animator animation) {
                accessAddAnimator(animateTextChange, animation);
            }
        });
        animateTextChange2.start();
    }

    private static void addAnimator(TextView addAnimator, Animator animator) {
        if (!fonctionProgressButton.getActiveAnimations().containsKey(addAnimator)) {
            List<Animator> list = fonctionProgressButton.getActiveAnimations().get(addAnimator);
            if (list != null) {
                list.add(animator);
            }
        } else {
            Map<TextView, List<Animator>> map = fonctionProgressButton.getActiveAnimations();
            List<Animator> object = Collections.singletonList(animator);
            map.put(addAnimator, object);
        }
    }

    private static void cleaAnimator(TextView cleaAnimator, Animator animator) {
        if (fonctionProgressButton.getActiveAnimations().containsKey(cleaAnimator)) {
            List<Animator> list = fonctionProgressButton.getActiveAnimations().get(cleaAnimator);
            assert list != null;
            list.remove(animator);
            if (list.isEmpty()) {
                fonctionProgressButton.getActiveAnimations().remove(cleaAnimator);
            }
        }
    }

    private static void resetColor(@NonNull TextView resetColor) {

        if (fonctionButtonTextAnimator.isAnimatorAttached(resetColor)) {
            modelSettingAnimationAndButton params = fonctionProgressButton.getAttachedViews().get(resetColor);
            ColorStateList colorStateList = params.getTextColorList();
            if (colorStateList != null) {
                resetColor.setTextColor(colorStateList);
            } else {
                resetColor.setTextColor(params.getTextColor());
            }
        }
    }

    public static void cancelAnimations(@NotNull TextView cancelAnimations) {
        if (fonctionProgressButton.getActiveAnimations().containsKey(cancelAnimations)) {
            List<Animator> list = fonctionProgressButton.getActiveAnimations().get(cancelAnimations);
            assert list != null;
            for (Animator element$iv : list) {
                element$iv.cancel();
            }
            fonctionProgressButton.getActiveAnimations().remove(cancelAnimations);
        }
    }

    private static int getAnimateTextColor(@NonNull TextView getAnimateTextColor) {
        int n;
        modelSettingAnimationAndButton modelSettingAnimationAndButton = fonctionProgressButton.getAttachedViews().get(getAnimateTextColor);
        assert modelSettingAnimationAndButton != null;
        if (modelSettingAnimationAndButton.getTextColorList() != null) {
            int[] viewState = getAnimateTextColor.getDrawableState();
            ColorStateList colorStateList = modelSettingAnimationAndButton.getTextColorList();
            n = colorStateList.getColorForState(viewState, -16777216);
        } else {
            n = modelSettingAnimationAndButton.getTextColor();
        }
        return n;
    }

    public static void attachTextChangeAnimator(@NotNull TextView attachTextChangeAnimator) {

        modelSettingAnimationAndButton paramValues = new modelSettingAnimationAndButton();
        attachTextChangeAnimator(attachTextChangeAnimator, paramValues);
    }

    public static void accessCleaAnimator(TextView $receiver, Animator animator) {
        cleaAnimator($receiver, animator);
    }

    public static void accessResetColor(@NonNull TextView $receiver) {
        resetColor($receiver);
    }

    public static void accessAddAnimator(TextView $receiver, Animator animator) {
        addAnimator($receiver, animator);
    }

    public static boolean isAnimatorAttached(@NotNull TextView isAnimatorAttached) {
        return fonctionProgressButton.getAttachedViews().containsKey(isAnimatorAttached);
    }

    static class DrawableViewData {
        final Drawable drawable;
        @androidx.annotation.Nullable
        Drawable.Callback callback;

        DrawableViewData(Drawable drawable, Drawable.Callback callback) {
            this.drawable = drawable;
            this.callback = callback;
        }
    }
}
