package com.project_t48.t8.profile;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.fonction.CircleRulesText;
import com.project_t48.t8.fonction.StringSource;

/**
 * What the « Cercle » screen writes: the circle's name and its benefits (preceded by the 13th circle warning for a
 * sanctioned user).
 *
 * <p>The benefits are the rights HiF computed (circle held, best item bought up to it, otherwise the starting value):
 * there is no longer a « former circle » column, which the application computed itself. The input is an {@link
 * Input}, the output a named {@link Summary}; the class reads neither preferences nor resources and can be checked on
 * the JVM.
 */
public final class CircleRulesFormatter {

    /**
     * A circle's data, as the source read it.
     *
     * @param circleName the name of the current circle, or {@code null} if there is none
     * @param reports    the level of the 13th circle that HiF gave (1 to 4), which the warning talks about; 0 when
     *         the user is not banished at the moment
     * @param images     the current circle allows sending images
     * @param videos     the current circle allows sending videos
     * @param sounds     the current circle allows sending sounds
     * @param current    the rights computed by HiF (circle held and items bought)
     */
    public record Input(@Nullable String circleName, int reports, boolean images, boolean videos, boolean sounds,
                        @NonNull CircleRulesText.Rule current) {
    }

    /**
     * The screen's texts. An empty block has nothing to show: the screen then writes « aucun avantage » in its place.
     *
     * @param circleName the circle's name, empty if it is unknown
     * @param current    the warning if any, then one line per benefit
     */
    public record Summary(@NonNull String circleName, @NonNull String current) {

        /**
         * Nothing to describe: neither profile, nor circles received, nor current circle.
         */
        public static final Summary EMPTY = new Summary("", "");

        public boolean hasCurrent() {
            return !current.isEmpty();
        }
    }

    private CircleRulesFormatter() {
    }

    /**
     * Writes the texts of the « Cercle » screen.
     *
     * @param input the circle's data, or {@code null} when there is nothing to describe (the profile or the circles
     *         are not known yet): the result is then {@link Summary#EMPTY}
     */
    @NonNull
    public static Summary format(@NonNull StringSource texts, @Nullable Input input) {
        if (input == null) return Summary.EMPTY;

        final StringBuilder current = new StringBuilder();
        if (input.reports() > 0) current.append(CircleRulesText.warning(texts, input.reports()));
        current.append(CircleRulesText.advantages(texts, input.images(), input.videos(), input.sounds(), input.current()));
        return new Summary(input.circleName() != null ? input.circleName() : "", current.toString());
    }
}
