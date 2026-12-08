package com.project_t48.t8.mesh;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.tabs.TabLayout;
import com.project_t48.t8.R;
import com.project_t48.t8.design.PillTabs;
import com.project_t48.t8.mesh.MeshPages.Page;
import com.projectt48.T6.model.mesh.modelMeshCharter;
import com.projectt48.T7.vigil.Vigil;

import java.util.ArrayList;
import java.util.List;

/**
 * The section of the ephemeral group, the root of its tab (owner, 2026-12-08: « une vraie section dédiée à 4 pages »):
 * pills on top, one page below. « Groupe » shows only while the account holds a group and « Créer » only while it holds
 * none (« Pastille masquée »), so three pills are on screen at a time; « Demandes » lists the invitations received and,
 * for a creator, sent; « Réglages » holds the settings of the ephemeral groups. The section opens on the group held,
 * else on the invitations waiting, else on « Créer », and follows the group: made or joined, « Groupe » takes the place
 * of « Créer »; left, closed or taken out, the other way round.
 */
public class MeshSectionFragment extends Fragment implements MeshHost.Observer {

    private static final String TAG = "T8MeshSection";
    private static final String PAGE = "page";
    private static final String CURRENT = "current";

    private TabLayout tabs;
    /** The pills on screen, in order. */
    private final List<Page> pills = new ArrayList<>();
    /** The page shown, {@code null} before the first. */
    @Nullable
    private Page current;
    /** The group the page « Groupe » shows (another group held means another page). */
    @Nullable
    private String groupShown;
    /** The page asked from outside (a notification, « + », an answer), taken at the next reading. */
    @Nullable
    private Page asked;
    /** The pills are being made again: their selection is not a touch. */
    private boolean building;

    /** The section on {@code page}; {@code null} lets the section choose. */
    @NonNull
    public static MeshSectionFragment of(@Nullable Page page) {
        final MeshSectionFragment fragment = new MeshSectionFragment();
        final Bundle arguments = new Bundle();
        if (page != null) arguments.putString(PAGE, page.name());
        fragment.setArguments(arguments);
        return fragment;
    }

    /** A page of the section asks it to read again (its group came or went). */
    static void refresh(@NonNull Fragment page) {
        if (page.getParentFragment() instanceof MeshSectionFragment section) section.meshChanged();
    }

    /** A page of the section asks for another page (the group just made or joined). */
    static void open(@NonNull Fragment page, @NonNull Page wanted) {
        if (page.getParentFragment() instanceof MeshSectionFragment section) {
            section.asked = wanted;
            section.meshChanged();
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        final View view = inflater.inflate(R.layout.fragment_mesh_section, container, false);
        tabs = view.findViewById(R.id.mesh_section_tabs);
        PillTabs.dress(tabs);
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                if (building || !(tab.getTag() instanceof Page page)) return;
                Log.i(TAG, "pastille " + page + " touchée");
                show(page);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
        if (savedInstanceState != null && savedInstanceState.getString(CURRENT) != null) {
            asked = Page.valueOf(savedInstanceState.getString(CURRENT));
        } else {
            final String page = requireArguments().getString(PAGE);
            asked = page == null ? null : Page.valueOf(page);
        }
        return view;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (current != null) outState.putString(CURRENT, current.name());
    }

    @Override
    public void onStart() {
        super.onStart();
        MeshHost.observe(this);
        meshChanged();
    }

    @Override
    public void onStop() {
        MeshHost.forget(this);
        super.onStop();
    }

    @Override
    public void meshChanged() {
        if (!isAdded() || tabs == null) return;
        final Vigil host = MeshHost.get();
        final List<modelMeshCharter> groups = host == null ? List.of() : host.groups();
        final String held = groups.isEmpty() ? null : groups.get(0).group();
        final int waiting = host == null ? 0 : host.invitations().size();
        final List<Page> wanted = MeshPages.pills(held != null);
        final Page target = MeshPages.target(asked, current, held != null, waiting);
        asked = null;
        if (!wanted.equals(pills)) {
            building = true;
            tabs.removeAllTabs();
            pills.clear();
            pills.addAll(wanted);
            for (Page page : wanted) tabs.addTab(tabs.newTab().setTag(page), false);
            building = false;
        }
        name(waiting);
        final TabLayout.Tab tab = tabs.getTabAt(pills.indexOf(target));
        if (tab != null && !tab.isSelected()) {
            building = true;
            tab.select();
            building = false;
        }
        if (target != current || (target == Page.GROUP && held != null && !held.equals(groupShown))) {
            Log.i(TAG, "page " + target + (current == null ? "" : " (était " + current + ")")
                    + (held == null ? ", aucun groupe tenu" : ", groupe " + held) + ", " + waiting + " invitation(s)");
            show(target);
        }
    }

    /** The words of the pills; « Demandes » carries the count of the invitations waiting. */
    private void name(int waiting) {
        for (int i = 0; i < pills.size(); i++) {
            final TabLayout.Tab tab = tabs.getTabAt(i);
            if (tab == null) continue;
            switch (pills.get(i)) {
                case GROUP -> tab.setText(R.string.mesh_page_group);
                case CREATE -> tab.setText(R.string.mesh_page_create);
                case REQUESTS -> tab.setText(waiting > 0 ? getString(R.string.mesh_page_requests_count, waiting)
                        : getString(R.string.mesh_page_requests));
                case SETTINGS -> tab.setText(R.string.mesh_page_settings);
            }
        }
    }

    /** Puts {@code page} below the pills. */
    private void show(@NonNull Page page) {
        if (getChildFragmentManager().isStateSaved()) return;
        final Vigil host = MeshHost.get();
        final List<modelMeshCharter> groups = host == null ? List.of() : host.groups();
        final String held = groups.isEmpty() ? null : groups.get(0).group();
        final Fragment fragment;
        switch (page) {
            case GROUP -> {
                if (held == null) return;
                fragment = MeshChatFragment.of(held);
            }
            case CREATE -> fragment = new MeshFragment();
            case REQUESTS -> fragment = new MeshInvitationsFragment();
            default -> fragment = new MeshSettingsFragment();
        }
        current = page;
        groupShown = page == Page.GROUP ? held : null;
        getChildFragmentManager().beginTransaction()
                .replace(R.id.mesh_section_page, fragment, page.name())
                .commit();
    }
}
