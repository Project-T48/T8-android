package com.project_t48.t8.fragment;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.activity.activityCreateConnectionCompte;
import com.project_t48.t8.adapter.GroupRowActions;
import com.project_t48.t8.adapter.GroupListAdapter;
import com.project_t48.t8.adapter.adapterViewPagerGroupSelect;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.PillTabs;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.interfaces.interfaceActionFragmentGroup;
import com.project_t48.t8.service.serviceGroup;
import com.projectt48.T6.model.modelGroup;
import com.project_t48.t8.webSocket.webSocketHiF;

import java.util.ArrayList;
import java.util.Objects;
import com.projectt48.T7.chat.TempleKey;

/**
 * The type Fragment group.
 */
public class fragmentGroup extends Fragment implements GroupRowActions.Host, interfaceActionFragmentGroup {

    /**
     * La clé de l'identifiant du groupe à ouvrir, dans l'intention envoyée à {@code serviceGroup}.
     */
    public static final String EXTRA_ID_GROUP = "EXTRA_ID_GROUP";

    /**
     * Les onglets, dans l'ordre d'affichage : le type de groupe que la page liste, le nom et l'icône
     * de l'onglet. Les trois tableaux vont de pair ; l'onglet {@code i} est la page {@code i}.
     */
    private static final enumRefKeyCommon[] TAB_TAGS = {
            enumRefKeyCommon.Conversations, enumRefKeyCommon.Suivi, enumRefKeyCommon.RequestPrivateGroup,
            enumRefKeyCommon.Public, enumRefKeyCommon.Protected, enumRefKeyCommon.Private};
    private static final int[] TAB_NAMES = {
            R.string.group_tab_conversations, R.string.group_tab_follow, R.string.group_tab_request, R.string.group_tab_public,
            R.string.group_tab_protected, R.string.group_tab_private};

    /**
     * The Root view.
     */
    private View rootView;
    /**
     * The Tab layout.
     */
    private TabLayout tabLayout;
    /**
     * Le lien entre les onglets et les pages. Il écoute l'adaptateur, qui survit à la vue : il se
     * détache avec elle.
     */
    @Nullable
    private TabLayoutMediator tabMediator;
    /**
     * The View pager.
     */
    private ViewPager2 viewPager;
    /**
     * The Adapter.
     */
    private adapterViewPagerGroupSelect adapter;

    /** A group of a favourite just joined: the « Suivi » tab shows it with its server. */
    private final java.util.function.BiConsumer<String, modelGroup> joined = (server, group) -> {
        final adapterViewPagerGroupSelect pages = adapter;
        final GroupListAdapter suivi = pages == null ? null : pages.forTag(enumRefKeyCommon.Suivi);
        if (suivi != null) suivi.addInstanceGroups(server, java.util.Collections.singletonList(group));
    };

    /** A group of a favourite left (from its pane or its row): its rows go. */
    private final java.util.function.BiConsumer<String, String> left = (server, idGroup) -> {
        final adapterViewPagerGroupSelect pages = adapter;
        final GroupListAdapter suivi = pages == null ? null : pages.forTag(enumRefKeyCommon.Suivi);
        if (suivi != null) suivi.removeById(server, idGroup);
    };

