package com.project_t48.t8.chat.cards;

import androidx.annotation.Nullable;

/** What a card of the chat makes of HiF's refusals (HiF CONTENUS-CHAT.md). Pure. */
final class ChatCardRules {

    private ChatCardRules() {
    }

    /**
     * Is the content gone for this reader, for good: deleted or erased ({@code access}), a group it may no longer read
     * ({@code access}), an author on the other side of the 13th circle ({@code circle13}), the map turned off on the
     * instance for an event ({@code disabled}), an id HiF does not take ({@code var})? A failure of the network, of the
     * session or of the server is worth another try.
     */
    static boolean gone(@Nullable String reason) {
        if (reason == null) return false;
        return switch (reason) {
            case "access", "circle13", "disabled", "var" -> true;
            default -> false;
        };
    }

    /** A card is read again this long after the hour it changes at: HiF sees it changed by then. */
    static final long AFTER_MILLIS = 1000;

    /**
     * How long before reading a card again at {@code at} (a survey's closing, an event's start or end), or -1 when that
     * hour is past or further than {@code max} (the card is read again when it is shown again).
     */
    static long delayUntil(long at, long now, long max) {
        if (at <= now || at - now > max) return -1;
        return at - now + AFTER_MILLIS;
    }

    /** The first of these hours still to come, or 0 when none is. */
    static long nextHour(long now, long... hours) {
        long next = 0;
        for (long hour : hours) {
            if (hour > now && (next == 0 || hour < next)) next = hour;
        }
        return next;
    }
}
