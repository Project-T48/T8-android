package com.project_t48.t8.fonction;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.projectt48.T6.model.modelRequestGroup;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The rows of group requests kept on the device (one file for every action: followed, asked, banned…). Pure.
 *
 * <p>Bug of 2026-12-06: following a group read only the « suivi » rows, added one, and wrote that list back as the whole
 * file, so every pending request and every other row was lost. Each change now starts from all the rows.
 */
public final class RequestRows {

    private RequestRows() {
    }

    /** All the rows, with {@code joined} in place of the « suivi » rows of its group (following again never doubles). */
    @NonNull
    public static ArrayList<modelRequestGroup> withJoin(@NonNull List<modelRequestGroup> all,
                                                        @NonNull modelRequestGroup joined) {
        final ArrayList<modelRequestGroup> rows = new ArrayList<>(all.size() + 1);
        for (modelRequestGroup row : all) {
            if (row == null) continue;
            if (Objects.equals(row.getIdGroup(), joined.getIdGroup())
                    && row.getRefActionGroupSuivi() == enumRefActionGroupSuivi.suivi) continue;
            rows.add(row);
        }
        rows.add(joined);
        return rows;
    }

    /**
     * All the rows; the « suivi » rows of {@code idGroup} take {@code action} (an action on a private group the account
     * follows). The other rows stay as they are.
     */
    @NonNull
    public static ArrayList<modelRequestGroup> withAction(@NonNull List<modelRequestGroup> all, @Nullable String idGroup,
                                                          @NonNull enumRefActionGroupSuivi action) {
        final ArrayList<modelRequestGroup> rows = new ArrayList<>(all.size());
        for (modelRequestGroup row : all) {
            if (row == null) continue;
            if (idGroup != null && idGroup.equals(row.getIdGroup())
                    && row.getRefActionGroupSuivi() == enumRefActionGroupSuivi.suivi) {
                row.setRefActionGroupSuivi(action);
            }
            rows.add(row);
        }
        return rows;
    }
}