    /**
     * The favourites' streams, as the main server's stream keeps the tabs live (owner, 2026-11-17: one path for every
     * server): a group connected there joins « Suivi », a group deleted there leaves every tab, a new group there is
     * read with its server's lists.
     */
    private final com.project_t48.t8.instances.InstanceStreams.Listener favouriteStreams =
            new com.project_t48.t8.instances.InstanceStreams.Listener() {
                /** When each favourite's lists were last read again on a change of its stream. */
                private final java.util.Map<String, Long> reread = new java.util.HashMap<>();

                @Override
                public void changed(@NonNull String server) {
                    if (adapter == null) return;
                    // a stream tells many small changes (a member leaving a group): its lists are read again at most
                    // every 30 seconds
                    final String key = TempleKey.server(server);
                    final long now = android.os.SystemClock.elapsedRealtime();
                    final Long last = reread.get(key);
                    if (last != null && now - last < 30_000L) return;
                    reread.put(key, now);
                    com.project_t48.t8.instances.FavouriteGroups.load(server, fragmentGroup.this::showFavourite);
                }

                @Override
                public void message(@NonNull String server, @NonNull com.projectt48.T6.enums.enumWs flag,
                                    @NonNull com.projectt48.T6.model.modelMessageGroup message) {
                    // a message changes no tab
                }

                @Override
                public void deleted(@NonNull String server, @Nullable String idGroup, @Nullable String idMessage) {
                    // a message deleted changes no tab
                }

                @Override
                public void registered(@NonNull String server, @NonNull java.util.List<modelGroup> groups) {
                    final adapterViewPagerGroupSelect pages = adapter;
                    final GroupListAdapter suivi = pages == null ? null : pages.forTag(enumRefKeyCommon.Suivi);
                    if (suivi != null) suivi.addInstanceGroups(TempleKey.server(server), groups);
                }

                @Override
                public void groupDeleted(@NonNull String server, @Nullable String idGroup) {
                    final adapterViewPagerGroupSelect pages = adapter;
                    if (pages == null || idGroup == null) return;
                    final String key = TempleKey.server(server);
                    for (enumRefKeyCommon tag : TAB_TAGS) {
                        final GroupListAdapter list = pages.forTag(tag);
                        if (list != null) list.removeInstanceGroup(key, idGroup);
                    }
                }
            };

    /**
     * The groups screen is shown: its type tabs read every group of their type again, page by page (defect D14 of
     * the tests of 2026-11-25: they only showed the 10 most followed groups read at startup).
     */
    @Override
    public void onResume() {
        super.onResume();
        if (adapter != null && fonctionUserPreferences.getIdUserCurrent() != null) adapter.refreshTypes();
    }

    /**
     * On destroy.
     */
    @Override
    public void onDestroy() {
        super.onDestroy();
        // seulement si l'écouteur est encore le nôtre : le fragment qui nous remplace s'est déjà attaché
        webSocketHiF.detachListenerFragmentGroup(this);
        com.project_t48.t8.instances.FavouriteGroups.unlisten(joined);
        com.project_t48.t8.instances.FavouriteGroups.unlistenLeft(left);
        com.project_t48.t8.instances.InstanceStreams.unlisten(favouriteStreams);
    }

    /**
     * Les lignes de la liste retiennent l'activité : elles ne doivent pas survivre à la vue.
     */
    @Override
    public void onDestroyView() {
        // d'abord le lien : il s'est inscrit auprès de l'adaptateur, que le fragment garde
        if (tabMediator != null) tabMediator.detach();
        tabMediator = null;
        if (adapter != null) adapter.release();
        if (viewPager != null) viewPager.setAdapter(null);
        viewPager = null;
        tabLayout = null;
        rootView = null;
        super.onDestroyView();
    }

