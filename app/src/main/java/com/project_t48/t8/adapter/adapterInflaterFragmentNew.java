package com.project_t48.t8.adapter;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.projectt48.T6.enums.enumRefModuleVersion;
import com.project_t48.t8.fonction.fonctionDate;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.interfaces.interfaceCircleAnimFinish;
import com.projectt48.T6.model.modelNew;


import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

/**
 * The type Adapter inflater fragment new.
 */
public class adapterInflaterFragmentNew extends Fragment {

    /**
     * The constant KEY_Select.
     */
    private static final String KEY_Select = "Selected";
    /**
     * The Selected.
     */
    private enumRefModuleVersion selected;

/**
 * The Triangle.
 */
    /**
     * The Root view.
     */
    private View rootView;
    /**
     * The List circle.
     */
    private RecyclerView listCircle;

    /**
     * The News.
     */
    private ArrayList<modelNew> News;

    /**
     * Custom instance adapter inflater fragment new.
     *
     * @param id the id
     * @return the adapter inflater fragment new
     */
    @NonNull
    public static adapterInflaterFragmentNew CustomInstance(@NonNull enumRefModuleVersion id) {
        adapterInflaterFragmentNew adapterInflaterFragmentNew = new adapterInflaterFragmentNew();
        Bundle bdl = new Bundle(3);
        bdl.putString(KEY_Select, id.toString());
        adapterInflaterFragmentNew.setArguments(bdl);
        return adapterInflaterFragmentNew;
    }

    /**
     * On create.
     *
     * @param savedInstanceState the saved instance state
     */
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final Bundle arguments = getArguments();
        final String module = arguments != null ? arguments.getString(KEY_Select) : null;
        selected = module != null ? enumRefModuleVersion.valueOf(module) : enumRefModuleVersion.T8android;
        News = fonctionUserPreferences.getNews();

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

