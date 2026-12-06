package com.project_t48.t8.settings;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import com.project_t48.t8.R;
import com.projectt48.T7.net.ServerAddress;

/**
 * Le texte qui dit à l'utilisateur pourquoi l'adresse de son serveur est refusée.
 *
 * <p>Un {@code switch} explicite plutôt qu'un nom de ressource composé : le réducteur de ressources de la
 * version publiée retire les chaînes dont rien ne cite l'identifiant. Un test passe toutes les raisons.
 */
public final class ServerProblemText {

    private ServerProblemText() {
    }

    @StringRes
    public static int of(@NonNull ServerAddress.Problem problem) {
        switch (problem) {
            case EMPTY:
                return R.string.setting_server_problem_empty;
            case NOT_HTTPS:
                return R.string.setting_server_problem_not_https;
            case USER_INFO:
                return R.string.setting_server_problem_user_info;
            case PATH:
                return R.string.setting_server_problem_path;
            case HOST:
                return R.string.setting_server_problem_host;
            case PORT:
                return R.string.setting_server_problem_port;
            default:
                throw new IllegalArgumentException(problem.name());
        }
    }
}
