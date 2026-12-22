package com.project_t48.t8.adapter;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;

import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelRequestGroup;

import java.util.Objects;
import com.projectt48.T7.chat.GroupRows;

/**
 * How RecyclerView compares two publications of the group list.
 *
 * <p>Two rows are the same when they show the same group (same identifier) or the same request (same group, same
 * requester). Their content is the same when they show the same object at the same revision ({@link GroupRows.Row}):
 * a group read again from the server is another object, so its row is redrawn; a group that stayed the same is not,
 * and inserting a neighbour does not disturb the rows that do not move. What the stream changes on a row's own object
 * — a group marked as reported — is declared to the model ({@link GroupRows#touchGroup}), which moves the row to the
 * next revision.
 */
final class GroupListDiff extends DiffUtil.ItemCallback<GroupRows.Row> {

    @Override
    public boolean areItemsTheSame(@NonNull GroupRows.Row oldRow, @NonNull GroupRows.Row newRow) {
        if (oldRow.item() instanceof modelGroup oldGroup && newRow.item() instanceof modelGroup newGroup) {
            // the same id on two servers is two groups
            return oldRow.server().equals(newRow.server()) && Objects.equals(oldGroup.getIdGroup(), newGroup.getIdGroup());
        }
        if (oldRow.item() instanceof modelRequestGroup oldRequest && newRow.item() instanceof modelRequestGroup newRequest) {
            return GroupRows.sameRequest(oldRequest, newRequest);
        }
        return false;
    }

    @Override
    public boolean areContentsTheSame(@NonNull GroupRows.Row oldRow, @NonNull GroupRows.Row newRow) {
        return oldRow.equals(newRow);
    }
}
