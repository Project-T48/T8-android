package com.project_t48.t8.export;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.project_t48.t8.R;
import com.projectt48.T7.chat.GroupExportFormat;
import com.projectt48.T7.chat.GroupExportRequest;
import com.projectt48.T7.chat.GroupExportResult;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.List;

/**
 * What the screen « Exporter mes groupes » decides, without Android (HiF EXPORT.md §6): the request made from the
 * choices, the name offered for the file, the sentence shown for each outcome. Tested on the JVM.
 */
public final class GroupExportChoice {

    /** The type of the file given to Android's file picker. */
    public static final String MIME_ZIP = "application/zip";

    private static final DateTimeFormatter FILE_DATE = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private GroupExportChoice() {
    }

    /**
     * The request of the choices.
     *
     * @param everyGroup every group of the account, those never opened on this device included
     * @param selected   the groups ticked, read when {@code everyGroup} is off
     * @return the request, or {@code null} when no group is chosen
     */
    @Nullable
    public static GroupExportRequest request(boolean everyGroup, @NonNull Collection<String> selected, boolean others,
                                             boolean thirteenth, @Nullable GroupExportFormat format) {
        if (everyGroup) return GroupExportRequest.everyGroup(others, thirteenth, format);
        final GroupExportRequest request = new GroupExportRequest(List.copyOf(selected), others, thirteenth, format);
        return request.allGroups() ? null : request;
    }

    /** The name offered for the file: {@code hif-export-<date>-<time>.zip}, in the phone's time. */
    @NonNull
    public static String fileName(long nowMillis, @NonNull ZoneId zone) {
        return "hif-export-" + FILE_DATE.format(Instant.ofEpochMilli(nowMillis).atZone(zone)) + ".zip";
    }

    /** The sentence shown once the export is over. */
    @StringRes
    public static int message(@NonNull GroupExportResult.Outcome outcome) {
        return switch (outcome) {
            case DONE -> R.string.export_done;
            case INCOMPLETE -> R.string.export_incomplete;
            case REFUSED -> R.string.export_refused;
            case SESSION -> R.string.export_session;
            // the screen says the minutes with export_busy; this sentence is for who has no delay to give
            case BUSY -> R.string.export_busy_later;
            case UNAVAILABLE -> R.string.export_unavailable;
            case NETWORK -> R.string.export_network;
            case WRITE_FAILED -> R.string.export_write_failed;
            case WRONG_SERVER -> R.string.export_wrong_server;
        };
    }

    /** Is the file worth keeping? Only a whole zip: any other outcome leaves nothing or a cut zip, deleted. */
    public static boolean keepFile(@NonNull GroupExportResult result) {
        return result.done();
    }

    /** The delay of a {@code BUSY} outcome in whole minutes, at least one. */
    public static long minutes(@NonNull GroupExportResult result) {
        return Math.max(1, (result.retryAfterSeconds() + 59) / 60);
    }
}
