package com.project_t48.t8.fonction;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.model.modelItemWallet;

/**
 * Ce qu'une ligne d'article de l'onglet Achats propose (POINTS-V2.md §6).
 *
 * <p>Le serveur décide de l'achat : cette classe ne fait que choisir l'affichage d'après le porte-monnaie qu'il a
 * rendu. Le prix d'un article est celui du cercle où il s'achète, le même pour les quatre articles ; ce qui se
 * dépense est ce qui dépasse le seuil du cercle tenu, moins tout ce qui a déjà été dépensé.
 */
public enum ItemOffer {
    /** Déjà acheté dans ce cercle : une coche. */
    OWNED,
    /** Le porte-monnaie n'est pas encore connu (ou n'a pas pu être lu) : rien ne s'achète. */
    UNKNOWN,
    /** Maître ou compte déchu : le statut empêche tout achat. */
    BLOCKED,
    /** Plus cher que ce qui se dépense. */
    SHORT,
    /** Achetable : toucher la ligne demande confirmation. */
    BUY;

    @NonNull
    public static ItemOffer of(boolean owned, @Nullable modelItemWallet wallet, double price) {
        if (owned) return OWNED;
        if (wallet == null) return UNKNOWN;
        if (!wallet.canBuy()) return BLOCKED;
        return price <= wallet.spendable() ? BUY : SHORT;
    }

    /**
     * La part, de 0 à 100, de ce qui se dépense dans le prix. Un prix nul ou négatif vaut un objectif atteint, plutôt
     * qu'une division par zéro.
     */
    public static int percent(double have, double price) {
        if (price <= 0) return 100;
        if (Double.isNaN(have) || have <= 0) return 0;
        return (int) Math.min(100, Math.floor(have * 100 / price));
    }

    /** Ce qu'il resterait à dépenser après l'achat, pour la question de confirmation. */
    public static double leftAfter(@NonNull modelItemWallet wallet, double price) {
        return wallet.spendable() - price;
    }
}
