package com.project_t48.t8.fonction;

import android.content.Context;
import android.content.res.Resources;

import androidx.annotation.NonNull;
import androidx.annotation.PluralsRes;
import androidx.annotation.StringRes;

/**
 * Là où une aide qui écrit des phrases va chercher ses textes.
 *
 * <p>Les phrases viennent de {@code strings.xml} par {@code getString} et
 * {@code getQuantityString}, qui demandent un {@code Resources} : une classe qui en dépend ne se
 * vérifie pas sur la JVM. Une aide pure (le texte des avantages d'un cercle, le temps restant d'un
 * blocage) prend donc cette petite interface à la place. En production elle rend les textes de
 * l'application ; dans un test elle lit {@code strings.xml} tel quel, et le test vérifie du même coup
 * le texte, ses positions et ses accords.
 */
public interface StringSource {

    /**
     * Le texte {@code id}, ses placeholders remplis par {@code args}.
     */
    @NonNull
    String string(@StringRes int id, @NonNull Object... args);

    /**
     * Le texte {@code id} accordé à {@code quantity} ({@code <plurals>}), ses placeholders remplis par
     * {@code args}. Le nombre lui-même n'est pas un argument : on le répète s'il doit s'écrire.
     */
    @NonNull
    String quantity(@PluralsRes int id, int quantity, @NonNull Object... args);

    /**
     * Les textes de l'application, dans la langue de l'utilisateur.
     */
    @NonNull
    static StringSource of(@NonNull Resources resources) {
        return new StringSource() {
            @NonNull
            @Override
            public String string(int id, @NonNull Object... args) {
                return resources.getString(id, args);
            }

            @NonNull
            @Override
            public String quantity(int id, int quantity, @NonNull Object... args) {
                return resources.getQuantityString(id, quantity, args);
            }
        };
    }

    /**
     * Les textes de l'application, depuis un contexte.
     */
    @NonNull
    static StringSource of(@NonNull Context context) {
        return of(context.getResources());
    }
}
