package com.project_t48.t8.newgroup;

import androidx.annotation.NonNull;

import com.google.android.material.tabs.TabLayout;
import com.project_t48.t8.R;
import com.project_t48.t8.design.PillTabs;
import com.projectt48.T6.enums.enumTypeGroup;

import java.util.function.Consumer;

/**
 * Le choix du type du nouveau groupe. v2 (HiF INTERFACE-V2-PARTIES.md, part 4; owner, 2026-11-30: « Cartes +
 * pastilles »): three pills, Public, Protégé, Privé, instead of the drop-down list (whose labels were in English); the
 * position of the pill chosen names the type, in the order of {@link #TYPES}.
 */
final class GroupTypePills {

    /**
     * Les types de groupe, dans l'ordre des pastilles.
     */
    private static final enumTypeGroup[] TYPES = {enumTypeGroup.Public, enumTypeGroup.Protected, enumTypeGroup.Private};
    /** The labels of the pills, in the same order (the French names the search of groups already gives). */
    private static final int[] LABELS = {R.string.group_search_type_public, R.string.group_search_type_protected,
            R.string.group_search_type_private};

    private GroupTypePills() {
    }

    /**
     * Le type à cette place ; hors des pastilles, un groupe public.
     */
    @NonNull
    static enumTypeGroup typeAt(int position) {
        return position >= 0 && position < TYPES.length ? TYPES[position] : enumTypeGroup.Public;
    }

    /**
     * Le nombre de types proposés.
     */
    static int count() {
        return TYPES.length;
    }

    /**
     * Pose les pastilles (« Public » choisie, comme la liste le faisait) et annonce le type à chaque choix.
     */
    static void install(@NonNull TabLayout tabs, @NonNull Consumer<enumTypeGroup> onChosen) {
        PillTabs.dress(tabs);
        tabs.removeAllTabs();
        for (int label : LABELS) tabs.addTab(tabs.newTab().setText(label));
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                onChosen.accept(typeAt(tab.getPosition()));
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
        onChosen.accept(typeAt(tabs.getSelectedTabPosition()));
    }
}
