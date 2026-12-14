package com.project_t48.t8.fonction;

import androidx.annotation.NonNull;
import com.projectt48.T7.records.contentLimits;

/**
 * The limits of the events and surveys the main (master) server applies, read on its card at each start (HiF beta-136,
 * server rules settable by its administration, owner 2026-12-14). T8 checks the same before sending; until the card is
 * read, the limits HiF had before.
 */
public final class ServerLimits {

    private static volatile contentLimits current = contentLimits.defaults();

    private ServerLimits() {
    }

    public static void remember(contentLimits limits) {
        if (limits == null) return;
        current = limits;
    }

    @NonNull
    public static contentLimits current() {
        return current;
    }
}
