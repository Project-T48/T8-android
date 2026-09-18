/*
 * Decompiled with CFR 0.150.
 *
 * Could not load the following classes:
 *  android.widget.TextView
 *  androidx.lifecycle.Lifecycle$Event
 *  androidx.lifecycle.LifecycleEventObserver
 *  androidx.lifecycle.LifecycleOwner
 *  kotlin.Metadata
 *  kotlin.jvm.internal.Intrinsics
 *  org.jetbrains.annotations.NotNull
 */
package com.project_t48.t8.fonction;

import android.animation.Animator;
import android.graphics.drawable.Animatable;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleEventObserver;
import androidx.lifecycle.LifecycleOwner;

import com.project_t48.t8.model.modelSettingAnimationAndButton;

import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.List;
import java.util.Objects;

public final class fonctionProgressButton implements LifecycleEventObserver {
    static HashMap<TextView, modelSettingAnimationAndButton> attachedViews = new HashMap<>();
    static HashMap<TextView, List<Animator>> activeAnimations = new HashMap<>();
    static HashMap<TextView, fonctionButtonTextAnimator.DrawableViewData> activeViews = new HashMap<>();
    @NonNull
    static View.OnAttachStateChangeListener textAnimationsAttachListener = new View.OnAttachStateChangeListener() {
        @Override
        public void onViewAttachedToWindow(View view) {

        }

        @Override
        public void onViewDetachedFromWindow(View view) {
            if (view instanceof TextView && attachedViews.containsKey(view)) {
                view.animate().cancel();
                view.clearAnimation();
            }
        }
    };
    @NonNull
    static View.OnAttachStateChangeListener drawablesAttachListener = new View.OnAttachStateChangeListener() {
        @Override
        public void onViewAttachedToWindow(View view) {
            if (activeViews.containsKey(view)) {

                if (activeViews.get(view) instanceof Animatable) {
                    ((Animatable) activeViews.get(view)).start();
                }
            }
        }

        @Override
        public void onViewDetachedFromWindow(View view) {
            if (activeViews.containsKey(view)) {

                if (activeViews.get(view) instanceof Animatable) {
                    ((Animatable) activeViews.get(view)).stop();
                }
            }
        }
    };
    private static HashMap<TextView, modelSettingAnimationAndButton> textView;
    private final TextView view;

    public fonctionProgressButton(TextView view) {
        this.view = view;
        if (textView == null) {
            textView = new HashMap<TextView, modelSettingAnimationAndButton>();

        }
        if (activeViews == null) {
            activeViews = new HashMap<TextView, fonctionButtonTextAnimator.DrawableViewData>();

        }
        if (activeAnimations == null) {
            activeAnimations = new HashMap<TextView, List<Animator>>();

        }
        if (attachedViews == null) {
            attachedViews = new HashMap<TextView, modelSettingAnimationAndButton>();

        }
    }

    public static HashMap<TextView, modelSettingAnimationAndButton> getAttachedViews() {
        return attachedViews;
    }

    public void setAttachedViews(HashMap<TextView, modelSettingAnimationAndButton> attachedViews) {
        fonctionProgressButton.attachedViews = attachedViews;
    }

    public static void cleanUpDrawable(TextView hideDrawable) {
        if (activeViews.containsKey(hideDrawable)) {

            if (Objects.requireNonNull(activeViews.get(hideDrawable)).drawable instanceof Animatable) {
                ((Animatable) Objects.requireNonNull(activeViews.get(hideDrawable)).drawable).stop();
            }
            activeViews.get(hideDrawable).callback = null;
            activeViews.remove(hideDrawable);

        }
    }

    public static HashMap<TextView, List<Animator>> getActiveAnimations() {
        return activeAnimations;
    }

    public void setActiveAnimations(HashMap<TextView, List<Animator>> activeAnimations) {
        fonctionProgressButton.activeAnimations = activeAnimations;
    }

    public static HashMap<TextView, fonctionButtonTextAnimator.DrawableViewData> getActiveViews() {
        return activeViews;
    }

    public void setActiveViews(HashMap<TextView, fonctionButtonTextAnimator.DrawableViewData> activeViews) {
        fonctionProgressButton.activeViews = activeViews;
    }

    static void removeDrawableAttachViewListener(@NonNull TextView TextView) {
        TextView.removeOnAttachStateChangeListener(drawablesAttachListener);
    }

    static void removeTextAnimationAttachViewListener(@NonNull TextView TextView) {
        TextView.removeOnAttachStateChangeListener(textAnimationsAttachListener);
    }

    static void addTextAnimationAttachViewListener(@NonNull TextView TextView) {
        TextView.addOnAttachStateChangeListener(textAnimationsAttachListener);
    }

    public static void bindProgressButton(TextView button) {
        new fonctionProgressButton(button);
    }

    @NotNull
    public HashMap<TextView, modelSettingAnimationAndButton> getTextView() {
        return textView;
    }

    public void onStateChanged(@NotNull LifecycleOwner source, @NotNull Lifecycle.Event event) {

        if (event == Lifecycle.Event.ON_DESTROY) {
            fonctionButtonTextAnimator.cancelAnimations(view);
            fonctionProgressButton.cleanUpDrawable(view);
            fonctionProgressButton.removeTextAnimationAttachViewListener(view);
            fonctionProgressButton.removeDrawableAttachViewListener(view);
            fonctionProgressButton.getAttachedViews().remove(view);

        }
    }

}
