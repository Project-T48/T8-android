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
 * The pages of the group list, one per tab.
 *
 * <p>Each tab has a single {@link GroupListAdapter}, created with the tab and kept as long as this fragment lives:
 * the groups the stream delivers while the page is not displayed enter it too, and a page recycled then bound again
 * finds its list, its scrolling and its banner.
 */
public class adapterViewPagerGroupSelect extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    /**
     * The group lists by tab. Read from the stream's thread: hence its concurrent version.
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
     * The pages currently bound, to detach them from their list when the view disappears. Display thread only.
     */
    @NonNull
    private final ArrayList<item> bound = new ArrayList<>();
    /**
     * The screen that opens a group and tells failures, for each list.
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
     * The chat session, given to each list.
     */
    private final ChatSession session;

    /**
     * @param activity the activity that carries the lists
     * @param host     the screen that opens a group and tells failures
     * @param session  the chat session, where the lists get profiles and avatars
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
     * Detaches the lists from the displayed pages: a kept list would otherwise retain the page's view, hence the
     * activity. To be called when the fragment loses its view.
     */
    public void release() {
        for (item page : new ArrayList<>(bound)) page.detach();
        bound.clear();
    }

    /**
     * The tab's group list, or {@code null} if the tab does not exist. May be called from any thread.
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
     * The tab's list, filled with what the preferences keep.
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
         * The list currently set on this page.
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
         * Sets the tab's list on the page.
         *
         * @param refName the ref name
         */
        private void lancement(@NonNull enumRefKeyCommon refName) {
            // a page reused for another tab first lets go of the previous one's list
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
         * Separates the page from its list: the list, which outlives the page, must not retain its views.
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
