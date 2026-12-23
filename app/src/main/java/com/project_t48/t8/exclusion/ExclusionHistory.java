package com.project_t48.t8.exclusion;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.fonction.StringSource;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.enums.enumGroupExclusion;
import com.projectt48.T6.model.modelGroupExclusion;
import com.projectt48.T7.records.result;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The bans and removals that happened while the phone was off (HiF BANNISSEMENTS.md, owner 2026-12-23): at each opening of
 * the stream the history is read on the main server, and what is newer than the last line seen is notified. The first time
 * on this phone, everything is only marked as seen: it is history, not news.
 */
public final class ExclusionHistory {

    static final String TAG = "T8Exclusion";

    /** Shows the notification of a line. */
    public interface Teller {
        void tell(@NonNull String idGroup, @NonNull ExclusionLine line);
    }

    private ExclusionHistory() {
    }

    /** The stream just opened: tells what was missed. */
    public static void catchUp(@NonNull Context context, @NonNull Teller teller) {
        final Context app = context.getApplicationContext();
        t8Call.run(() -> {
            final long seen = seen();
            final List<modelGroupExclusion> lines = read(app);
            if (lines == null) return;
            for (modelGroupExclusion line : missed(lines, seen)) {
                final ExclusionLine told = ExclusionLine.of(StringSource.of(app), line);
                if (told != null) teller.tell(line.idGroup(), told);
            }
            remember(lines);
        });
    }

    /** Blocking: the ban just told by the stream must not be told again at the next opening. */
    public static void markSeen(@NonNull Context app) {
        final List<modelGroupExclusion> lines = read(app);
        if (lines != null) remember(lines);
    }

    /**
     * The lines to tell, the newest of each group: a ban lifted since is not told.
     *
     * @param lines the newest first
     * @param seen  the last line seen, negative the first time
     */
    @NonNull
    static List<modelGroupExclusion> missed(@NonNull List<modelGroupExclusion> lines, long seen) {
        final List<modelGroupExclusion> missed = new ArrayList<>();
        if (seen < 0) return missed;
        final Set<String> groups = new HashSet<>();
        for (modelGroupExclusion line : lines) {
            if (line.idExclusion() <= seen) break;
            if (groups.add(line.idGroup()) && line.kind() != enumGroupExclusion.lifted) missed.add(line);
        }
        return missed;
    }

    @Nullable
    private static List<modelGroupExclusion> read(@NonNull Context app) {
        final String me = fonctionUserPreferences.getIdUserCurrent();
        if (me == null || me.isEmpty()) return null;
        final result<List<modelGroupExclusion>> read = t8Client.get(app).groups().exclusions(me, 0);
        if (!read.successful() || read.value() == null) {
            Log.w(TAG, "historique des bannissements non lu : " + read.reason());
            return null;
        }
        return read.value();
    }

    private static long seen() {
        final String kept = fonctionUserPreferences.readJson(enumRefKeyCommon.exclusionSeen);
        try {
            return kept == null ? -1 : Long.parseLong(kept.trim());
        } catch (NumberFormatException damaged) {
            return -1;
        }
    }

    private static void remember(@NonNull List<modelGroupExclusion> lines) {
        final long last = lines.isEmpty() ? 0 : lines.get(0).idExclusion();
        if (last > seen()) fonctionUserPreferences.writeJson(enumRefKeyCommon.exclusionSeen, String.valueOf(last));
    }
}
