package com.project_t48.t8.chat.cards;

import androidx.annotation.Nullable;

/** What a card of the chat makes of HiF's refusals (HiF CONTENUS-CHAT.md). Pure. */
final class ChatCardRules {

    private ChatCardRules() {
    }

    /**
     * Is the content gone for this reader, for good: deleted or erased ({@code access}), a group it may no longer read
     * ({@code access}), an author the thirteenth circle keeps apart ({@code circle13}), the map turned off on the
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
}
