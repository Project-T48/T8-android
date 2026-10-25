package com.project_t48.t8.adapter;

import static com.project_t48.t8.model.modelCommonWs.getImageUser;
import static com.project_t48.t8.model.modelCommonWs.getUserService;
import static com.project_t48.t8.model.modelCommonWs.removeGroup;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.appelReseau.callDownloadImageUserWs;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionRounted;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.model.modelCommonWs;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelUserWs;

import java.util.ArrayList;
import java.util.concurrent.Executors;

/**
 * The type Adapter view pager group message.
 */
public class adapterViewPagerGroupMessage extends RecyclerView.Adapter<adapterViewPagerGroupMessage.item> {

/**
 * The Group suivis.
 */
    /**
     * The Context.
     */
    private final Context context;
    /**
     * The Listener service message group.
     */
    private final clickListenerServiceMessageGroup listenerServiceMessageGroup;
    /**
     * The Img last user message.
     */
    protected volatile ImageView imgLastUserMessage;

    /**
     * Instantiates a new Adapter view pager group message.
     *
     * @param context                     the context
     * @param listenerServiceMessageGroup the listener service message group
     * @param imgLastUserMessage          the img last user message
     */
    public adapterViewPagerGroupMessage(Context context, clickListenerServiceMessageGroup listenerServiceMessageGroup,
                                        ImageView imgLastUserMessage) {
        this.context = context;
        this.listenerServiceMessageGroup = listenerServiceMessageGroup;
        this.imgLastUserMessage = imgLastUserMessage;

    }

    /**
     * Gets items.
     *
     * @return the items
     */
    @NonNull
    public ArrayList<modelGroup> getItems() {
        return modelCommonWs.getGroupConnectedReadOnly();
    }

    /**
     * Add item.
     */
    public void refresh() {
        fonctionCallHandlerSecure.runOnUiThread(() -> notifyItemInserted(getItemCount() - 1));

    }

    /**
     * Gets item.
     *
     * @param position the position
     * @return the item
     */
    @Nullable
    modelGroup getItem(int position) {
        if (modelCommonWs.getGroupConnectedReadOnly().size() >= position) {
            return modelCommonWs.getGroupConnectedReadOnly().get(position);
        } else {
            return null;
        }
    }

    /**
     * Remove.
     *
     * @param i the
     */
    public void remove(int i) {
        notifyItemRemoved(i);
        removeGroup(modelCommonWs.getGroupConnectedReadOnly().get(i).getIdGroup());
    }

    /**
     * On create view holder item.
     *
     * @param parent   the parent
     * @param viewType the view type
     * @return the item
     */
    @NonNull
    @Override
    public item onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View viewLayout = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_group_message, parent, false);
        return new item(viewLayout);
    }

    /**
     * On bind view holder.
     *
     * @param holder   the holder
     * @param position the position
     */
    @Override
    public void onBindViewHolder(@NonNull item holder, int position) {
        final modelGroup suivi = getItem(position);
        if (suivi != null && suivi.getIdGroup() != null && !suivi.getIdGroup().isEmpty()) {
            holder.lancement(suivi);

        }
    }

    /**
     * Gets item count.
     *
     * @return the item count
     */
    @Override
    public int getItemCount() {
        return modelCommonWs.getGroupConnectedReadOnly().size();
    }

    /**
     * Gets item first.
     *
     * @return the item first
     */
    @Nullable
    public modelGroup getItemFirst() {
        if (modelCommonWs.getGroupConnectedReadOnly().size() > 0)
            return modelCommonWs.getGroupConnectedReadOnly().get(0);
        else return null;
    }

    /**
     * The interface Click listener service message group.
     */
    public interface clickListenerServiceMessageGroup {
        /**
         * Listener display group.
         *
         * @param group the group
         */
        void listenerDisplayGroup(modelGroup group);
    }

    /**
     * The type Item.
     */
    public class item extends RecyclerView.ViewHolder {

        private final TextView title_service;
        private final ImageView img_service;


        private final ConstraintLayout layout_item;

        /**
         * Instantiates a new Item.
         *
         * @param itemView the item view
         */
        public item(@NonNull View itemView) {
            super(itemView);
            title_service = itemView.findViewById(R.id.title_item_service);
            img_service = itemView.findViewById(R.id.icon_item_service);
            layout_item = itemView.findViewById(R.id.layout_item_service);
        }

        public void lancement(@NonNull modelGroup group) {
            modelUserWs userGroup = getUserService(group.getIdUser());
            modelUserWs userRequest = getUserService(fonctionUserPreferences.getIdUserCurrent());
            title_service.setTextColor(ContextCompat.getColor(context, R.color.color_Blue_Light));
            if (group.getName() != null && !group.getName().isEmpty())
                title_service.setText(group.getName());
            else title_service.setText(group.getIdGroup());
            if (userGroup != null && getImageUser(userGroup.getIdUser()) == null && userGroup.getPhotoUser() != null && !userGroup.getPhotoUser().isEmpty()) {
                ArrayList<modelUserWs> userWs = new ArrayList<modelUserWs>();
                userWs.add(userGroup);
                new callDownloadImageUserWs(context, fonctionModificationInterface.convertDpToPx(context, 50),
                        fonctionModificationInterface.convertDpToPx(context, 50), true, (View) img_service, (adapterMessageGroup) null)
                        .executeOrder(Executors.newSingleThreadExecutor(), userWs);
            } else if (userGroup != null && getImageUser(userGroup.getIdUser()) != null) {
                new fonctionRounted(getImageUser(userGroup.getIdUser()), "#7CB342", context, (ImageView) img_service);
            }

            img_service.setOnClickListener(v -> new fonctionT8Dialog(context).dialogInfoPublic(itemView.getRootView(), userRequest, userGroup, group, null, null));
            layout_item.setOnClickListener(view -> listenerServiceMessageGroup.listenerDisplayGroup(group));
        }
    }
}

