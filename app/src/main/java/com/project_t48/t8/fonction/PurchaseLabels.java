package com.project_t48.t8.fonction;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.project_t48.t8.R;
import com.project_t48.t8.enumClass.enumParamCircle;
import com.projectt48.T6.enums.enumRefCircleCommon;
import com.projectt48.T6.model.modelCircleRights;
import com.projectt48.T7.account.ItemOffer;

/**
 * Les libellés de la boutique de cercles : ce que débloque un cercle, et ce qu'un cercle acquis
 * ajoute à chaque article.
 *
 * <h2>Pourquoi</h2>
 * Les textes étaient des éléments de deux tableaux de ressources lus par position
 * ({@code newRewardCircle[3]}, {@code value_name_purchase[i + 1]}) : le n-ième élément devait
 * correspondre à la n-ième valeur d'une énumération, sans que rien ne le vérifie (RS-40). Insérer
 * une valeur dans {@code enumRefCircleCommon} aurait affiché le texte « ce cercle n'est pas encore
 * disponible » sur un article. Ici le lien se dit par le nom de la valeur.
 */
public final class PurchaseLabels {

    /**
     * Les articles d'un cercle acquis, dans l'ordre où l'écran les montre.
     */
    private static final enumRefCircleCommon[] ITEMS = {
            enumRefCircleCommon.sizeExtraUser,
            enumRefCircleCommon.numberExtraUser,
            enumRefCircleCommon.numberUserConvers,
            enumRefCircleCommon.timeDisplay,
            // the favourite instances followed in real time (HiF beta-59; 0 for every circle for now)
            enumRefCircleCommon.liveConnections,
    };

    private PurchaseLabels() {
    }

    /**
     * Les articles qu'un cercle annonce, bornés à ceux que l'application sait nommer : le serveur peut
     * en annoncer plus que les libellés n'en connaissent.
     */
    @NonNull
    public static enumRefCircleCommon[] items(int announced) {
        final int count = Math.max(0, Math.min(announced, ITEMS.length));
        final enumRefCircleCommon[] items = new enumRefCircleCommon[count];
        System.arraycopy(ITEMS, 0, items, 0, count);
        return items;
    }

    /**
     * Le libellé d'un article, ou 0 pour ce qui n'en est pas un (le cercle lui-même).
     */
    @StringRes
    public static int item(@Nullable enumRefCircleCommon reference) {
        if (reference == null) return 0;
        return switch (reference) {
            case sizeExtraUser -> R.string.purchase_item_size;
            case numberExtraUser -> R.string.purchase_item_media_count;
            case numberUserConvers -> R.string.purchase_item_users;
            case timeDisplay -> R.string.purchase_item_time;
            case liveConnections -> R.string.purchase_item_live;
            default -> 0;
        };
    }

    /**
     * La ligne qui annonce un droit que le cercle débloque, ou 0 pour un droit que l'application ne
     * sait pas nommer (un serveur plus récent que l'application).
     *
     * @param reward le nom d'une valeur de {@link enumParamCircle}, tel que le serveur l'envoie
     */
    @StringRes
    public static int reward(@Nullable String reward) {
        if (reward == null) return 0;
        if (reward.equals(enumParamCircle.modifMessage.name())) return R.string.purchase_reward_modif_message;
        if (reward.equals(enumParamCircle.imageMedia.name())) return R.string.purchase_reward_image;
        if (reward.equals(enumParamCircle.sonMedia.name())) return R.string.purchase_reward_sound;
        if (reward.equals(enumParamCircle.videoMedia.name())) return R.string.purchase_reward_video;
        if (reward.equals(enumParamCircle.createProtectedGroup.name())) return R.string.purchase_reward_protected_group;
        if (reward.equals(enumParamCircle.createPrivateGroup.name())) return R.string.purchase_reward_private_group;
        return 0;
    }

    /**
     * Le message d'un achat refusé, d'après le code du serveur (route {@code buyItem}) : {@code status} (Maître ou
     * compte déchu), {@code circle13} (compte banni), {@code circle}, {@code above}, {@code owned}, {@code points} ;
     * tout autre code (réseau, base,
     * session) donne le message générique.
     */
    @StringRes
    public static int refusal(@Nullable String code) {
        if (code == null) return R.string.purchase_refused_other;
        return switch (code) {
            case "status" -> R.string.purchase_refused_status;
            // a banished account buys nothing while the banishment lasts (HiF APRES-TESTS.md §11)
            case "circle13" -> R.string.purchase_refused_circle13;
            case "circle" -> R.string.purchase_refused_circle;
            case "above" -> R.string.purchase_refused_above;
            case "owned" -> R.string.purchase_refused_owned;
            case "points" -> R.string.purchase_refused_points;
            // an identity entered from another master buys on that master only (defect D21 of the tests of 2026-11-25:
            // it got the generic message)
            case "notMaster" -> R.string.purchase_refused_not_master;
            default -> R.string.purchase_refused_other;
        };
    }

    /**
     * Why an item cannot be bought while HiF says this account buys nothing (its wallet's {@code canBuy} false): « Maître
     * ou déchu » only when its rights say so (T7 {@link ItemOffer#blockedByStatus}); HiF also refuses a banished account
     * and an identity entered from another master, which the wallet does not tell apart (owner, 2026-12-06).
     */
    @StringRes
    public static int blocked(@Nullable modelCircleRights rights) {
        return ItemOffer.blockedByStatus(rights) ? refusal("status") : R.string.purchase_spendable_blocked;
    }

    /** A display time in ms as hours, with the minutes when it is not a whole number of hours: « 2 h », « 1 h 30 ». */
    @NonNull
    public static String hours(long ms) {
        final long minutes = Math.max(0, ms) / 60_000L;
        final long hours = minutes / 60;
        final long rest = minutes % 60;
        if (hours == 0) return rest + " min";
        return rest == 0 ? hours + " h" : hours + " h " + (rest < 10 ? "0" : "") + rest;
    }

    /**
     * The message of a refused purchase of the right « contenus complexes » (defect D21): {@code owned} is not « already
     * bought in this circle » there (a Master has the right without buying it); every other code as for an item.
     */
    @StringRes
    public static int complexRefusal(@Nullable String code) {
        if ("owned".equals(code)) return R.string.complex_content_refused_owned;
        return refusal(code);
    }
}
