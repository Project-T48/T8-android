package com.project_t48.t8.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.databinding.ResumeUserConnectedBinding;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.PillTabs;
import com.project_t48.t8.fonction.fonctionUser;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.profile.ProfilePagerAdapter;
import com.project_t48.t8.profile.ProfileViewModel;
import com.project_t48.t8.session.ChatSession;
import com.project_t48.t8.shell.UserHeader;
import com.projectt48.T6.enums.enumRefUserUpdate;
import com.projectt48.T6.model.modelUserUpdate;

/**
 * The profile screen: the account's header and, below it, the « Compte », « Cercle » and « Achats » tabs.
 *
 * <p>It sets the state they share ({@link ProfileViewModel}), reads it again each time its view is created and passes
 * on to it the changes the stream announces; the tabs observe it.
 *
 * <p>v2 (HiF INTERFACE-V2-PARTIES.md, part 6; owner, 2026-12-01: « En-tête + pastilles »): the header of « Moi »
 * (avatar ringed by the ambiance, name, circle, points) in a glass card, then the pages as pills of text, the
 * purchases pill hidden while the first page is shown, as before.
 */
public class fragmentUser extends Fragment {

    /**
     * The chat session of the process: the signed-in user's profile, reports and avatars are read there.
     */
    private final ChatSession session = T8Context.session();

    /**
     * The names of the tabs, in the order of the pages. The third one (purchases) only exists for a user who is not
     * reported.
     */
    private static final int[] TAB_NAMES = {R.string.profile_tab_account, R.string.profile_tab_circle, R.string.profile_tab_purchase};
    private static final int PURCHASE_TAB = 2;
    /** Argument: open on the purchases tab (G8, the button of the complex contents without the purchase). */
    private static final String ARG_PURCHASES = "purchases";

    /** The profile opened on its purchases tab; a reported user, who has no such tab, gets the first one. */
    @NonNull
    public static fragmentUser purchases() {
        final fragmentUser fragment = new fragmentUser();
        final Bundle args = new Bundle();
        args.putBoolean(ARG_PURCHASES, true);
        fragment.setArguments(args);
        return fragment;
    }

    /**
     * The screen's views, from {@link #onCreateView} to {@link #onDestroyView}.
     */
    @Nullable
    private ResumeUserConnectedBinding views;
    /**
     * The link between the tabs and the pages, detached with the view.
     */
    @Nullable
    private TabLayoutMediator tabMediator;
    /** The header of the account, with the view. */
    @Nullable
    private UserHeader header;

    /**
     * Custom instance fragment user.
     *
     * @return the fragment user
     */
    @NonNull
    public static fragmentUser CustomInstance() {
        return new fragmentUser();
    }

    /**
     * Relays to the profile a change announced by the stream. The header takes the signed-in user's name and photo;
     * the photo does not concern the tabs. The others go to the shared state, which only retains those of the
     * signed-in user: the stream also announces the other members' changes.
     *
     * @param modelUserUpdate the model user update
     */
    public void notifyUserChange(modelUserUpdate modelUserUpdate) {
        if (views == null || !isAdded()) return;
        // the profile and the bitmap in memory are already up to date: the header reads them again
        if (header != null) header.onUserUpdate(modelUserUpdate);
        if (modelUserUpdate.getRefUpdate() == enumRefUserUpdate.photo) return;
        new ViewModelProvider(this).get(ProfileViewModel.class).onUserUpdate(modelUserUpdate);
    }

    /** The balance of points was read again (the poll of the server): the header shows it, as on « Moi ». */
    public void refreshPoints() {
        if (header != null) header.refreshPoints();
    }

    /**
     * The user's circles have changed: the shared state reads the circle and the points again, the « Cercle » tab is
     * rewritten and the « Achats » tab rebuilds its list. Without a view, nothing: the next creation of the view
     * reads everything again.
     */
    public void notifyCircleChange() {
        if (views != null && isAdded()) {
            if (header != null) {
                header.refreshCircle();
                header.refreshPoints();
            }
            new ViewModelProvider(this).get(ProfileViewModel.class).circleChanged();
        }
    }

    /**
     * On create view view.
     *
     * @param inflater           the inflater
     * @param container          the container
     * @param savedInstanceState the saved instance state
     * @return the view
     */
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        views = ResumeUserConnectedBinding.inflate(inflater, container, false);
        // the tabs' shared state is read again for each view: back on the screen, it did not receive what the stream
        // announced in the meantime, whereas the preferences are up to date
        new ViewModelProvider(this).get(ProfileViewModel.class).reload();
        final View card = views.meHeader.getRoot();
        card.setBackground(Look.of(card.getContext()).card(false));
        header = new UserHeader(card, session);
        return views.getRoot();
    }

    /**
     * The pages are set once the view is created: the adapter is bound to the view's life cycle, which does not exist
     * before (the fragment, for its part, may outlive its view on the back stack). It is therefore recreated with
     * each view, instead of being kept by the fragment.
     */
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // a reported user does not have the purchases page
        final boolean report = fonctionUser.checkReportUserActual(requireContext(), session.reports().find(fonctionUserPreferences.getIdUserCurrent()), false);
        views.pagerUser.setAdapter(new ProfilePagerAdapter(getChildFragmentManager(), getViewLifecycleOwner().getLifecycle(), !report));

        views.tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(@NonNull TabLayout.Tab tab) {
                showPurchaseTab(tab.getPosition());
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {

            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {

            }

        });

        PillTabs.dress(views.tabLayout);
        tabMediator = new TabLayoutMediator(views.tabLayout, views.pagerUser,
                (tab, position) -> tab.setText(TAB_NAMES[position]));
        tabMediator.attach();
        // asked once: a view rebuilt later (back from another screen) opens on the first tab again
        final Bundle args = getArguments();
        if (!report && args != null && args.getBoolean(ARG_PURCHASES)) {
            args.remove(ARG_PURCHASES);
            views.pagerUser.setCurrentItem(PURCHASE_TAB, false);
        }
        showPurchaseTab(views.tabLayout.getSelectedTabPosition());
    }

    /**
     * The purchases tab only shows once the first tab has been left, as before. It is hidden through the view that
     * {@code TabLayout.Tab} exposes, and no longer by looking for the third child of the {@code TabLayout}'s internal
     * row: without a third tab (reported user), there is nothing left to look for and no possible crash.
     */
    private void showPurchaseTab(int selected) {
        if (views == null) return;
        final TabLayout.Tab purchase = views.tabLayout.getTabAt(PURCHASE_TAB);
        if (purchase != null) purchase.view.setVisibility(selected == 0 ? View.GONE : View.VISIBLE);
    }

    /**
     * The link listens to the adapter and the pages are fragments of the child manager: they are let go with the
     * view, otherwise the back stack would keep orphan copies of them.
     */
    @Override
    public void onDestroyView() {
        if (tabMediator != null) tabMediator.detach();
        tabMediator = null;
        if (views != null) views.pagerUser.setAdapter(null);
        views = null;
        header = null;
        super.onDestroyView();
    }

}
