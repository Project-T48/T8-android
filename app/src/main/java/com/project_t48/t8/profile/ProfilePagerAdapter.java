package com.project_t48.t8.profile;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.Lifecycle;
import androidx.viewpager2.adapter.FragmentStateAdapter;

/**
 * Les pages du profil : Compte, Cercle et, pour un utilisateur non sanctionné, Achats.
 *
 * <p>Un {@link FragmentStateAdapter} (ViewPager2) : l'ancien {@code FragmentPagerAdapter} est déprécié
 * et gardait tous les fragments en mémoire. Il se crée avec la vue de l'écran du profil, sur son cycle de
 * vie, et non avec le fragment : celui-ci peut survivre à sa vue sur la pile arrière.
 *
 * <p>Les pages ne se parlent pas et l'adaptateur ne leur relaie rien : elles partagent
 * {@link ProfileViewModel}, que l'écran du profil met à jour.
 */
public class ProfilePagerAdapter extends FragmentStateAdapter {

    private static final int CIRCLE = 1, PURCHASES = 2;

    private final boolean withPurchase;

    /**
     * @param fm           le gestionnaire des fragments enfants de l'écran du profil
     * @param lifecycle    le cycle de vie de la vue de l'écran (et non celui du fragment, qui lui survit
     *                     quand l'écran est sur la pile arrière)
     * @param withPurchase la page Achats existe : l'utilisateur n'est pas sanctionné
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
     * @return 2, ou 3 avec les Achats
     */
    @Override
    public int getItemCount() {
        return withPurchase ? 3 : 2;
    }
}