        final View view = inflater.inflate(R.layout.inflater_purchase_circle, container, false);
        rootView = view;
        // l'animation d'ouverture a besoin d'une vue attachée : l'affichage part après la création, sur le
        // fil d'interface, et seulement si cette vue est toujours celle du fragment
        view.post(() -> {
            if (rootView == view && isAdded()) shownNew(compileNew(selected));
        });
        return view;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        rootView = null;
        listCircle = null;
    }

    /**
     * Compile new array list.
     *
     * @param flag the flag
     * @return the array list
     */
    @NonNull
    private ArrayList<modelNew> compileNew(enumRefModuleVersion flag) {
        ArrayList<modelNew> news = new ArrayList<>();
        for (modelNew modelNew : News) {
            if (modelNew != null && modelNew.getModuleName() == flag) {
                news.add(modelNew);
            }
        }
        return news;
    }

    /**
     * Shown new.
     *
     * @param news the news
     */
    private void shownNew(@NonNull ArrayList<modelNew> news) {
        final View root = rootView;
        if (root == null || getActivity() == null) return;
        root.findViewById(R.id.name_of_purchase_label).setVisibility(View.GONE);
        TextView labelBienvenue = root.findViewById(R.id.label_info_purchase_Bienvenue);
        listCircle = root.findViewById(R.id.purchaseAndItem);

        // le cadre des nouveautés prend la couleur de l'utilisateur ; le layout, partagé avec l'onglet Achats
        // du profil, le teinte en surface par défaut
        fonctionUserPreferences.tintAccent(root.findViewById(R.id.cardView_item_service));

        // le module est celui de l'onglet : la liste peut être vide, tant que rien n'a été publié pour lui
        if (news.isEmpty()) {
            labelBienvenue.setText(R.string.bienvenue_new_none);
            listCircle.setVisibility(View.GONE);
            return;
        }
        if (selected == enumRefModuleVersion.T8android) {
            labelBienvenue.setText(R.string.bienvenue_new_t8);
        } else {
            labelBienvenue.setText(R.string.bienvenue_new_server);
        }
        listCircle.setVisibility(View.GONE);
        adapterInternalNew internalNew = new adapterInternalNew(getContext(), news);
        listCircle.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.VERTICAL, false));
        listCircle.setAdapter(internalNew);

        final RecyclerView list = listCircle;
        new fonctionModificationInterface(getContext(), getActivity()).playCircleAnimation(list, list.getBackground(), null, false,
                true, new interfaceCircleAnimFinish() {
                    @Override
                    public void animateFinish() {
                        list.setVisibility(View.VISIBLE);

                    }
                });

    }

    /**
     * The type Adapter internal new.
     */
    public static class adapterInternalNew extends RecyclerView.Adapter<adapterInternalNew.EmptyViewHolder> {

        /**
         * The Chat messages.
         */
        private final ArrayList<modelNew> chatMessages;
        /**
         * The Context.
         */
        private final Context context;
        /**
         * Les nouveautés dépliées, par position. Les lignes sont recyclées au défilement : l'état ne peut
         * pas rester dans la vue, qui repasse à « repliée » à chaque liaison.
         */
        private final Set<Integer> expanded = new HashSet<>();
        /**
         * Instantiates a new Adapter internal new.
         *
         * @param context      the context
         * @param chatMessages the chat messages
         */
        public adapterInternalNew(Context context, ArrayList<modelNew> chatMessages) {
            this.context = context;
            this.chatMessages = chatMessages;
        }

        /**
         * Gets item.
         *
         * @param position the position
         * @return the item
         */
        @Nullable
        public modelNew getItem(int position) {
            return chatMessages != null && position >= 0 && position < chatMessages.size() ? chatMessages.get(position) : null;
        }

        /**
         * Gets item count.
         *
         * @return the item count
         */
        @Override
        public int getItemCount() {
            return chatMessages != null ? chatMessages.size() : 0;
        }

        /**
         * On create view holder adapter internal new . empty view holder.
         *
         * @param parent   the parent
         * @param viewType the view type
         * @return the adapter internal new . empty view holder
         */
        @NonNull
        public adapterInternalNew.EmptyViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            final View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_news_t8, parent, false);
            return new adapterInternalNew.EmptyViewHolder(view);
        }

        /**
         * On bind view holder.
         *
         * @param holder   the holder
         * @param position the position
         */
        public void onBindViewHolder(@NonNull adapterInternalNew.EmptyViewHolder holder, int position) {
            modelNew item = getItem(position);
            if (item == null) return;
            holder.Title.setText(item.getIdNew());
            holder.subtitle.setText(context.getString(
                    item.isDeprecated() ? R.string.news_subtitle_deprecated : R.string.news_subtitle_maintained,
                    item.getIdNew(), new fonctionDate(context).convertMilisecond(item.getDate(), false)));
            holder.descriptif_courts.setText(item.getDescGlobalNew());
            holder.layoutExpense.setVisibility(expanded.contains(position) ? View.VISIBLE : View.GONE);
            holder.listRelease.setAdapter(new adapterExtraNew(context, item.getListExtraNew()));
            holder.itemView.setOnClickListener(view -> {
                // la position se lit au clic : la liste a pu changer depuis la liaison
                final int current = holder.getBindingAdapterPosition();
                if (current == RecyclerView.NO_POSITION) return;
                final boolean open = expanded.add(current);
                if (!open) expanded.remove(current);
                holder.layoutExpense.setVisibility(open ? View.VISIBLE : View.GONE);
            });
        }

        /**
         * The type Empty view holder.
         */
        public class EmptyViewHolder extends RecyclerView.ViewHolder {

            /**
             * The Title.
             */
            TextView Title,
            /**
             * The Subtitle.
             */
            subtitle,
            /**
             * The Descriptif courts.
             */
            descriptif_courts;
            /**
             * The Image view.
             */
            ImageView routed_image;
            /**
             * The Item line.
             */
            View itemLine;
            /**
             * The Layout expense.
             */
            CardView layoutExpense;
            RecyclerView listRelease;

            /**
             * Instantiates a new Empty view holder.
             *
             * @param itemView the item view
             */
            public EmptyViewHolder(@NonNull View itemView) {
                super(itemView);
                Title = itemView.findViewById(R.id.title_news);
                subtitle = itemView.findViewById(R.id.info_date);
                itemLine = itemView.findViewById(R.id.divider__new);
                routed_image = itemView.findViewById(R.id.routed_image);
                descriptif_courts = itemView.findViewById(R.id.descriptif_court_new);
                layoutExpense = itemView.findViewById(R.id.cardView_new_detail);
                listRelease = itemView.findViewById(R.id.list_release);
                listRelease.setLayoutManager(new LinearLayoutManager(context));
            }
        }
    }

}
