package com.project_t48.t8.shell;

/**
 * Le double appui sur retour de l'écran principal : un premier appui annonce, un second dans les
 * deux secondes ouvre la fenêtre de sortie.
 *
 * <p>La règle ne connaît pas l'horloge : l'écran lui passe des instants de {@code
 * SystemClock.elapsedRealtime()}, qui ne saute pas quand l'utilisateur ou le réseau change l'heure
 * du téléphone (avec {@code currentTimeMillis}, un recul de l'horloge pouvait donner un second appui
 * à une heure d'écart, ou en refuser un).
 */
public final class BackPressRule {

    /**
     * La durée pendant laquelle un second appui compte pour le double appui.
     */
    static final long WINDOW_MS = 2000;

    /**
     * La valeur de « jamais appuyé » : aucun instant de l'horloge monotone n'est négatif.
     */
    public static final long NEVER = -1;

    private BackPressRule() {
    }

    /**
     * Vrai si l'appui de l'instant {@code now} suit d'assez près celui de l'instant {@code last}.
     *
     * @param last l'instant du dernier appui annoncé, {@link #NEVER} s'il n'y en a pas eu
     * @param now  l'instant de cet appui
     */
    public static boolean isSecondPress(long last, long now) {
        return last != NEVER && now >= last && now - last < WINDOW_MS;
    }
}
