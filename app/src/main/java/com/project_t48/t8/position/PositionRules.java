package com.project_t48.t8.position;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.map.MapPoint;
import com.project_t48.t8.map.MapRules;
import com.projectt48.T6.model.modelSharedPosition;
import com.projectt48.T7.api.positions;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.LongFunction;

/** What the shared positions decide without Android (HiF APRES-TESTS.md §1). */
public final class PositionRules {

    private PositionRules() {
    }

    /**
     * Does this refusal end a followed sharing for good? The map switched off, the group forbids the locations, the
     * account is no longer a member: sending again would be refused again. A network failure does not: the next move
     * tries again.
     */
    public static boolean endsTheSharing(@Nullable String reason) {
        return positions.REASON_DISABLED.equals(reason) || positions.REASON_FORBIDDEN.equals(reason)
                || positions.REASON_ACCESS.equals(reason);
    }

    /**
     * The positions as points of the map: the member's name, and until when it is shown.
     *
     * @param names the name of a member from their id (the id itself while unknown)
     * @param until the text of « until » for a time
     */
    @NonNull
    public static List<MapPoint> points(@NonNull List<modelSharedPosition> positions,
                                        @NonNull Function<String, String> names, @NonNull LongFunction<String> until) {
        final List<MapPoint> points = new ArrayList<>();
        for (modelSharedPosition position : positions) {
            if (position == null || !MapRules.onEarth(position.latitude(), position.longitude())) continue;
            points.add(new MapPoint(position.latitude(), position.longitude(), names.apply(position.idUser()),
                    until.apply(position.until())));
        }
        return points;
    }
}
