package com.project_t48.t8.session;

import androidx.annotation.NonNull;

import java.util.List;

/**
 * Ce que l'annuaire demande au monde extérieur pour réclamer des profils : savoir si une demande peut
 * partir, et la faire partir. La réponse ne revient pas par ici : elle arrive par le flux, qui la
 * range dans {@link UserDirectory#put}.
 *
 * <p>L'annuaire ne connaît ainsi ni le flux ni les préférences, ce qui le laisse se tester sur la JVM.
 */
public interface UserRequester {

    /**
     * Vrai si une demande peut partir : le flux est ouvert et la clé de session qui l'autorise est
     * arrivée. Sinon rien ne répondrait, et l'annuaire ne doit ni noter la demande ni attendre.
     */
    boolean canRequest();

    /**
     * Envoie la demande de ces profils. Rend la main aussitôt.
     */
    void send(@NonNull List<String> idUsers);
}
