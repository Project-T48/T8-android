package com.project_t48.t8.adapter;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.Lifecycle;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.project_t48.t8.profile.CircleRulesFragment;
import com.project_t48.t8.profile.PurchasesFragment;
import com.projectt48.T6.model.modelUserUpdate;


/**
 * Les pages du profil : Compte, Cercle et, pour un utilisateur non signalé, Achats.
 *
 * <p>Un {@link FragmentStateAdapter} (ViewPager2) : l'ancien {@code FragmentPagerAdapter} est déprécié
 * et gardait tous les fragments en mémoire. Il se crée avec la vue de {@code fragmentUser}, sur son
 * cycle de vie, et non avec le fragment.
 */
public class adapterResumeUser extends FragmentStateAdapter {
    /**
     * The constant USER.
     */
    private final static String USER = "User";
    /**
     * Le nombre de pages.
     */
    private final int count;
    /**
     * Le gestionnaire qui porte les pages : la mise à jour du profil les cherche dedans.
     */
    @NonNull
    private final FragmentManager fragmentManager;

    /**
     * @param fm        le gestionnaire des fragments enfants de l'écran du profil
     * @param lifecycle le cycle de vie de la vue de l'écran (et non celui du fragment, qui lui survit
     *                  quand l'écran est sur la pile arrière)
     * @param count     le nombre de pages : 2, ou 3 avec les Achats
     */
    public adapterResumeUser(@NonNull FragmentManager fm, @NonNull Lifecycle lifecycle, int count) {
        super(fm, lifecycle);
        this.fragmentManager = fm;
        this.count = count;
    }

    /**
     * La page de la position.
     *
     * @param position la position
     * @return la page
     */
    @NonNull
    @Override
    public Fragment createFragment(int position) {
        return switch (position) {
            case 1 -> CircleRulesFragment.newInstance();
            case 2 -> PurchasesFragment.newInstance();
            default -> adapterInflaterFragmentResumeUser.CustomInstance(USER);
        };

    }

    /**
     * Applique la modification du profil à la page Compte, qui montre le nom, la signature et la
     * lecture des contenus signalés.
     *
     * <p>La page est cherchée parmi les fragments du gestionnaire, et non gardée dans l'adaptateur :
     * l'ancien pager la retenait à son instanciation, ce que ViewPager2 ne permet pas, et le
     * gestionnaire retrouve aussi celle que le système a restaurée après une rotation. Les pages
     * Cercle et Achats ne sont pas de cette classe et n'y sont pas atteintes : l'onglet Cercle suit
     * l'état partagé {@code ProfileViewModel}. Une page dont la vue n'existe pas se remplira de
     * nouveau à son prochain affichage.
     *
     * @param userUpdate la modification confirmée
     */
    public void modifyUser(modelUserUpdate userUpdate) {
        for (Fragment page : fragmentManager.getFragments()) {
            if (page instanceof adapterInflaterFragmentResumeUser tab) tab.userUpdate(userUpdate);
        }
    }

    /**
     * Le nombre de pages.
     *
     * @return 2, ou 3 avec les Achats
     */
    @Override
    public int getItemCount() {
        return count;
    }
}
