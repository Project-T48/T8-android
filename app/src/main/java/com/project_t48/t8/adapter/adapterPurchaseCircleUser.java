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

import java.util.ArrayList;
import java.util.List;

/**
 * The type Adapter purchase circle user.
 */
public class adapterPurchaseCircleUser extends RecyclerView.Adapter<adapterPurchaseCircleUser.CreateCircle> {
    /*
     * The constant notifyCircleUserChange.
     */
    @Nullable
    private static interfaceNotifyCircleUserChange notifyCircleUserChange = null;
    /**
     * The Context.
     */
    private final Context context;
    /**
     * The Parent.
     */
    private final View parent;
    /**
     * The Circles.
     */
    private ArrayList<modelCircle> circles;
/**
 * The User.
 */

    /**
     * Instantiates a new Adapter purchase circle user.
     *
     * @param context                the context
     * @param parent                 the parent
     * @param notifyCircleUserChange the notify circle user change
     */
    public adapterPurchaseCircleUser(Context context, View parent, interfaceNotifyCircleUserChange notifyCircleUserChange) {
        this.context = context;
        this.parent = parent;
        adapterPurchaseCircleUser.notifyCircleUserChange = notifyCircleUserChange;
    }

    /**
     * Gets item count.
     *
     * @return the item count
     */
    @Override
    public int getItemCount() {
        if (fonctionUserPreferences.getIdUserCurrent() != null) {
            circles = fonctionUserPreferences.getCircleAll();
            return circles.size();
        } else {
            return 0;
        }
    }

