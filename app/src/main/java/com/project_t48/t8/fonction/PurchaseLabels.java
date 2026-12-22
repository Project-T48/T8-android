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
 * The labels of the circle shop: what a circle unlocks, and what a circle acquired adds to each item.
 *
 * <h2>Why</h2>
 * The texts were elements of two resource arrays read by position ({@code newRewardCircle[3]}, {@code
 * value_name_purchase[i + 1]}): the nth element had to match the nth value of an enumeration, without anything
 * checking it (RS-40). Inserting a value in {@code enumRefCircleCommon} would have displayed the text « ce cercle
 * n'est pas encore disponible » on an item. Here the link is stated by the value's name.
 */
public final class PurchaseLabels {

    /**
     * The items of a circle acquired, in the order in which the screen shows them.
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
     * The items a circle announces, limited to those the application can name: the server may announce more than the
     * labels know.
     */
    @NonNull
    public static enumRefCircleCommon[] items(int announced) {
        final int count = Math.max(0, Math.min(announced, ITEMS.length));
        final enumRefCircleCommon[] items = new enumRefCircleCommon[count];
        System.arraycopy(ITEMS, 0, items, 0, count);
        return items;
    }

    /**
     * The label of an item, or 0 for what is not one (the circle itself).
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
     * The line that announces a right the circle unlocks, or 0 for a right the application cannot name (a server more
     * recent than the application).
     *
     * @param reward the name of a value of {@link enumParamCircle}, as the server sends it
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
     * The message of a refused purchase, from the server's code ({@code buyItem} route): {@code status} (Master or
     * fallen account), {@code circle13} (banned account), {@code circle}, {@code above}, {@code owned}, {@code
     * points}; any other code (network, database, session) gives the generic message.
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
