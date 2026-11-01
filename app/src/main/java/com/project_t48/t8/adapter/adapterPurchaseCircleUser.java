package com.project_t48.t8.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.projectt48.T6.enums.enumRefCircleCommon;
import com.project_t48.t8.fonction.PurchaseLabels;
import com.project_t48.t8.fonction.fonctionCompilCircleRule;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.interfaces.interfaceNotifyCircleUserChange;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelCircle;
import com.projectt48.T6.model.modelCirclePurchase;
import com.projectt48.T6.model.modelUserWs;

import java.util.ArrayList;
import java.util.List;

/**
 * The type Adapter purchase circle user.
 */
public class adapterPurchaseCircleUser extends RecyclerView.Adapter<adapterPurchaseCircleUser.CreateCircle> {
    /**
     * Ce que l'écran des achats ferait savoir à l'écran Cercle quand un achat change le cercle.
     *
     * <p>Il était statique et réaffecté par chaque constructeur : le dernier adaptateur créé effaçait
     * les autres. Il est maintenant propre à l'instance. Il n'est toujours <em>pas appelé</em> : cet
     * écran ne montre que la progression vers chaque cercle, il n'achète rien. L'appeler rafraîchirait
     * en revanche l'onglet Cercle : {@code PurchasesFragment} l'enregistre sur
     * {@code ProfileViewModel.circleChanged()}, que le Cercle observe. Quel événement l'appelle, ou
     * retirer le champ, le paramètre et l'interface, est la décision AD-143 du rapport.
     */
    @Nullable
    private final interfaceNotifyCircleUserChange notifyCircleUserChange;
    /**
     * The Context.
     */
    private final Context context;
    /**
     * La session de chat : le profil de l'utilisateur et les droits de son cercle s'y lisent.
     */
    @NonNull
    private final ChatSession session;
    /**
     * The Parent.
     */
    private final View parent;
    /**
     * Les achats de l'utilisateur, relevés une fois à la création : le nombre de lignes et leur contenu
     * viennent de la même liste, qui ne peut plus changer de taille entre deux appels.
     */
    @NonNull
    private final ArrayList<modelCirclePurchase> purchases = new ArrayList<>();

    /**
     * Instantiates a new Adapter purchase circle user.
     *
     * @param context                the context
     * @param session                la session de chat du processus
     * @param parent                 the parent
     * @param notifyCircleUserChange the notify circle user change
     */
    public adapterPurchaseCircleUser(Context context, @NonNull ChatSession session, View parent,
                                     @Nullable interfaceNotifyCircleUserChange notifyCircleUserChange) {
        this.context = context;
        this.session = session;
        this.parent = parent;
        this.notifyCircleUserChange = notifyCircleUserChange;

        // le profil peut ne pas être connu : la liste reste alors vide
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        final modelUserWs user = idUser != null ? session.users().await(idUser) : null;
        final List<modelCirclePurchase> owned = user != null ? user.getModelCirclePurchases() : null;
        if (owned != null) purchases.addAll(owned);
    }

    /**
     * Gets item count.
     *
     * @return the item count
     */
    @Override
    public int getItemCount() {
        return purchases.size();
    }

    /**
     * Gets item.
     *
     * @param position the position
     * @return the item
     */
    @Nullable
    public modelCirclePurchase getItem(int position) {
        return position >= 0 && position < purchases.size() ? purchases.get(position) : null;
    }

    /**
     * La part, de 0 à 100, des points de l'utilisateur dans le prix demandé. Un prix nul ou inconnu
     * vaut un objectif atteint, plutôt qu'une division par zéro.
     */
    private static int percent(float points, int required) {
        if (required <= 0) return 100;
        return Math.max(0, Math.min(100, (int) (points * 100 / required)));
    }

