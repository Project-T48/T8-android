package com.project_t48.t8.fonction;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.project_t48.t8.R;

/**
 * The readable name of a step of the startup sequence ({@code fonctionFirstActivityCallNetwork}), for its error window.
 *
 * <p>Defect D6 (tests of 2026-11-24): the window showed the key of the step as it is (« versions »). Pure, so that
 * every key of the sequence is tested.
 */
public final class StartupSteps {

    private StartupSteps() {
    }

    /** The name of the step; 0 for an unknown key, which is then shown as it is. */
    @StringRes
    public static int label(@Nullable String step) {
        if (step == null) return 0;
        return switch (step) {
            case "versions" -> R.string.startup_step_versions;
            case "circles" -> R.string.startup_step_circles;
            case "news" -> R.string.startup_step_news;
            case "reported" -> R.string.startup_step_reported;
            case "points" -> R.string.startup_step_points;
            case "groups" -> R.string.startup_step_groups;
            case "followed" -> R.string.startup_step_followed;
            case "sequence" -> R.string.startup_step_sequence;
            default -> 0;
        };
    }
}
