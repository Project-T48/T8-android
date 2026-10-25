package com.project_t48.t8.adapter;

import android.app.Activity;
import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.fonction.fonctionSecureDataForSQL;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.interfaces.interfaceActionGroup;

import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The type Adapter view pager group select.
 */
public class adapterViewPagerGroupSelect extends RecyclerView.Adapter {
    /**
     * Les lignes affichées, par onglet.
     *
     * <p>Une ligne retient sa vue, donc l'activité : elle est retirée quand la liste la recycle
     * ({@link #onViewRecycled}) et quand le fragment perd sa vue ({@link #release()}). La table est
     * lue depuis le fil du flux : d'où sa version concurrente.
     */
    @NonNull
    public static final Map<enumRefKeyCommon, item> holderHashMap = new ConcurrentHashMap<>();
    /**
     * The Select group.
     */
    private final interfaceActionGroup selectGroup;
    /**
     * The Display error.
     */
    private final fonctionSecureDataForSQL.displayError displayError;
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
     * Instantiates a new Adapter view pager group select.
     *
     * @param activity     the context
     * @param selectGroup  the select group
     * @param displayError the display error
     */
    public adapterViewPagerGroupSelect(Activity activity, interfaceActionGroup selectGroup, fonctionSecureDataForSQL.displayError displayError) {
        this.activity = activity;
        this.selectGroup = selectGroup;
        this.displayError = displayError;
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
        Log.e("onBindViewHolder", "onBindViewHolder: ");
        final item item = ((item) holder);
        // la ligne n'est publiée qu'une fois son adaptateur créé : le fil du flux la lit dès qu'elle est
        // dans la table, et son adaptateur de groupes y valait null jusque-là
        item.lancement(itemTags.get(position), activity);
        holderHashMap.put(itemTags.get(position), item);
    }

    @Override
    public void onViewRecycled(@NonNull RecyclerView.ViewHolder holder) {
        super.onViewRecycled(holder);
        holderHashMap.values().remove(holder);
    }

    /**
     * Retire de la table les lignes de cet adaptateur.
     */
    public void release() {
        holderHashMap.values().removeIf(holder -> holder.owner() == this);
    }

    /**
     * Add item.
     *
     * @param tag the tag
     */
    public void addItem(enumRefKeyCommon tag) {
        if (!itemTags.contains(tag)) {
            itemTags.add(tag);
            notifyItemInserted(getItemCount() - 1);
        }

    }

/**
 * On view recycled.
 *
 * @param holder the holder
 */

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
         * The Info report group.
         */
        final TextView infoReportGroup;
        /**
         * The Adapter group t 8.
         */
        public com.project_t48.t8.adapter.adapterGroupT8 adapterGroupT8;

        /**
         * Instantiates a new Item.
         *
         * @param viewLayout the view layout
         */
        public item(@NonNull View viewLayout) {
            super(viewLayout);
            fonctionUserPreferences.ApplyThemeForView(viewLayout.findViewById(R.id.layoutBackgroudGroupList), -1);
            recyclerView = viewLayout.findViewById(R.id.dynamic);
            infoReportGroup = viewLayout.findViewById(R.id.infoReportGroup);
        }

        /**
         * L'adaptateur auquel appartient cette ligne.
         */
        adapterViewPagerGroupSelect owner() {
            return adapterViewPagerGroupSelect.this;
        }

        /**
         * Lancement.
         *
         * @param refName the ref name
         */
        private void lancement(@NonNull enumRefKeyCommon refName, Context context) {
            fonctionUserPreferences.ApplyThemeForView(recyclerView, -1);
            fonctionUserPreferences.ApplyThemeForView(infoReportGroup, R.color.color_Orange);
            infoReportGroup.setVisibility(View.GONE);
            adapterGroupT8 = new adapterGroupT8(activity, selectGroup, displayError, infoReportGroup, refName);
            LinearLayoutManager layoutManager = new LinearLayoutManager(context);
            layoutManager.setStackFromEnd(true);
            layoutManager.setReverseLayout(true);
            recyclerView.setHasFixedSize(false);
            recyclerView.setItemViewCacheSize(20);
            recyclerView.setDrawingCacheEnabled(true);
            recyclerView.setDrawingCacheQuality(View.DRAWING_CACHE_QUALITY_HIGH);
            recyclerView.setLayoutManager(layoutManager);
            if (refName.equals(enumRefKeyCommon.RequestPrivateGroup)) {
                adapterGroupT8.addRequest(fonctionUserPreferences.getRequestGroup(enumRefActionGroupSuivi.request));
            } else if (refName.equals(enumRefKeyCommon.Suivi)) {
                adapterGroupT8.addGroup(fonctionUserPreferences.getListModelGroupByRequest(enumRefActionGroupSuivi.suivi));
            } else {
                adapterGroupT8.addGroup(fonctionUserPreferences.getGroupByType(refName));
            }
            recyclerView.setAdapter(adapterGroupT8);
        }
    }
}
