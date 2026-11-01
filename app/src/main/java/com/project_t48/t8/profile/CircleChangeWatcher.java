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
 * delivers whenever it is asked for (and which carries the circles bought so far). The stream sends the
 * same profile again and again (each time a group is opened), so a delivery is not a change: the circles
 * of the profile already known are compared with those of the one received, and the listener is called
 * only when the set of circles differs. The first profile ever seen has nothing to be compared with and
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
     * The identifiers of the circles of a profile, sorted: the order in which the server lists them is
     * not a change. A profile without circles (or none) has an empty list.
     */
    @NonNull
    public static List<String> circlesOf(@Nullable modelUserWs user) {
        final List<modelCirclePurchase> purchases = user != null ? user.getModelCirclePurchases() : null;
        if (purchases == null || purchases.isEmpty()) return Collections.emptyList();

        final ArrayList<String> ids = new ArrayList<>();
        for (modelCirclePurchase purchase : purchases) {
            if (purchase != null) ids.add(purchase.getIdCircle() != null ? purchase.getIdCircle() : "");
        }
        Collections.sort(ids);
        return ids;
    }

    /**
     * Whether the circles differ between the profile known and the profile received. No profile known
     * (first sight) or none received is not a change.
     */
    public static boolean changed(@Nullable modelUserWs known, @Nullable modelUserWs received) {
        if (known == null || received == null) return false;
        return !circlesOf(known).equals(circlesOf(received));
    }

    /**
     * Calls the listener once if, among the profiles just received, the one of the connected user has
     * other circles than the one known.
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
