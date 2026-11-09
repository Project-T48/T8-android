package com.project_t48.t8.profile;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.interfaces.interfaceNotifyCircleUserChange;
import com.projectt48.T6.model.modelCirclePurchase;
import com.projectt48.T6.model.modelUserWs;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * Tells the profile screen that the circles of the connected user really changed (AD-143).
 *
 * <p>The only place where the application learns it is the profile of the user itself, which the stream
 * delivers whenever it is asked for. Since points v2 that profile carries what HiF computed: the circle
 * held, the display time of the messages and the purchase flags of every circle (HiF lists every circle
 * each time, so the set of identifiers alone never changes). The stream sends the same profile again and
 * again (each time a group is opened), so a delivery is not a change: the state of the profile already
 * known is compared with that of the one received, and the listener is called only when it differs. The first profile ever seen has nothing to be compared with and
 * is not a change either: a screen builds its state from the current data when it is created.
 *
 * <p>The comparison is made on the thread that delivers the profile, before the new profile replaces
 * the old one in the directory; the listener decides on which thread it works (the activity posts to the
 * display thread, and ignores the call once it is destroyed). Nothing here retains a screen.
 */
public final class CircleChangeWatcher {

    private CircleChangeWatcher() {
    }

    /**
     * What a profile says about the rights of its user, as one sorted list: the circle held, the display
     * time, then one entry per circle with its flags (circle reached, items bought). The order in which the
     * server lists the circles is not a change. A profile that says nothing (or none) has an empty list.
     */
    @NonNull
    public static List<String> stateOf(@Nullable modelUserWs user) {
        if (user == null) return Collections.emptyList();
        final ArrayList<String> state = new ArrayList<>();
        if (user.getIdCircle() != null && !user.getIdCircle().isEmpty()) state.add("held " + user.getIdCircle());
        if (user.getTimeDisplay() > 0) state.add("time " + user.getTimeDisplay());
        final List<modelCirclePurchase> purchases = user.getModelCirclePurchases();
        if (purchases != null) {
            for (modelCirclePurchase purchase : purchases) {
                if (purchase == null) continue;
                state.add("circle " + (purchase.getIdCircle() != null ? purchase.getIdCircle() : "") + " "
                        + (purchase.isCircle() ? "c" : "-") + (purchase.isTimeDisplays() ? "t" : "-")
                        + (purchase.isSizeExtraUser() ? "s" : "-") + (purchase.isNumberExtraUser() ? "n" : "-")
                        + (purchase.isNumberUserConvers() ? "u" : "-"));
            }
        }
        Collections.sort(state);
        return state;
    }

    /**
     * Whether the rights differ between the profile known and the profile received. No profile known
     * (first sight) or none received is not a change.
     */
    public static boolean changed(@Nullable modelUserWs known, @Nullable modelUserWs received) {
        if (known == null || received == null) return false;
        return !stateOf(known).equals(stateOf(received));
    }

    /**
     * Calls the listener once if, among the profiles just received, the one of the connected user has
     * other rights than the one known.
     *
     * @param idCurrent the connected user
     * @param known     the profile of that user already in the directory, read before the new ones are stored
     * @param received  the profiles delivered
     * @param listener  told of the change, at most once per call; may be {@code null}
     * @return whether the listener was called
     */
    public static boolean onProfilesReceived(@Nullable String idCurrent, @Nullable modelUserWs known,
                                             @NonNull Collection<modelUserWs> received,
                                             @Nullable interfaceNotifyCircleUserChange listener) {
        if (idCurrent == null || listener == null) return false;

        for (modelUserWs user : received) {
            if (user == null || !idCurrent.equals(user.getIdUser())) continue;
            if (!changed(known, user)) return false;
            listener.notifyCircleChange();
            return true;
        }
        return false;
    }
}
