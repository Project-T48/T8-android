package com.project_t48.t8.design;

import androidx.annotation.Nullable;

/**
 * The couple of the ambiance (HiF INTERFACE-V2-PARTIES.md, part 6; owner, 2026-12-01: « Propositions +
 * personnaliser »): one colour for the light mode, one for the dark mode, each the T9 default of its mode (cobalt in
 * light, turquoise in dark), one of the four proposals of the boards (amber, steel grey, blue-cyan, violet-indigo) or a
 * colour of the palette of 48.
 *
 * <p>What a screen shows, from what is kept: the colour chosen for its mode once the couple was saved (0 meaning the
 * T9 default chosen); before that, the one colour of before for both modes, or the T9 default of the mode.
 */
public final class AmbianceCouple {

    private AmbianceCouple() {
    }

    /**
     * The colour of the ambiance of one mode.
     *
     * @param chosen        the colour kept for this mode: {@code null} while the couple was never saved, 0 for the
     *                      T9 default chosen
     * @param before        the one colour chosen before the couple, 0 if none
     * @param defaultOfMode the T9 default of this mode
     */
    public static int resolve(@Nullable Integer chosen, int before, int defaultOfMode) {
        if (chosen != null) return chosen != 0 ? chosen : defaultOfMode;
        return before != 0 ? before : defaultOfMode;
    }

    /**
     * What the window keeps for a mode: the T9 default as 0 (so that a later change of that default reaches it), any
     * other colour as it is.
     */
    public static int kept(int shown, int defaultOfMode) {
        return shown == defaultOfMode ? 0 : shown;
    }
}
