package com.project_t48.t8.fonction;

import android.animation.ValueAnimator;
import android.content.Context;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;

import androidx.annotation.AnimRes;
import androidx.annotation.NonNull;

/**
 * Le seul point par lequel l'application charge une animation de vue ({@code res/anim}).
 *
 * <h2>Pourquoi</h2>
 * Les animateurs ({@link ValueAnimator}, {@code ViewPropertyAnimator}) suivent le réglage système « Supprimer les
 * animations » (échelle de durée à 0) ; les anciennes animations de vue ({@link Animation}) l'ignorent : un
 * utilisateur qui a coupé les animations voyait quand même les lignes glisser, les champs trembler et le logo
 * descendre pendant une seconde. {@link #load} rend à la place une animation immobile et instantanée quand les
 * animateurs sont coupés. Les appelants gardent leur code : ils posent leurs écouteurs sur l'objet rendu, qui
 * se termine tout de suite.
 *
 * <p>Les transitions d'écran et les animations de fenêtre (dialogues) passent par le système, qui applique
 * lui-même le réglage : elles n'ont pas besoin de cette aide.
 */
public final class Motion {

    private Motion() {
    }

    /**
     * Faux quand le système a coupé les animations ({@link ValueAnimator#areAnimatorsEnabled()}).
     */
    public static boolean animationsEnabled() {
        return ValueAnimator.areAnimatorsEnabled();
    }

    /**
     * L'animation de ressource, ou une animation immobile de durée nulle quand le système a coupé les
     * animations.
     */
    @NonNull
    public static Animation load(@NonNull Context context, @AnimRes int id) {
        if (animationsEnabled()) return AnimationUtils.loadAnimation(context, id);
        return still();
    }

    /**
     * Une animation qui ne change rien et ne dure pas : les écouteurs de début et de fin sonnent sans délai.
     */
    @NonNull
    static Animation still() {
        final Animation animation = new AlphaAnimation(1f, 1f);
        animation.setDuration(0);
        return animation;
    }
}
