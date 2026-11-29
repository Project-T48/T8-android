package com.project_t48.t8.chat;

import androidx.annotation.NonNull;

import com.project_t48.t8.client.LogcatJournal;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T7.chat.Drafts;
import com.projectt48.T7.chat.MurmurBoard;
import com.projectt48.T7.chat.MurmurFrames;
import com.projectt48.T7.host.Clock;
import com.projectt48.T7.host.Journal;

/**
 * The chat state T7 keeps for the whole application (phase 2 of HiF T8-VERS-T7.md): who murmurs in each group, the
 * drafts, and the clock the message timers read. One of each for every chat pane, the Sanctuary's and the favourites'
 * alike.
 *
 * <p>T8 only gives what is Android's: the setting « Partager mes brouillons entre mes appareils », the display thread,
 * Logcat. The TempleSession of phase 3 will hold this state instead of this class.
 */
public final class ChatState {

    private static final Journal JOURNAL = new LogcatJournal();
    private static final Clock CLOCK = Clock.system(JOURNAL);
    private static final MurmurBoard MURMURS = MurmurBoard.create();
    private static final Drafts DRAFTS = Drafts.create(fonctionUserPreferences::isShareDrafts, CLOCK,
            fonctionCallHandlerSecure::runOnUiThread);
    private static final MurmurFrames FRAMES = MurmurFrames.create(MURMURS, DRAFTS, CLOCK, JOURNAL);

    private ChatState() {
    }

    /** Who is typing, per group of each Temple. */
    @NonNull
    public static MurmurBoard murmurs() {
        return MURMURS;
    }

    /** The drafts, per group of each Temple. */
    @NonNull
    public static Drafts drafts() {
        return DRAFTS;
    }

    /** The clock of the chat state: the time, and the timers of T7. */
    @NonNull
    public static Clock clock() {
        return CLOCK;
    }

    /** What the streams say about typing: to the board and to the drafts. */
    @NonNull
    public static MurmurFrames frames() {
        return FRAMES;
    }
}