    /**
     * On create view holder create circle.
     *
     * @param parent   the parent
     * @param viewType the view type
     * @return the create circle
     */
    @NonNull
    @Override
    public CreateCircle onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_purchase_circle, parent, false);
        return new CreateCircle(view);
    }

    /**
     * On bind view holder.
     *
     * @param holder   the holder
     * @param position the position
     */
    @Override
    public void onBindViewHolder(@NonNull CreateCircle holder, int position) {
        final modelCirclePurchase circlePurchase = getItem(position);
        if (circlePurchase == null) return;

        // une ligne recyclée repart de l'état par défaut : tout ce qui est masqué ci-dessous est remontré ici
        holder.ProgressBarPurchase.setVisibility(View.VISIBLE);
        holder.ProgressBarPurchase.setEnabled(true);
        holder.ProgressBarPurchase.setClickable(true);
        holder.textViewInfoReward.setVisibility(View.VISIBLE);
        holder.itemPost.setVisibility(View.GONE);

        final fonctionCompilCircleRule circleRule = new fonctionCompilCircleRule(session, fonctionUserPreferences.getIdUserCurrent(), null);
        final modelCircle circle = circleRule.getModelForCircle(circlePurchase.getIdCircle());
        if (circle == null) {
            holder.textViewTitre.setText("");
            holder.ProgressBarPurchase.setVisibility(View.GONE);
            holder.textViewInfoReward.setVisibility(View.GONE);
            return;
        }

        holder.ProgressBarPurchase.setMax(100);
        holder.textViewTitre.setText(circle.getName());
        if (!circlePurchase.isCircle()) {
            if (circle.getPointEntry() == -1) {
                // le cercle n'est pas encore proposé : seul ce message s'affiche
                holder.textViewInfoReward.setText(R.string.purchase_circle_unavailable);
                holder.ProgressBarPurchase.setEnabled(false);
                holder.ProgressBarPurchase.setClickable(false);
                holder.ProgressBarPurchase.setVisibility(View.GONE);
                return;
            }
            holder.ProgressBarPurchase.setProgress(percent(fonctionUserPreferences.getPoints(),
                    circleRule.getPointRequiredForItem(enumRefCircleCommon.circle, circle)));

            final ArrayList<String> rewards = circle.getNewReward();
            if (rewards == null || rewards.isEmpty()) {
                holder.textViewInfoReward.setVisibility(View.GONE);
            } else {
                // l'en-tête, puis une ligne par droit que le cercle débloque ; un droit que l'application ne
                // sait pas nommer n'ajoute rien
                final StringBuilder compilTxt = new StringBuilder(context.getString(R.string.purchase_reward_header));
                for (String newReward : rewards) {
                    final int label = PurchaseLabels.reward(newReward);
                    if (label != 0) compilTxt.append('\n').append(context.getString(label));
                }

                holder.textViewInfoReward.setText(compilTxt);
            }

        } else {
            holder.textViewInfoReward.setVisibility(View.GONE);
            holder.ProgressBarPurchase.setVisibility(View.GONE);
            holder.itemPost.setVisibility(View.VISIBLE);

            holder.itemPurchase.setVisibility(View.VISIBLE);
            holder.itemPurchase.setAdapter(new AdapterInternalPurchaseCircle(session, CompileModelItemPurchase(circle)));
        }
    }

    @NonNull
    private ArrayList<ModelItemPurchase> CompileModelItemPurchase(@NonNull modelCircle circle) {
        ArrayList<ModelItemPurchase> itemPurchases = new ArrayList<>();

        // le serveur peut annoncer plus d'articles que l'application n'en nomme
        ModelItemPurchase itemPurchase;
        for (enumRefCircleCommon reference : PurchaseLabels.items(circle.getNbItemCircle())) {

            itemPurchase = new ModelItemPurchase();
            itemPurchase.setNameItem(context.getString(PurchaseLabels.item(reference)));
            itemPurchase.setReferenceItem(reference);

            itemPurchase.setIdCircle(circle.getIdCircle());
            itemPurchases.add(itemPurchase);

        }

        return itemPurchases;
    }

    /**
     * The type Model item purchase.
     */
    public static class ModelItemPurchase {
        /**
         * The Name item.
         */
        String nameItem;
        enumRefCircleCommon referenceItem;
        /**
         * The Id circle.
         */
        String idCircle;

        public ModelItemPurchase() {

        }

        public String getNameItem() {
            return nameItem;
        }

        public void setNameItem(String nameItem) {
            this.nameItem = nameItem;
        }

        public enumRefCircleCommon getReferenceItem() {
            return referenceItem;
        }

        public void setReferenceItem(enumRefCircleCommon referenceItem) {
            this.referenceItem = referenceItem;
        }

        public String getIdCircle() {
            return idCircle;
        }

        public void setIdCircle(String idCircle) {
            this.idCircle = idCircle;
        }
    }

    /**
     * The type Create circle.
     */
    static class CreateCircle extends RecyclerView.ViewHolder {

        /**
         * The Text view titre.
         */
        TextView textViewTitre, textViewInfoReward;
        /**
         * The Button purchase.
         */
        ProgressBar ProgressBarPurchase;
        /**
         * The Item post.
         */
        ConstraintLayout itemPost;

        /**
         * The Item purchase.
         */
        RecyclerView itemPurchase;

        /**
         * Instantiates a new Create circle.
         *
         * @param view the view
         */
        CreateCircle(@NonNull View view) {
            super(view);
            textViewTitre = view.findViewById(R.id.circlePurchase);
            textViewInfoReward = view.findViewById(R.id.info_newReward_circlePurchase);
            ProgressBarPurchase = view.findViewById(R.id.progress_purchase_circle);
            itemPost = view.findViewById(R.id.cardView_item_service);
            itemPurchase = view.findViewById(R.id.recyclerView_purchase_circle);
            // le layout manager ne change jamais : il est posé une fois, avant tout adaptateur
            itemPurchase.setLayoutManager(new LinearLayoutManager(view.getContext(), LinearLayoutManager.VERTICAL, false));

        }
    }

    /**
     * The type Adapter internal purchase circle.
     */
    static class AdapterInternalPurchaseCircle extends RecyclerView.Adapter<ViewItemPurchase> {

        /**
         * The Item purchases.
         */
        private final ArrayList<adapterPurchaseCircleUser.ModelItemPurchase> itemPurchases;
        /**
         * La session de chat : les droits du cercle de l'utilisateur s'y lisent.
         */
        @NonNull
        private final ChatSession session;

        /**
         * Instantiates a new Adapter internal purchase circle.
         *
         * @param session       la session de chat du processus
         * @param itemPurchases the item purchases
         */
        public AdapterInternalPurchaseCircle(@NonNull ChatSession session,
                                             ArrayList<adapterPurchaseCircleUser.ModelItemPurchase> itemPurchases) {
            this.session = session;
            this.itemPurchases = itemPurchases;
        }

        /**
         * On create view holder view item purchase.
         *
         * @param parent   the parent
         * @param viewType the view type
         * @return the view item purchase
         */
        @NonNull
        @Override
        public ViewItemPurchase onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_recycler_view_no_purchase, parent, false);
            return new ViewItemPurchase(view);
        }

        /**
         * On bind view holder.
         *
         * @param holder   the holder
         * @param position the position
         */
        @Override
        public void onBindViewHolder(@NonNull ViewItemPurchase holder, int position) {
            adapterPurchaseCircleUser.ModelItemPurchase item = getItem(position);
            // une ligne recyclée repart de l'état par défaut : barre visible, coche masquée
            holder.purchaseImageItem.setVisibility(View.INVISIBLE);
            holder.ProgressBarPurchaseItem.setVisibility(View.VISIBLE);
            if (item == null) return;

            final fonctionCompilCircleRule circleRule = new fonctionCompilCircleRule(session, fonctionUserPreferences.getIdUserCurrent(), null);
            final modelCircle circle = circleRule.getModelForCircle(item.getIdCircle());

            holder.ProgressBarPurchaseItem.setMax(100);
            holder.textViewTitre.setText(item.getNameItem());
            if (circle == null) {
                holder.ProgressBarPurchaseItem.setProgress(0);
                return;
            }

            final int pourcent = percent(fonctionUserPreferences.getPoints(),
                    circleRule.getPointRequiredForItem(item.getReferenceItem(), circle));
            if (pourcent == 100) {
                holder.purchaseImageItem.setVisibility(View.VISIBLE);
                holder.ProgressBarPurchaseItem.setVisibility(View.INVISIBLE);
            }
            holder.ProgressBarPurchaseItem.setProgress(pourcent);
        }

        /**
         * Gets item count.
         *
         * @return the item count
         */
        @Override
        public int getItemCount() {
            return itemPurchases.size();
        }

        /**
         * Gets item.
         *
         * @param position the position
         * @return the item
         */
        @Nullable
        public adapterPurchaseCircleUser.ModelItemPurchase getItem(int position) {
            return position >= 0 && position < itemPurchases.size() ? itemPurchases.get(position) : null;
        }
    }

    /**
     * The type View item purchase.
     */
    static class ViewItemPurchase extends RecyclerView.ViewHolder {
        /**
         * The Text view titre.
         */
        TextView textViewTitre;
        /**
         * The Button purchase item.
         */
        ProgressBar ProgressBarPurchaseItem;
        ImageView purchaseImageItem;

        /**
         * Instantiates a new View item purchase.
         *
         * @param itemView the item view
         */
        public ViewItemPurchase(@NonNull View itemView) {
            super(itemView);
            textViewTitre = itemView.findViewById(R.id.text_item_circle_purchase);
            ProgressBarPurchaseItem = itemView.findViewById(R.id.progress_item_purchase_circle);
            purchaseImageItem = itemView.findViewById(R.id.status_ok_item_circle_purchase);
        }
    }
}
