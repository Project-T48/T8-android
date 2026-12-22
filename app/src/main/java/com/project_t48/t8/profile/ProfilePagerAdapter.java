package com.project_t48.t8.profile;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.Lifecycle;
import androidx.viewpager2.adapter.FragmentStateAdapter;

/**
 * The pages of the profile: « Compte », « Cercle » and, for a user who is not sanctioned, « Achats ».
 *
 * <p>A {@link FragmentStateAdapter} (ViewPager2): the old {@code FragmentPagerAdapter} is deprecated and kept all the
 * fragments in memory. It is created with the view of the profile screen, on its life cycle, and not with the
 * fragment: the latter may outlive its view on the back stack.
 *
 * <p>The pages do not talk to each other and the adapter relays nothing to them: they share {@link ProfileViewModel},
 * which the profile screen updates.
 */
public class ProfilePagerAdapter extends FragmentStateAdapter {

    private static final int CIRCLE = 1, PURCHASES = 2;

    private final boolean withPurchase;

    /**
     * @param fm           the manager of the child fragments of the profile screen
     * @param lifecycle    the life cycle of the screen's view (and not that of the fragment, which outlives it when
     *         the screen is on the back stack)
     * @param withPurchase the « Achats » page exists: the user is not sanctioned
     */
    public ProfilePagerAdapter(@NonNull FragmentManager fm, @NonNull Lifecycle lifecycle, boolean withPurchase) {
        super(fm, lifecycle);
        this.withPurchase = withPurchase;
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        return switch (position) {
            case CIRCLE -> CircleRulesFragment.newInstance();
            case PURCHASES -> PurchasesFragment.newInstance();
            default -> ProfileFragment.newInstance();
        };
    }

    /**
     * @return 2, or 3 with the « Achats » page
     */
    @Override
    public int getItemCount() {
        return withPurchase ? 3 : 2;
    }
}
