package com.project_t48.t8.adapter;

import static com.project_t48.t8.model.modelCommonWs.getUserService;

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
import com.project_t48.t8.enumClass.enumParamCircle;
import com.projectt48.T6.enums.enumRefCircleCommon;
import com.project_t48.t8.fonction.fonctionCompilCircleRule;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.interfaces.interfaceNotifyCircleUserChange;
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
     * écran ne montre que la progression vers chaque cercle, il n'achète rien. Et l'appeler ne
     * rafraîchirait pas l'écran Cercle : le rappel enregistré est celui du fragment Achats, qui n'a
     * pas les vues du fragment Cercle. Le brancher ou le retirer est la décision AD-143 du rapport.
     */
    @Nullable
    private final interfaceNotifyCircleUserChange notifyCircleUserChange;
    /**
     * The Context.
     */
    private final Context context;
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
     * @param parent                 the parent
     * @param notifyCircleUserChange the notify circle user change
     */
    public adapterPurchaseCircleUser(Context context, View parent, @Nullable interfaceNotifyCircleUserChange notifyCircleUserChange) {
        this.context = context;
        this.parent = parent;
        this.notifyCircleUserChange = notifyCircleUserChange;

        // le profil peut ne pas être connu : la liste reste alors vide
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        final modelUserWs user = idUser != null ? getUserService(idUser) : null;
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

        final fonctionCompilCircleRule circleRule = new fonctionCompilCircleRule(fonctionUserPreferences.getIdUserCurrent(), null);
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
                holder.textViewInfoReward.setText(context.getResources().getTextArray(R.array.value_name_purchase)[5]);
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
                final String[] labels = context.getResources().getStringArray(R.array.newRewardCircle);
                StringBuilder compilTxt = new StringBuilder();
                for (String newReward : rewards) {
                    if (newReward.equals(enumParamCircle.modifMessage.name())) {
                        compilTxt.append("\n").append(labels[1]);
                    }
                    if (newReward.equals(enumParamCircle.imageMedia.name())) {
                        compilTxt.append("\n").append(labels[2]);
                    }
                    if (newReward.equals(enumParamCircle.sonMedia.name())) {
                        compilTxt.append("\n").append(labels[3]);
                    }
                    if (newReward.equals(enumParamCircle.videoMedia.name())) {
                        compilTxt.append("\n").append(labels[4]);
                    }
                    if (newReward.equals(enumParamCircle.createProtectedGroup.name())) {
                        compilTxt.append("\n").append(labels[5]);
                    }
                    if (newReward.equals(enumParamCircle.createPrivateGroup.name())) {
                        compilTxt.append("\n").append(labels[6]);
                    }

                }

                holder.textViewInfoReward.setText(String.format("%s%s", labels[0], compilTxt));
            }

        } else {
            holder.textViewInfoReward.setVisibility(View.GONE);
            holder.ProgressBarPurchase.setVisibility(View.GONE);
            holder.itemPost.setVisibility(View.VISIBLE);

            holder.itemPurchase.setVisibility(View.VISIBLE);
            holder.itemPurchase.setAdapter(new AdapterInternalPurchaseCircle(CompileModelItemPurchase(circle)));
        }
    }

    @NonNull
    private ArrayList<ModelItemPurchase> CompileModelItemPurchase(@NonNull modelCircle circle) {
        ArrayList<ModelItemPurchase> itemPurchases = new ArrayList<>();

        final String[] names = context.getResources().getStringArray(R.array.value_name_purchase);
        final enumRefCircleCommon[] refs = enumRefCircleCommon.values();
        // le serveur peut annoncer plus d'articles que les libellés et les références n'en connaissent
        final int count = Math.min(circle.getNbItemCircle(), Math.min(names.length, refs.length) - 1);
        ModelItemPurchase itemPurchase;
        for (int i = 0; i < count; i++) {

            itemPurchase = new ModelItemPurchase();
            itemPurchase.setNameItem(names[i + 1]);
            itemPurchase.setReferenceItem(refs[i + 1]);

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
         * Instantiates a new Adapter internal purchase circle.
         *
         * @param itemPurchases the item purchases
         */
        public AdapterInternalPurchaseCircle(ArrayList<adapterPurchaseCircleUser.ModelItemPurchase> itemPurchases) {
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

            final fonctionCompilCircleRule circleRule = new fonctionCompilCircleRule(fonctionUserPreferences.getIdUserCurrent(), null);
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
