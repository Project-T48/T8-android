package com.project_t48.t8.adapter;


import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.design.StateBanner;

import java.util.function.BooleanSupplier;

/**
 * Le bandeau « N groupes signalés sont masqués » d'une liste de groupes.
 *
 * <p>Il est décidé <em>une fois pour toute la liste</em>, à partir du nombre de groupes signalés qu'elle
 * contient, et non plus ligne par ligne à la liaison : un compteur incrémenté à chaque liaison ne
 * redescendait jamais, et la dernière ligne liée, signalée ou non, faisait apparaître ou disparaître le
 * bandeau (AD-01, AD-02). Il dépend aussi du réglage « lire les contenus signalés » : un lecteur qui l'a
 * accepté voit les groupes signalés, et le bandeau n'a plus rien à dire.
 *
 * <p>La page qui affiche la liste peut disparaître sans la liste : le bandeau n'est tenu que le temps où
 * une page est rattachée, car il retient l'activité.
 */
final class ReportBannerController {

    private final BooleanSupplier readAllowedSource;
    /**
     * Vrai quand l'utilisateur a accepté de voir les contenus signalés.
     */
    private boolean readAllowed;
    /**
     * Le bandeau de la page qui affiche la liste, ou {@code null} quand aucune page ne l'affiche.
     */
    @Nullable
    private StateBanner banner;

    /**
     * @param readAllowedSource lit le réglage « lire les contenus signalés » à chaque appel
     */
    ReportBannerController(@NonNull BooleanSupplier readAllowedSource) {
        this.readAllowedSource = readAllowedSource;
        this.readAllowed = readAllowedSource.getAsBoolean();
    }

    /**
     * Vrai quand les groupes signalés s'affichent comme les autres : leurs lignes ne sont plus masquées.
     */
    boolean isReadAllowed() {
        return readAllowed;
    }

    /**
     * Le bandeau est affiché quand des groupes signalés sont masqués, c'est-à-dire quand il y en a et
     * que le lecteur n'a pas accepté de les voir.
     */
    static boolean isShown(int reportedCount, boolean readAllowed) {
        return reportedCount > 0 && !readAllowed;
    }

    /**
     * Relit le réglage : il a pu changer depuis le dernier affichage de la liste.
     *
     * @return vrai s'il a changé, auquel cas les lignes sont à redessiner (elles se masquent ou se
     * montrent selon lui)
     */
    boolean refreshSetting() {
        final boolean allowed = readAllowedSource.getAsBoolean();
        if (allowed == readAllowed) return false;
        readAllowed = allowed;
        return true;
    }

    /**
     * Rattache le bandeau de la page qui affiche la liste. À appeler sur le fil d'affichage, puis
     * {@link #update} : le bandeau garde l'état de la page précédente jusque-là.
     */
    void attach(@NonNull StateBanner view) {
        banner = view;
    }

    /**
     * Libère le bandeau d'une page qui n'est plus affichée.
     */
    void detach() {
        banner = null;
    }

    /**
     * Montre ou masque le bandeau pour une liste qui contient ce nombre de groupes signalés. Sans page
     * rattachée, il n'y a rien à faire : {@link #attach} suivi de {@link #update} le remet à jour.
     */
    void update(int reportedCount) {
        final StateBanner view = banner;
        if (view == null) return;

        // the one state banner of T8 (part 1 of HiF INTERFACE-V2-PARTIES.md): what the list hides, on purpose
        if (isShown(reportedCount, readAllowed)) {
            view.show(StateBanner.Kind.HIDDEN, view.getContext().getString(R.string.groups_reported_banner, reportedCount));
        } else {
            view.hide();
        }
    }
}
