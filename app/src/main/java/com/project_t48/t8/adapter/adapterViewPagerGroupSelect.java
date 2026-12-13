package com.project_t48.t8.adapter;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.conversation.ConversationLook;
import com.project_t48.t8.design.StateBanner;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.session.ChatSession;

import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Les pages de la liste des groupes, une par onglet.
 *
 * <p>Chaque onglet a un seul {@link GroupListAdapter}, créé avec l'onglet et gardé tant que ce
 * fragment vit : les groupes que le flux livre pendant que la page n'est pas affichée y entrent
 * aussi, et une page recyclée puis reliée retrouve sa liste, son défilement et son bandeau.
 */
public class adapterViewPagerGroupSelect extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    /**
     * Les listes de groupes par onglet. Lue depuis le fil du flux : d'où sa version concurrente.
     */
    @NonNull
    private final Map<enumRefKeyCommon, GroupListAdapter> pages = new ConcurrentHashMap<>();

    /** Every group of the type tabs, page by page (defect D14 of the tests of 2026-11-25). */
    private final GroupTypePages typePages = new GroupTypePages(pages::get);

    /** The groups screen opened: the type tabs are read again from their first page (D14). */
    public void refreshTypes() {
        typePages.refresh(System.currentTimeMillis());
    }
    /**
     * Les pages actuellement liées, pour les détacher de leur liste quand la vue disparaît. Fil
     * d'affichage seulement.
     */
    @NonNull
    private final ArrayList<item> bound = new ArrayList<>();
    /**
     * L'écran qui ouvre un groupe et dit les échecs, pour chaque liste.
     */
    private final GroupRowActions.Host host;
    /**
     * The Item tags.
     */
    @NonNull
    private final ArrayList<enumRefKeyCommon> itemTags;
    /**
     * The Context.
     */
    private final Activity activity;
    /**
     * La session de chat, donnée à chaque liste.
     */
    private final ChatSession session;

    /**
     * @param activity l'activité qui porte les listes
     * @param host     l'écran qui ouvre un groupe et dit les échecs
     * @param session  la session de chat, d'où les listes tirent profils et avatars
     */
    public adapterViewPagerGroupSelect(@NonNull Activity activity, @NonNull GroupRowActions.Host host,
                                       @NonNull ChatSession session) {
        this.activity = activity;
        this.host = host;
        this.session = session;
        itemTags = new ArrayList<>();
    }

    /**
     * On create view holder recycler view . view holder.
     *
     * @param parent   the parent
     * @param viewType the view type
     * @return the recycler view . view holder
     */
    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View viewLayout = LayoutInflater.from(parent.getContext()).inflate(R.layout.fragment_group_list, parent, false);
        return new item(viewLayout);
    }

    /**
     * On bind view holder.
     *
     * @param holder   the holder
     * @param position the position
     */
    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        final item page = ((item) holder);
        page.lancement(itemTags.get(position));
        if (!bound.contains(page)) bound.add(page);
    }

    @Override
    public void onViewRecycled(@NonNull RecyclerView.ViewHolder holder) {
        super.onViewRecycled(holder);
        ((item) holder).detach();
        bound.remove(holder);
    }

    /**
     * Détache les listes des pages affichées : une liste gardée retiendrait sinon la vue de la page,
     * donc l'activité. À appeler quand le fragment perd sa vue.
     */
    public void release() {
        for (item page : new ArrayList<>(bound)) page.detach();
        bound.clear();
    }

    /**
     * La liste de groupes de l'onglet, ou {@code null} si l'onglet n'existe pas. Peut être appelée
     * depuis n'importe quel fil.
     */
    @Nullable
    public GroupListAdapter forTag(@Nullable enumRefKeyCommon tag) {
        return tag != null ? pages.get(tag) : null;
    }

    /**
     * Add item.
     *
     * @param tag the tag
     */
    public void addItem(enumRefKeyCommon tag) {
        if (!itemTags.contains(tag)) {
            pages.put(tag, createPage(tag));
            itemTags.add(tag);
            notifyItemInserted(getItemCount() - 1);
        }

    }

    /**
     * La liste de l'onglet, remplie de ce que les préférences conservent.
     */
    @NonNull
    private GroupListAdapter createPage(@NonNull enumRefKeyCommon refName) {
        final GroupListAdapter groups = new GroupListAdapter(activity, host, refName, session);
        if (refName.equals(enumRefKeyCommon.RequestPrivateGroup)) {
            groups.addRequest(fonctionUserPreferences.getRequestGroup(enumRefActionGroupSuivi.request));
        } else if (refName.equals(enumRefKeyCommon.Suivi) || refName.equals(enumRefKeyCommon.Conversations)) {
            // the conversations with one other person have their own tab (owner, 2026-12-08), out of « Suivi »
            final boolean conversations = refName.equals(enumRefKeyCommon.Conversations);
            // the account's own space lives in « Moi » (owner, 2026-12-13), not in « Suivi »
            final String me = fonctionUserPreferences.getIdUserCurrent();
            final ArrayList<com.projectt48.T6.model.modelGroup> mine = new ArrayList<>();
            for (com.projectt48.T6.model.modelGroup group
                    : fonctionUserPreferences.getListModelGroupByRequest(enumRefActionGroupSuivi.suivi)) {
                if (group != null && ConversationLook.is(group) == conversations
                        && !com.project_t48.t8.people.PeopleLook.isOwnSpace(group, me)) {
                    mine.add(group);
                }
            }
            groups.addGroup(mine);
        } else {
            // G7 (tests of 2026-11-24): a followed group shows in « Suivi » only, not in its type tab as well
            final java.util.Set<String> followed = new java.util.HashSet<>();
            for (com.projectt48.T6.model.modelGroup group
                    : fonctionUserPreferences.getListModelGroupByRequest(enumRefActionGroupSuivi.suivi)) {
                followed.add(group.getIdGroup());
            }
            final ArrayList<com.projectt48.T6.model.modelGroup> notFollowed = new ArrayList<>();
            for (com.projectt48.T6.model.modelGroup group : fonctionUserPreferences.getGroupByType(refName)) {
                // a personal space is in no type tab (HiF SUIVIS-ESPACES.md)
                if (group != null && !followed.contains(group.getIdGroup()) && !group.isSpace()) notFollowed.add(group);
            }
            groups.addGroup(notFollowed);
        }
        return groups;
    }

    /**
     * Gets item count.
     *
     * @return the item count
     */
    @Override
    public int getItemCount() {
        return itemTags.size();
    }

    /**
     * The type Item.
     */
    public class item extends RecyclerView.ViewHolder {
        /**
         * The Recycler view.
         */
        final RecyclerView recyclerView;
        /**
         * The state banner of the page: its list's hidden reported groups.
         */
        final StateBanner infoReportGroup;
        /** The requests of conversations, shown on « Demandes » only. */
        final android.widget.LinearLayout conversationRequests;
        @Nullable
        private com.project_t48.t8.conversation.ConversationRequestsView requestsView;
        /** The requests of follows and the invitations into groups, on « Demandes » only. */
        final android.widget.LinearLayout peopleRequests;
        @Nullable
        private com.project_t48.t8.people.PeopleRequestsView peopleView;
        /**
         * La liste actuellement posée sur cette page.
         */
        @Nullable
        private GroupListAdapter shown;

        /**
         * Instantiates a new Item.
         *
         * @param viewLayout the view layout
         */
        public item(@NonNull View viewLayout) {
            super(viewLayout);
            recyclerView = viewLayout.findViewById(R.id.dynamic);
            infoReportGroup = viewLayout.findViewById(R.id.infoReportGroup);
            conversationRequests = viewLayout.findViewById(R.id.conversationRequests);
            peopleRequests = viewLayout.findViewById(R.id.peopleRequests);
        }

        /**
         * Pose sur la page la liste de l'onglet.
         *
         * @param refName the ref name
         */
        private void lancement(@NonNull enumRefKeyCommon refName) {
            // une page réutilisée pour un autre onglet lâche d'abord la liste du précédent
            detach();
            infoReportGroup.hide();
            LinearLayoutManager layoutManager = new LinearLayoutManager(activity);
            layoutManager.setStackFromEnd(true);
            layoutManager.setReverseLayout(true);
            recyclerView.setItemViewCacheSize(20);
            recyclerView.setLayoutManager(layoutManager);

            final GroupListAdapter groups = pages.get(refName);
            if (groups == null) return;
            if (refName.equals(enumRefKeyCommon.RequestPrivateGroup)) {
                requestsView = com.project_t48.t8.conversation.ConversationRequestsView.show(conversationRequests, activity);
                peopleView = com.project_t48.t8.people.PeopleRequestsView.show(peopleRequests, activity);
            }
            groups.attachReportBanner(infoReportGroup);
            recyclerView.setAdapter(groups);
            // D14: a type tab asks for its next page when its list is scrolled near its end
            if (GroupTypePages.paged(refName)) {
                recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
                    @Override
                    public void onScrolled(@NonNull RecyclerView view, int dx, int dy) {
                        final int last = layoutManager.findLastVisibleItemPosition();
                        final int count = groups.getItemCount();
                        if (last >= 0 && last >= count - GroupTypePages.AHEAD) typePages.more(refName);
                    }
                });
            }
            shown = groups;
        }

        /**
         * Sépare la page de sa liste : la liste, qui survit à la page, ne doit pas retenir ses vues.
         */
        void detach() {
            recyclerView.clearOnScrollListeners();
            if (peopleView != null) {
                peopleView.release();
                peopleView = null;
            }
            if (requestsView != null) {
                requestsView.release();
                requestsView = null;
            }
            if (shown != null) {
                shown.detachReportBanner();
                recyclerView.setAdapter(null);
                shown = null;
            }
        }
    }
}
