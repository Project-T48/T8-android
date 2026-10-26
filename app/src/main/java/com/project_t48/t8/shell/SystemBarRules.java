package com.project_t48.t8.shell;

import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;

/**
 * Les règles de l'écran principal face aux barres système, sans vue ni fenêtre : quand il doit s'en
 * occuper, de quoi le contenu s'écarte, et de quelle couleur sont les icônes des barres.
 *
 * <h2>Pourquoi</h2>
 * Depuis la cible 35, Android 15 et suivants dessinent l'application sous les barres système (RS-34).
 * Rien ne s'écartait : la barre d'outils passait sous l'horloge, la barre de gestes recouvrait le bas
 * de l'écran, et le clavier ne repoussait plus le contenu (la fenêtre ne se redimensionne plus pour
 * lui). Avant Android 15 la fenêtre s'arrête aux barres : ces règles n'y sont jamais appliquées.
 */
public final class SystemBarRules {

    /**
     * La première version d'Android qui impose l'affichage bord à bord aux applications dont la cible
     * est 35 ou plus (Android 15).
     */
    static final int EDGE_TO_EDGE_ENFORCED_SDK = 35;

    /**
     * À partir de quelle ouverture le tiroir couvre assez les barres pour que ce soit lui, et non plus
     * le fond de l'écran, qui se trouve derrière leurs icônes.
     */
    static final float DRAWER_COVERS_BARS = 0.5f;

    private SystemBarRules() {
    }

    /**
     * Vrai si le système impose le bord à bord à cette version d'Android. Seules ces versions ont des
     * encarts à respecter, un clavier à suivre et des icônes de barre à teinter ; sur les autres, rien
     * n'est touché.
     */
    public static boolean isEdgeToEdgeEnforced(int sdkInt) {
        return sdkInt >= EDGE_TO_EDGE_ENFORCED_SDK;
    }

    /**
     * L'espace que le contenu laisse libre sur chaque côté.
     *
     * <p>Les encarts se recouvrent au lieu de s'additionner : l'encoche et la barre d'état occupent le
     * même bord, et le clavier est dessiné par-dessus la barre de navigation. C'est donc le plus grand
     * qui compte.
     *
     * @param systemBars l'espace pris par la barre d'état et la barre de navigation
     * @param cutout     l'espace pris par l'encoche
     * @param ime        l'espace pris par le clavier (nul quand il est fermé)
     */
    @NonNull
    public static Insets contentPadding(@NonNull Insets systemBars, @NonNull Insets cutout, @NonNull Insets ime) {
        return Insets.max(Insets.max(systemBars, cutout), Insets.of(0, 0, 0, ime.bottom));
    }

    /**
     * Vrai si les icônes des barres doivent être sombres, c'est-à-dire si ce qui se trouve derrière est
     * clair.
     *
     * <p>Derrière les barres se trouve le fond de l'écran principal, blanc dans les deux thèmes. Seul le
     * tiroir du thème sombre y met du sombre, une fois qu'il est ouvert à moitié.
     *
     * @param darkTheme    vrai si l'utilisateur a choisi le thème sombre
     * @param drawerOffset l'ouverture du tiroir, de 0 (fermé) à 1 (ouvert)
     */
    public static boolean darkBarIcons(boolean darkTheme, float drawerOffset) {
        return !(darkTheme && drawerOffset >= DRAWER_COVERS_BARS);
    }
}
