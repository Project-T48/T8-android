package com.project_t48.t8.adapter.publicinfo;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterInfoUserInGroup;
import com.project_t48.t8.databinding.FragmentGroupListBinding;
import com.project_t48.t8.model.modelPublicInfo;
import com.project_t48.t8.session.ChatSession;

/**
 * La page « membres » de la fiche : la liste des membres du groupe. Le layout est celui de la liste des
 * groupes, que la fiche partage.
 */
final class PublicInfoUserInGroupHolder extends PublicInfoHolder {

    @NonNull
    private final FragmentGroupListBinding views;
    /**
     * La fiche dont la liste des membres est posée : elle ne dépend que d'elle, l'adaptateur n'est refait que
     * si la fiche change.
     */
    @Nullable
    private modelPublicInfo bound;
    /**
     * La session de chat : les profils des membres et leurs avatars.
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
        // ce fond n'est pas dans le layout, que partage la liste des groupes : il se pose ici, en verre comme ceux des layouts
        views.dynamic.setBackground(ContextCompat.getDrawable(context, R.drawable.shadow_type2));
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
