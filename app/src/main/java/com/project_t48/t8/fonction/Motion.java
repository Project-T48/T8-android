package com.project_t48.t8.fonction;

import android.animation.ValueAnimator;
import android.content.Context;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;

import androidx.annotation.AnimRes;
import androidx.annotation.NonNull;

/**
 * The only point through which the application loads a view animation ({@code res/anim}).
 *
 * <h2>Why</h2>
 * Animators ({@link ValueAnimator}, {@code ViewPropertyAnimator}) follow the system setting « Supprimer les
 * animations » (duration scale at 0); the old view animations ({@link Animation}) ignore it: a user who had turned
 * animations off still saw rows slide, fields shake and the logo come down for a second. {@link #load} returns
 * instead a motionless and instantaneous animation when animators are off. The callers keep their code: they set
 * their listeners on the returned object, which ends at once.
 *
 * <p>Screen transitions and window animations (dialogs) go through the system, which applies the setting itself: they
 * do not need this help.
 */
public final class Motion {

    private Motion() {
    }

    /**
     * False when the system has turned animations off ({@link ValueAnimator#areAnimatorsEnabled()}).
     */
    public static boolean animationsEnabled() {
        return ValueAnimator.areAnimatorsEnabled();
    }

    /**
     * The resource animation, or a motionless animation of zero duration when the system has turned animations off.
     */
    @NonNull
    public static Animation load(@NonNull Context context, @AnimRes int id) {
        if (animationsEnabled()) return AnimationUtils.loadAnimation(context, id);
        return still();
    }

    /**
     * An animation that changes nothing and does not last: the start and end listeners fire without delay.
     */
    @NonNull
    static Animation still() {
        final Animation animation = new AlphaAnimation(1f, 1f);
        animation.setDuration(0);
        return animation;
    }
}
