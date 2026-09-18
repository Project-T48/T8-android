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
import androidx.constraintlayout.widget.ConstraintLayout;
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

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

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
        assert getArguments() != null;
        selected = enumRefModuleVersion.valueOf(getArguments().getString(KEY_Select));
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
    public View onCreateView(@NotNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        rootView = inflater.inflate(R.layout.inflater_purchase_circle, container, false);
        new Thread(() -> shownNew(compileNew(selected))).start();
        return rootView;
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
            if (modelNew.getModuleName().equals(flag)) {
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
        getActivity().runOnUiThread(() -> {
            LinearLayout layout = rootView.findViewById(R.id.layout_purchase);
            rootView.findViewById(R.id.name_of_purchase_label).setVisibility(View.GONE);
            TextView labelBienvenue = rootView.findViewById(R.id.label_info_purchase_Bienvenue);
            listCircle = rootView.findViewById(R.id.purchaseAndItem);

            fonctionUserPreferences.ApplyThemeForView(rootView.findViewById(R.id.cardView_item_service), 1);
            fonctionUserPreferences.ApplyThemeForView(layout, -1);
            fonctionUserPreferences.ApplyThemeForView(labelBienvenue, -1);

            if (news.get(0).getModuleName().equals(enumRefModuleVersion.T8android)) {
                labelBienvenue.setText(R.string.Bienvenue_new_T8);
            } else {
                labelBienvenue.setText(R.string.Bienvenue_new_Server);
            }
            listCircle.setVisibility(View.GONE);
            adapterInternalNew internalNew = new adapterInternalNew(getContext(), news);
            listCircle.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.VERTICAL, false));
            fonctionUserPreferences.ApplyThemeForView(listCircle, -1);
            listCircle.setAdapter(internalNew);

            new fonctionModificationInterface(getContext(), getActivity()).playCircleAnimation(listCircle, listCircle.getBackground(), null, false,
                    true, new interfaceCircleAnimFinish() {
                        @Override
                        public void animateFinish() {
                            listCircle.setVisibility(View.VISIBLE);

                        }
                    });

        });

    }

    /**
     * The type Adapter internal new.
     */
    public class adapterInternalNew extends RecyclerView.Adapter<adapterInternalNew.EmptyViewHolder> {

        /**
         * The Chat messages.
         */
        private final ArrayList<modelNew> chatMessages;
        /**
         * The Context.
         */
        private final Context context;
        /**
         * The Holder.
         */
        private adapterInternalNew.EmptyViewHolder holder;
        /**
         * The View.
         */
        private View view;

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
            List list = this.chatMessages;
            if (list != null) {
                return (modelNew) list.get(position);
            }
            return null;
        }

        /**
         * Gets item id.
         *
         * @param position the position
         * @return the item id
         */
        public long getItemId(int position) {
            return position;
        }

        /**
         * Gets item count.
         *
         * @return the item count
         */
        @Override
        public int getItemCount() {
            if (chatMessages != null && chatMessages.size() > 0) {
                return chatMessages.size();
            } else {
                return 1;
            }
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
            view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_news_t8, parent, false);
            return new adapterInternalNew.EmptyViewHolder(view);
        }

        /**
         * On bind view holder.
         *
         * @param holder   the holder
         * @param position the position
         */
        public void onBindViewHolder(@NonNull adapterInternalNew.EmptyViewHolder holder, int position) {
            this.holder = holder;
            modelNew item = getItem(position);
            String deprecated;
            if (item.isDeprecated()) {
                deprecated = "\n deprecated (version non fonctionnelle)";
            } else {
                deprecated = "\n version maintenue - fonctionnelle";
            }

            fonctionUserPreferences.ApplyThemeForView(holder.contraintLayoutNewT8, 1);
            fonctionUserPreferences.ApplyThemeForView(holder.news, -1);
            fonctionUserPreferences.ApplyThemeForView(holder.detail, -1);
            holder.Title.setText(item.getIdNew());
            holder.subtitle.setText(String.format("%s - %s%s", item.getIdNew(), new fonctionDate(context).convertMilisecond(item.getDate(), false), deprecated));
            holder.descriptif_courts.setText(item.getDescGlobalNew());
            holder.layoutExpense.setVisibility(View.GONE);
            holder.listRelease.setAdapter(new adapterExtraNew(context, item.getListExtraNew()));
            holder.itemView.setOnClickListener(view -> {
                if (holder.layoutExpense.getVisibility() == View.GONE) {
                    holder.layoutExpense.setVisibility(View.VISIBLE);
                } else {
                    holder.layoutExpense.setVisibility(View.GONE);
                }
            });
        }

        /**
         * Add.
         *
         * @param message the message
         */
        public void add(modelNew message) {
            this.chatMessages.add(message);
            notifyDataSetChanged();
        }

        /**
         * Add.
         *
         * @param messages the messages
         */
        public void add(@NonNull List<modelNew> messages) {
            this.chatMessages.addAll(messages);
            notifyDataSetChanged();
        }

        /**
         * The type Empty view holder.
         */
        public class EmptyViewHolder extends RecyclerView.ViewHolder {

            /**
             * The Detail.
             */
            private final CardView detail;
            /**
             * The News.
             */
            private final CardView news;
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
             * The Contraint layout new t 8.
             */
            ConstraintLayout contraintLayoutNewT8;
            /**
             * The Layout expense.
             */
            LinearLayout layoutExpense;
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
                contraintLayoutNewT8 = itemView.findViewById(R.id.contraintLayoutNewT8);
                layoutExpense = itemView.findViewById(R.id.layout_sub_info_new);
                listRelease = itemView.findViewById(R.id.list_release);
                listRelease.setLayoutManager(new LinearLayoutManager(context));
                detail = itemView.findViewById(R.id.cardView_new_detail);
                news = itemView.findViewById(R.id.cardView_new_presentation);
            }
        }
    }

}
