package com.project_t48.t8.adapter;

import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentPagerAdapter;

import com.projectt48.T6.model.modelUserUpdate;


/**
 * The type Adapter resume user.
 */
public class adapterResumeUser extends FragmentPagerAdapter {
    /**
     * The constant USER.
     */
    private final static String USER = "User", /**
     * The Circle.
     */
    CIRCLE = "Circle", /**
     * The Purchase.
     */
    PURCHASE = "Purchase";
    /**
     * The Count.
     */
    private final int Count;

    /**
     * Instantiates a new Adapter resume user.
     *
     * @param fm    the fm
     * @param Count the count
     */
    public adapterResumeUser(@NonNull FragmentManager fm, int Count) {
        super(fm);
        this.Count = Count;
    }

    /**
     * Gets item.
     *
     * @param position the position
     * @return the item
     */
    @NonNull
    @Override
    public Fragment getItem(int position) {
        return switch (position) {
            case 1 -> adapterInflaterFragmentResumeUser.CustomInstance(CIRCLE);
            case 2 -> adapterInflaterFragmentResumeUser.CustomInstance(PURCHASE);
            default -> adapterInflaterFragmentResumeUser.CustomInstance(USER);
        };

    }

    /**
     * L'onglet Compte tel que le pager l'a instancié ou retrouvé, ou {@code null} tant qu'il n'est pas
     * attaché. C'est lui qui montre le nom, la signature et la lecture des contenus signalés : la mise
     * à jour du profil lui est adressée.
     *
     * <p>Les vues de ces onglets étaient des champs statiques partagés, pour que la mise à jour les
     * atteigne sans connaître le fragment. Le pager connaît le fragment, il le garde donc ici.
     */
    @Nullable
    private adapterInflaterFragmentResumeUser accountTab;

    @NonNull
    @Override
    public Object instantiateItem(@NonNull ViewGroup container, int position) {
        final Object item = super.instantiateItem(container, position);
        // aussi après une rotation : le pager retrouve alors le fragment que le système a restauré
        if (isAccount(position) && item instanceof adapterInflaterFragmentResumeUser tab) accountTab = tab;
        return item;
    }

    @Override
    public void destroyItem(@NonNull ViewGroup container, int position, @NonNull Object object) {
        if (object == accountTab) accountTab = null;
        super.destroyItem(container, position, object);
    }

    /**
     * L'onglet Compte est tout onglet qui n'est ni le Cercle ni les Achats (voir {@link #getItem}).
     */
    private static boolean isAccount(int position) {
        return position != 1 && position != 2;
    }

    /**
     * Modify user.
     *
     * @param userUpdate the user update
     */
    public void modifyUser(modelUserUpdate userUpdate) {
        // la mise à jour s'applique aux vues de l'onglet Compte affiché : s'il n'est pas attaché, il se
        // remplira de nouveau à son prochain affichage
        if (accountTab != null) accountTab.userUpdate(userUpdate);
    }

    /**
     * Gets count.
     *
     * @return the count
     */
    @Override
    public int getCount() {
        return Count;
    }
}