    /**
     * On create.
     *
     * @param savedInstanceState the saved instance state
     */
    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // l'attache vivait dans le constructeur : chaque « new fragmentGroup() » prenait la place du
        // fragment affiché avant même d'être ajouté à l'écran
        webSocketHiF.attachListenerFragmentGroup(this);
        adapter = new adapterViewPagerGroupSelect(requireActivity(), this, T8Context.session());
        com.project_t48.t8.instances.FavouriteGroups.listen(joined);
        com.project_t48.t8.instances.FavouriteGroups.listenLeft(left);
        com.project_t48.t8.instances.InstanceStreams.listen(favouriteStreams);
    }

    /**
     * On create view view.
     *
     * @param inflater           the inflater
     * @param container          the container
     * @param savedInstanceState the saved instance state
     * @return the view
     */
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        rootView = inflater.inflate(R.layout.fragment_groups, container, false);
        // sans utilisateur courant, la liste n'a rien à montrer : retour à l'écran de connexion
        if (redirectIfNoUser()) return rootView;
        tabLayout = rootView.findViewById(R.id.groups_tabs);
        // v2 (HiF INTERFACE-V2-PARTIES.md, part 4): the five lists as pills at the top, as the Fil and the Alerts
        PillTabs.dress(tabLayout);

        // les pages existent avant le lien : il crée les onglets d'après l'adaptateur, et ViewPager2
        // rétablit la page courante (rotation) d'après le nombre de pages qu'il trouve
        for (enumRefKeyCommon tag : TAB_TAGS) adapter.addItem(tag);

        viewPager = rootView.findViewById(R.id.groups_pager);
        viewPager.setAdapter(adapter);
        viewPager.setPageTransformer(new PopTransformation());

        // le lien tient les onglets et les pages en phase dans les deux sens : il remplace la
        // synchronisation à la main qui s'écrivait ici (FR-23)
        tabMediator = new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> tab.setText(TAB_NAMES[position]));
        tabMediator.attach();

        // the search capsule (owner, 2026-11-30): a round micro-card that opens the search of groups
        final android.widget.TextView search = rootView.findViewById(R.id.groups_search);
        final Look look = Look.of(requireContext());
        search.setBackground(look.pressable(look.micro(true)));
        androidx.core.widget.TextViewCompat.setCompoundDrawableTintList(search,
                android.content.res.ColorStateList.valueOf(look.color(R.color.v2_text_secondary)));
        search.setOnClickListener(view ->
                startActivity(com.project_t48.t8.groupsearch.activityGroupSearch.intent(requireContext())));
        // the groups of the favourites join the tabs (owner, 2026-11-17), each row tied to its server
        com.project_t48.t8.instances.FavouriteGroups.load(this::showFavourite);
        return rootView;
    }

    /** One favourite's groups, in « Suivi », « Public », « Protected » and « Private », and its requests in « Demandes ». */
    private void showFavourite(@NonNull com.projectt48.T7.temple.ShrineLists lists) {
        final adapterViewPagerGroupSelect pages = adapter;
        if (pages == null) return;
        add(pages, enumRefKeyCommon.Suivi, lists.server(), lists.followed());
        add(pages, enumRefKeyCommon.Public, lists.server(), lists.publics());
        add(pages, enumRefKeyCommon.Protected, lists.server(), lists.protecteds());
        add(pages, enumRefKeyCommon.Private, lists.server(), lists.privates());
        final GroupListAdapter requests = pages.forTag(enumRefKeyCommon.RequestPrivateGroup);
        if (requests != null) requests.addInstanceRequests(lists.server(), lists.requests(), lists.tied());
    }

    private static void add(@NonNull adapterViewPagerGroupSelect pages, @NonNull enumRefKeyCommon tag,
                            @NonNull String server, @NonNull java.util.List<modelGroup> groups) {
        final GroupListAdapter list = pages.forTag(tag);
        if (list != null) list.addInstanceGroups(server, groups);
    }

    /**
     * Read user.
     */
    private boolean redirectIfNoUser() {
        // getIdUserCurrent() rend une chaîne vide, jamais null, quand personne n'est connecté
        if (!fonctionUserPreferences.getIdUserCurrent().isEmpty()) return false;
        final android.app.Activity activity = getActivity();
        if (activity == null) return true;
        startActivity(new Intent(activity, activityCreateConnectionCompte.class));
        activity.finish();
        return true;
    }

    /**
     * User read.
     */

    /**
     * Add group.
     *
     * @param group the group
     */
    @Override
    public void addGroup(@NonNull modelGroup group) {
        final String current = fonctionUserPreferences.getIdUserCurrent();
        final enumRefKeyCommon type = typeOf(group);

        // l'événement entre dans la liste de son onglet même si la page n'est pas affichée
        final adapterViewPagerGroupSelect pages = adapter;
        if (pages == null) return;
        if (!Objects.equals(current, group.getIdUser())) {
            final GroupListAdapter groups = pages.forTag(type);
            if (groups != null) groups.addGroup(group, type);
        } else {
            final enumRefKeyCommon followed = followedTab(group);
            final GroupListAdapter groups = pages.forTag(followed);
            if (groups != null) groups.addGroup(group, followed);
        }
    }

    @Override
    public void updateGroup(@NonNull modelGroup group) {
        final adapterViewPagerGroupSelect pages = adapter;
        if (pages == null) return;
        // le groupe peut être affiché dans son onglet de type et dans « Suivi » : updateItem ne fait
        // rien pour une liste qui ne le contient pas
        final GroupListAdapter typed = pages.forTag(typeOf(group));
        if (typed != null) typed.updateItem(group);
        final GroupListAdapter suivi = pages.forTag(followedTab(group));
        if (suivi != null) suivi.updateItem(group);
    }

    /**
     * Le groupe a été supprimé par son créateur : il sort de chaque onglet, quel que soit celui où il
     * figure (le type, « Suivi », les demandes).
     */
    /** A request to enter one of the account's private groups, told by the stream (defect D3). */
    @Override
    public void requestReceived(@NonNull com.projectt48.T6.model.modelRequestGroup request) {
        final adapterViewPagerGroupSelect pages = adapter;
        final GroupListAdapter requests = pages == null ? null : pages.forTag(enumRefKeyCommon.RequestPrivateGroup);
        if (requests != null) requests.addRequest(request);
    }

    /** The account answered a request, maybe on another of its devices: the row takes the answer. */
    @Override
    public void requestAnswered(@NonNull com.projectt48.T6.model.modelRequestGroup answer) {
        final adapterViewPagerGroupSelect pages = adapter;
        final GroupListAdapter requests = pages == null ? null : pages.forTag(enumRefKeyCommon.RequestPrivateGroup);
        if (requests != null) requests.updateRequest(answer);
    }

    /** The account's request was accepted: the group joins « Suivi ». */
    @Override
    public void groupJoined(@NonNull modelGroup group) {
        final adapterViewPagerGroupSelect pages = adapter;
        final enumRefKeyCommon followed = followedTab(group);
        final GroupListAdapter suivi = pages == null ? null : pages.forTag(followed);
        if (suivi != null) suivi.addGroup(group, followed);
    }

    /** G7 (tests of 2026-11-24): a followed group shows in « Suivi » only. */
    @Override
    public void groupFollowed(@NonNull modelGroup group) {
        final adapterViewPagerGroupSelect pages = adapter;
        if (pages == null || group.getIdGroup() == null) return;
        final GroupListAdapter typed = pages.forTag(typeOf(group));
        if (typed != null) typed.removeById(group.getIdGroup());
        final enumRefKeyCommon followed = followedTab(group);
        final GroupListAdapter suivi = pages.forTag(followed);
        if (suivi != null) suivi.addGroup(group, followed);
    }

    /** G7: a group left leaves « Suivi » and comes back to its type tab. */
    @Override
    public void groupUnfollowed(@NonNull modelGroup group) {
        final adapterViewPagerGroupSelect pages = adapter;
        if (pages == null || group.getIdGroup() == null) return;
        final GroupListAdapter suivi = pages.forTag(followedTab(group));
        if (suivi != null) suivi.removeById(group.getIdGroup());
        // a conversation or a space left is in no type tab: HiF keeps them out of the lists of groups
        if (com.project_t48.t8.conversation.ConversationLook.is(group) || group.isSpace()) return;
        final enumRefKeyCommon type = typeOf(group);
        final GroupListAdapter typed = pages.forTag(type);
        if (typed != null) typed.addGroup(group, type);
    }

    /** The account was banished from a private group, or taken out of it: the group leaves « Suivi ». */
    @Override
    public void groupLeft(@NonNull String idGroup) {
        final adapterViewPagerGroupSelect pages = adapter;
        if (pages == null) return;
        for (enumRefKeyCommon followed : new enumRefKeyCommon[]{enumRefKeyCommon.Suivi, enumRefKeyCommon.Conversations}) {
            final GroupListAdapter list = pages.forTag(followed);
            if (list != null) list.removeById(idGroup);
        }
    }

    @Override
    public void removeGroup(String idGroup) {
        final adapterViewPagerGroupSelect pages = adapter;
        if (pages == null) return;
        for (enumRefKeyCommon tag : TAB_TAGS) {
            final GroupListAdapter groups = pages.forTag(tag);
            if (groups != null) groups.removeDeleted(idGroup);
        }
    }

    /**
     * Reported group.
     *
     * @param idGroup      the id group
     * @param listModified the list modified
     */
    @Override
    public void ReportedGroup(String idGroup, @NonNull ArrayList<enumRefKeyCommon> listModified) {
        final adapterViewPagerGroupSelect pages = adapter;
        if (pages == null) return;
        for (enumRefKeyCommon key : listModified) {
            // la position se cherche sur le fil d'affichage : cette méthode est appelée depuis le fil du flux
            final GroupListAdapter groups = pages.forTag(key);
            if (groups != null) groups.notifyGroupChanged(idGroup);
        }
    }

    /**
     * The tab of a followed group: « Conversations » for a conversation with one other person, « Suivi » otherwise;
     * none for the account's own space, which lives in « Moi » (owner, 2026-12-13).
     */
    @Nullable
    private static enumRefKeyCommon followedTab(@NonNull modelGroup group) {
        if (com.project_t48.t8.people.PeopleLook.isOwnSpace(group, fonctionUserPreferences.getIdUserCurrent())) {
            return null;
        }
        return com.project_t48.t8.conversation.ConversationLook.is(group) ? enumRefKeyCommon.Conversations
                : enumRefKeyCommon.Suivi;
    }

    /**
     * Le type de groupe tel que l'application le range, ou {@code null} s'il est absent ou inconnu.
     */
    @Nullable
    private static enumRefKeyCommon typeOf(@NonNull modelGroup group) {
        if (group.getTypeGroup() == null) return null;
        try {
            return enumRefKeyCommon.valueOf(group.getTypeGroup().toString());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * Ouvre le groupe suivi.
     *
     * @param idGroup the id group
     */
    @Override
    public void openGroup(@NonNull String idGroup) {
        final Context context = getContext();
        if (context == null) return;
        // le service de chat tourne déjà : il ouvre le groupe dans la bulle, comme le fait le premier
        // clic qui le démarre. L'identifiant lui parvient par l'intention de démarrage.
        context.startService(new Intent(context, serviceGroup.class).putExtra(EXTRA_ID_GROUP, idGroup));
    }

    /**
     * Dit un échec de la liste dans un message bref, depuis n'importe quel fil.
     */
    @Override
    public void showError(@NonNull String message) {
        final android.app.Activity activity = getActivity();
        if (activity == null) return;
        activity.runOnUiThread(() ->
                fonctionSnackBarService.make(getContext(), message, Snackbar.LENGTH_LONG).show());
    }

    /**
     * The type Pop transformation.
     */
    public static class PopTransformation implements ViewPager2.PageTransformer {
        /**
         * Transform page.
         *
         * @param page     the page
         * @param position the position
         */
        @Override
        public void transformPage(@NonNull View page, float position) {

            page.setTranslationX(-position * page.getWidth());

            if (Math.abs(position) < 0.5) {
                page.setVisibility(View.VISIBLE);
                page.setScaleX(1 - Math.abs(position));
                page.setScaleY(1 - Math.abs(position));
            } else if (Math.abs(position) > 0.5) {
                // INVISIBLE et non GONE : une page GONE se mesure nulle dans la liste de ViewPager2, et les
                // pages suivantes se décalaient ; invisible, elle garde sa place et ne reçoit pas le toucher
                // alors qu'elle est posée par-dessus la page courante (translationX)
                page.setVisibility(View.INVISIBLE);
            }

        }
    }
}
