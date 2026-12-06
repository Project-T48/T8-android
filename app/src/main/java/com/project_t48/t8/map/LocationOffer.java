package com.project_t48.t8.map;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.chat.GroupContentRules;
import com.projectt48.T6.enums.enumGroupContent;
import com.projectt48.T6.model.modelCircleRights;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T7.api.maps;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Whether T8 offers to send a location in a group (HiF CARTE.md §2 and §4.1), and why not: the same conditions as HiF's
 * {@code insertMessageLocation}, checked in the same order, so that T8 never offers what HiF refuses (owner,
 * 2026-12-01: « Le système ne devrait pas proposer la localisation si HiF ne le permet pas »).
 * <ol>
 *   <li>the HiF of the group offers the map (its « Contenus » page; {@code disabled} otherwise);</li>
 *   <li>the group allows locations (its creator's restriction, plus what the HiF switched off, which HiF adds to every
 *   group's {@code forbiddenContent});</li>
 *   <li>the account holds « contenus complexes » ({@code complex}): without it the tile is hidden too (owner,
 *   2026-12-06: « Oui, la masquer », replacing for the location the tile that led to the purchase, rule of 2026-11-14
 *   and tests G8 of 2026-11-24, which still holds for the surveys and the events); rights not read yet hide it as
 *   well, since nothing says HiF would take it;</li>
 *   <li>HiF can read a city from the address of the phone, or the user adds the precise position ({@code located}).</li>
 * </ol>
 * HiF checks everything again; this only spares offering what it would refuse.
 *
 * <p>Pure, apart from what it remembers of the servers' {@code located} answers during the run: tested alone.
 */
public final class LocationOffer {

    /** Why a location is offered or not, in the order HiF checks it. */
    public enum Verdict {
        /** Offered. */
        OFFERED,
        /** No group shown, or a group without id. */
        NO_GROUP,
        /** The HiF of the group switched its map off. */
        MAP_OFF,
        /** The group forbids locations. */
        GROUP_FORBIDS,
        /** The account does not hold « contenus complexes » on the group's server, or its rights are not read yet. */
        NOT_BOUGHT;

        public boolean offered() {
            return this == OFFERED;
        }
    }

    /** The purchase « contenus complexes » as the account holds it on the group's server. */
    public enum ComplexRight {
        /** Held (bought, or a Master). */
        HELD,
        /** The rights of the server are not read yet. */
        NOT_READ,
        /** Not held, for sale. */
        FOR_SALE,
        /** Not held, and the account's circle sells nothing (a fallen account, T6 {@code modelCircleRights.fallen}). */
        CLOSED
    }

    /** The servers that could not read a city from the phone's address during this run (their address). */
    private static final Set<String> CITY_NOT_FOUND = ConcurrentHashMap.newKeySet();

    private LocationOffer() {
    }

    /**
     * Is a location offered in this group?
     *
     * @param mapOffered whether the server of the group offers the map ({@code fonction.InstanceContents})
     * @param right      the purchase « contenus complexes » on the server of the group ({@link #complexRight})
     */
    @NonNull
    public static Verdict of(@Nullable modelGroup group, boolean mapOffered, @NonNull ComplexRight right) {
        if (group == null || group.getIdGroup() == null || group.getIdGroup().isEmpty()) return Verdict.NO_GROUP;
        if (!mapOffered) return Verdict.MAP_OFF;
        if (!GroupContentRules.allows(group, enumGroupContent.location)) return Verdict.GROUP_FORBIDS;
        if (right != ComplexRight.HELD) return Verdict.NOT_BOUGHT;
        return Verdict.OFFERED;
    }

    /** The purchase « contenus complexes » of these rights. */
    @NonNull
    public static ComplexRight complexRight(@Nullable modelCircleRights rights) {
        if (rights == null) return ComplexRight.NOT_READ;
        if (rights.complexContent()) return ComplexRight.HELD;
        return rights.fallen() ? ComplexRight.CLOSED : ComplexRight.FOR_SALE;
    }

    /** The words of the log for a verdict. */
    @NonNull
    public static String describe(@NonNull Verdict verdict) {
        return switch (verdict) {
            case OFFERED -> "proposée";
            case NO_GROUP -> "pas proposée : aucun groupe affiché";
            case MAP_OFF -> "pas proposée : le serveur du groupe a coupé sa carte (« disabled »)";
            case GROUP_FORBIDS -> "pas proposée : le groupe n'accepte pas les localisations";
            case NOT_BOUGHT -> "pas proposée : pas d'achat « contenus complexes » sur ce serveur (ou droits pas encore lus)";
        };
    }

    // ------------------------------------------------------------------ the city read from the address

    /**
     * Should the window tick the precise position first? Yes once the server answered {@code located} during this
     * run: it found no city for the phone's address (a local network, or its address base not downloaded yet), so a
     * location without the precise position would be refused again.
     */
    public static boolean preciseFirst(@Nullable String server) {
        return CITY_NOT_FOUND.contains(key(server));
    }

    /**
     * Notes what the server answered to a location sent.
     *
     * @param fine   whether the precise position was sent
     * @param reason {@code null} for a success, else HiF's reason
     * @return true when this answer changes what the window ticks first (for the log)
     */
    public static boolean heard(@Nullable String server, boolean fine, @Nullable String reason) {
        if (maps.REASON_LOCATED.equals(reason)) return CITY_NOT_FOUND.add(key(server));
        // a location without the precise position recorded: the server found the city this time
        if (reason == null && !fine) return CITY_NOT_FOUND.remove(key(server));
        return false;
    }

    /** Tests: forgets the servers' answers. */
    static void forget() {
        CITY_NOT_FOUND.clear();
    }

    @NonNull
    private static String key(@Nullable String server) {
        return server == null ? "" : server;
    }
}
