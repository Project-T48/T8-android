package com.project_t48.t8.adapter.publicinfo;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterInfoUserInGroup;
import com.project_t48.t8.databinding.FragmentGroupListBinding;
import com.project_t48.t8.model.modelPublicInfo;
import com.project_t48.t8.session.ChatSession;

/**
 * The « members » page of the sheet: the list of the group's members. The layout is the group list's, which the sheet
 * shares.
 */
final class PublicInfoUserInGroupHolder extends PublicInfoHolder {

    @NonNull
    private final FragmentGroupListBinding views;
    /**
     * The sheet whose member list is set: it depends on nothing else, the adapter is only rebuilt if the sheet
     * changes.
     */
    @Nullable
    private modelPublicInfo bound;
    /**
     * The chat session: the members' profiles and their avatars.
     */
    @NonNull
    private final ChatSession session;

    PublicInfoUserInGroupHolder(@NonNull FragmentGroupListBinding views, @NonNull ChatSession session) {
        super(views.getRoot());
        this.views = views;
        this.session = session;
        final Context context = itemView.getContext();

        // the title of the members (the state banner of the shared layout stays hidden here)
        views.listTitle.setText(R.string.list_user_group);
        views.listTitle.setVisibility(View.VISIBLE);
        // v2 (part 4): the title in a micro-card; each member is a glass card of its own (UserRequestRowHolder)
        views.listTitle.setBackground(com.project_t48.t8.design.Look.of(context).micro(true));
        views.dynamic.setLayoutManager(new LinearLayoutManager(context));
    }

    @NonNull
    static PublicInfoUserInGroupHolder create(@NonNull ViewGroup parent, @NonNull ChatSession session) {
        return new PublicInfoUserInGroupHolder(
                FragmentGroupListBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false), session);
    }

    @Override
    public void bind(@NonNull modelPublicInfo info) {
        if (bound == info) return;
        bound = info;
        views.dynamic.setAdapter(new adapterInfoUserInGroup(itemView.getContext(), session, info));
    }
}
