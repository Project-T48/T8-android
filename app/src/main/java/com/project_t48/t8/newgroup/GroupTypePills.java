package com.project_t48.t8.newgroup;

import androidx.annotation.NonNull;

import com.google.android.material.tabs.TabLayout;
import com.project_t48.t8.R;
import com.project_t48.t8.design.PillTabs;
import com.projectt48.T6.enums.enumTypeGroup;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

/**
 * The choice of the new group's type. v2 (HiF INTERFACE-V2-PARTIES.md, part 4; owner, 2026-11-30: « Cartes +
 * pastilles »): three pills, Public, Protégé, Privé, instead of the drop-down list (whose labels were in English); the
 * pill chosen carries the type, in the order of {@link #TYPES}.
 */
final class GroupTypePills {

    /**
     * The group types, in the order of the pills.
     */
    private static final enumTypeGroup[] TYPES = {enumTypeGroup.Public, enumTypeGroup.Protected, enumTypeGroup.Private};
    /** The labels of the pills, in the same order (the French names the search of groups already gives). */
    private static final int[] LABELS = {R.string.group_search_type_public, R.string.group_search_type_protected,
            R.string.group_search_type_private};

    private GroupTypePills() {
    }

    /**
     * The types offered, in the order of the pills.
     *
     * @param protectedOffered false in the 13th circle, where no protected group is created (HiF UNDERGROUND.md §6.3)
     */
    @NonNull
    static List<enumTypeGroup> offered(boolean protectedOffered) {
        final List<enumTypeGroup> offered = new ArrayList<>(Arrays.asList(TYPES));
        if (!protectedOffered) offered.remove(enumTypeGroup.Protected);
        return offered;
    }

    /** The type a pill carries: the protected one may be missing, the place alone does not say it. */
    @NonNull
    private static enumTypeGroup typeOf(@androidx.annotation.Nullable TabLayout.Tab tab) {
        return tab != null && tab.getTag() instanceof enumTypeGroup type ? type : enumTypeGroup.Public;
    }

    /**
     * Sets the pills (« Public » chosen, as the list did) and announces the type at each choice.
     *
     * @param protectedOffered see {@link #offered}
     */
    static void install(@NonNull TabLayout tabs, boolean protectedOffered, @NonNull Consumer<enumTypeGroup> onChosen) {
        PillTabs.dress(tabs);
        tabs.removeAllTabs();
        final List<enumTypeGroup> offered = offered(protectedOffered);
        for (int i = 0; i < LABELS.length; i++) {
            if (offered.contains(TYPES[i])) {
                tabs.addTab(tabs.newTab().setText(LABELS[i]).setTag(TYPES[i]));
            }
        }
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                onChosen.accept(typeOf(tab));
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
        onChosen.accept(typeOf(tabs.getTabAt(tabs.getSelectedTabPosition())));
    }
}
