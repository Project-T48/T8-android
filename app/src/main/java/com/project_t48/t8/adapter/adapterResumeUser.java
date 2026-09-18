package com.project_t48.t8.adapter;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentPagerAdapter;

import com.projectt48.T6.model.modelUserUpdate;

import org.jetbrains.annotations.NotNull;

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
 * The Item.
 */
    /**
     * The Inflater fragment resume user.
     */
    @NonNull
    adapterInflaterFragmentResumeUser inflaterFragmentResumeUser = new adapterInflaterFragmentResumeUser();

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
    @NotNull
    @Override
    public Fragment getItem(int position) {
        return switch (position) {
            case 1 -> adapterInflaterFragmentResumeUser.CustomInstance(CIRCLE);
            case 2 -> adapterInflaterFragmentResumeUser.CustomInstance(PURCHASE);
            default -> adapterInflaterFragmentResumeUser.CustomInstance(USER);
        };

    }

    /**
     * Modify user.
     *
     * @param userUpdate the user update
     */
    public void modifyUser(modelUserUpdate userUpdate) {
        inflaterFragmentResumeUser.userUpdate(userUpdate);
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
