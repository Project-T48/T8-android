package com.project_t48.t8.fonction;

import android.content.Context;
import android.content.res.Resources;

import androidx.annotation.NonNull;
import androidx.annotation.PluralsRes;
import androidx.annotation.StringRes;

/**
 * Where a helper that writes sentences gets its texts.
 *
 * <p>The sentences come from {@code strings.xml} through {@code getString} and {@code getQuantityString}, which
 * require a {@code Resources}: a class that depends on it cannot be checked on the JVM. A pure helper (the text of a
 * circle's benefits, the time left of a block) therefore takes this small interface instead. In production it returns
 * the application's texts; in a test it reads {@code strings.xml} as is, and the test checks at the same time the
 * text, its positions and its agreements.
 */
public interface StringSource {

    /**
     * The text {@code id}, its placeholders filled with {@code args}.
     */
    @NonNull
    String string(@StringRes int id, @NonNull Object... args);

    /**
     * The text {@code id} made to agree with {@code quantity} ({@code <plurals>}), its placeholders filled with
     * {@code args}. The number itself is not an argument: it is repeated if it must be written.
     */
    @NonNull
    String quantity(@PluralsRes int id, int quantity, @NonNull Object... args);

    /**
     * The application's texts, in the user's language.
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
     * The application's texts, from a context.
     */
    @NonNull
    static StringSource of(@NonNull Context context) {
        return of(context.getResources());
    }
}