    /**
     * Gets item.
     *
     * @param position the position
     * @return the item
     */
    @Nullable
    public modelCirclePurchase getItem(int position) {
        List list = getUserService(fonctionUserPreferences.getIdUserCurrent()).getModelCirclePurchases();
        if (list != null && list.size() > 0) {
            return (modelCirclePurchase) list.get(position);
        }
        return null;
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
        modelCirclePurchase circlePurchase = getItem(position);
        if (circlePurchase != null) {
            fonctionCompilCircleRule circleRule = new fonctionCompilCircleRule(fonctionUserPreferences.getIdUserCurrent(), null);
            modelCircle circle = circleRule.getModelForCircle(circlePurchase.getIdCircle());

            if (circle != null) {
                holder.ProgressBarPurchase.setMax(100);
                holder.textViewTitre.setText(circle.getName());
                if (!circlePurchase.isCircle()) {
                    ModelItemPurchase itemPurchase;
                    itemPurchase = new ModelItemPurchase();
                    itemPurchase.setIdCircle(circlePurchase.getIdCircle());
                    itemPurchase.setReferenceItem(enumRefCircleCommon.values()[0]);
                    itemPurchase.setNameItem(context.getResources().getStringArray(R.array.value_name_purchase)[0]);
                    int pourcent = (int) (fonctionUserPreferences.getPoints() * 100 / circleRule.getPointRequiredForItem(itemPurchase.getReferenceItem(), circle));
                    if (pourcent < 0) pourcent = 0;
                    else if (pourcent > 100) pourcent = 100;
                    if (circle.getPointEntry() == -1) {
                        holder.textViewInfoReward.setText(context.getResources().getTextArray(R.array.value_name_purchase)[5]);
                        holder.ProgressBarPurchase.setEnabled(false);
                        holder.ProgressBarPurchase.setClickable(false);
                        holder.ProgressBarPurchase.setVisibility(View.GONE);
                    } else {
                        holder.ProgressBarPurchase.setProgress(pourcent);

                    }
                    holder.itemPost.setVisibility(View.GONE);

                    if (circle.getNewReward().size() == 0) {
                        holder.textViewInfoReward.setVisibility(View.GONE);
                    } else {
                        StringBuilder compilTxt = new StringBuilder();
                        for (String newReward : circle.getNewReward()) {
                            if (newReward.equals(enumParamCircle.modifMessage.name())) {
                                compilTxt.append("\n").append(context.getResources().getStringArray(R.array.newRewardCircle)[1]);
                            }
                            if (newReward.equals(enumParamCircle.imageMedia.name())) {
                                compilTxt.append("\n").append(context.getResources().getStringArray(R.array.newRewardCircle)[2]);
                            }
                            if (newReward.equals(enumParamCircle.sonMedia.name())) {
                                compilTxt.append("\n").append(context.getResources().getStringArray(R.array.newRewardCircle)[3]);
                            }
                            if (newReward.equals(enumParamCircle.videoMedia.name())) {
                                compilTxt.append("\n").append(context.getResources().getStringArray(R.array.newRewardCircle)[4]);
                            }
                            if (newReward.equals(enumParamCircle.createProtectedGroup.name())) {
                                compilTxt.append("\n").append(context.getResources().getStringArray(R.array.newRewardCircle)[5]);
                            }
                            if (newReward.equals(enumParamCircle.createPrivateGroup.name())) {
                                compilTxt.append("\n").append(context.getResources().getStringArray(R.array.newRewardCircle)[6]);
                            }

                        }

                        holder.textViewInfoReward.setText(String.format("%s%s", context.getResources().getStringArray(R.array.newRewardCircle)[0], compilTxt));
                    }

                } else {
                    holder.textViewInfoReward.setVisibility(View.GONE);
                    holder.ProgressBarPurchase.setVisibility(View.GONE);
                    holder.itemPost.setVisibility(View.VISIBLE);

                    ArrayList<ModelItemPurchase> modelCirclePurchase = CompileModelItemPurchase(circle);
                    holder.itemPurchase.setVisibility(View.GONE);
                    AdapterInternalPurchaseCircle adapterInternalPurchaseCircle = new AdapterInternalPurchaseCircle(modelCirclePurchase);
                    holder.itemPurchase.setVisibility(View.VISIBLE);
                    holder.itemPurchase.setAdapter(adapterInternalPurchaseCircle);
                    holder.itemPurchase.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false));

                }
            }
        }
    }

    @NonNull
    private ArrayList<ModelItemPurchase> CompileModelItemPurchase(@NonNull modelCircle circle) {
        ArrayList<ModelItemPurchase> itemPurchases = new ArrayList<>();

        ModelItemPurchase itemPurchase;
        for (int i = 0; i < circle.getNbItemCircle(); i++) {

            itemPurchase = new ModelItemPurchase();
            itemPurchase.setNameItem(context.getResources().getStringArray(R.array.value_name_purchase)[i + 1]);
            itemPurchase.setReferenceItem(enumRefCircleCommon.values()[i + 1]);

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

            /**
             * The Context.
             */
            this.itemPurchases = itemPurchases;
            /**
             * The Parent.
             */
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
            fonctionCompilCircleRule circleRule = new fonctionCompilCircleRule(fonctionUserPreferences.getIdUserCurrent(), null);
            modelCircle circle = circleRule.getModelForCircle(item.getIdCircle());
            holder.purchaseImageItem.setVisibility(View.INVISIBLE);

            int pourcent = (int) (fonctionUserPreferences.getPoints() * 100 / circleRule.getPointRequiredForItem(item.getReferenceItem(), circle));
            if (pourcent < 0) pourcent = 0;
            else if (pourcent > 100) pourcent = 100;

            holder.ProgressBarPurchaseItem.setMax(100);
            holder.textViewTitre.setText(item.getNameItem());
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
 * Gets item count for false.
 *
 * @return the item count for false
 * <p>
 * Gets item.
 * @param position the position
 * @return the item
 * <p>
 * Gets item.
 * @param position the position
 * @return the item
 */

        /**
         * Gets item.
         *
         * @param position the position
         * @return the item
         */
        @Nullable
        public adapterPurchaseCircleUser.ModelItemPurchase getItem(int position) {
            List list = itemPurchases;
            if (list != null && list.size() > 0) {
                return (adapterPurchaseCircleUser.ModelItemPurchase) list.get(position);
            }
            return null;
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
