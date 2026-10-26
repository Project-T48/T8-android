package com.project_t48.t8.adapter.publicinfo;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterInfoUserInGroup;
import com.project_t48.t8.databinding.FragmentGroupListBinding;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.model.modelPublicInfo;

/**
 * La page « membres » de la fiche : la liste des membres du groupe. Le layout est celui de la liste des
 * groupes, que la fiche partage.
 */
public final class PublicInfoUserInGroupHolder extends PublicInfoHolder {

    @NonNull
    private final FragmentGroupListBinding views;
    /**
     * La fiche dont la liste des membres est posée : elle ne dépend que d'elle, l'adaptateur n'est refait que
     * si la fiche change.
     */
    @Nullable
    private modelPublicInfo bound;

    public PublicInfoUserInGroupHolder(@NonNull FragmentGroupListBinding views) {
        super(views.getRoot());
        this.views = views;
        final Context context = itemView.getContext();

        views.infoReportGroup.setText(R.string.list_user_group);
        // ce fond n'est pas dans le layout, que partage la liste des groupes : il est teinté ici
        views.dynamic.setBackground(ContextCompat.getDrawable(context, R.drawable.shadow_type2));
        fonctionUserPreferences.tintSurface(views.dynamic);
        views.dynamic.setLayoutManager(new LinearLayoutManager(context));
    }

    @NonNull
    public static PublicInfoUserInGroupHolder create(@NonNull ViewGroup parent) {
        return new PublicInfoUserInGroupHolder(
                FragmentGroupListBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void bind(@NonNull modelPublicInfo info) {
        if (bound == info) return;
        bound = info;
        views.dynamic.setAdapter(new adapterInfoUserInGroup(itemView.getContext(), info));
    }
}
