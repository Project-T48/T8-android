package com.project_t48.t8.adapterFragment;

import static com.project_t48.t8.model.modelCommonWs.getImageUser;
import static com.project_t48.t8.model.modelCommonWs.getUserService;

import android.content.Context;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterInternalItemMessage;
import com.project_t48.t8.fonction.fonctionDate;
import com.project_t48.t8.fonction.fonctionPagerIndicator;
import com.project_t48.t8.fonction.fonctionPreCachingLayoutManager;
import com.project_t48.t8.fonction.fonctionRounted;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelUserWs;

import org.jetbrains.annotations.Nullable;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class adapterFragmentMediaContent extends RecyclerView.ViewHolder {

    /**
     * The Message creator.
     */
    private final TextView Message_creator, /**
     * The Date creator.
     */
    date_creator, /**
     * The Point creator.
     */
    point_creator, /**
     * The Point friend.
     */
    point_friend, /**
     * The Date jour.
     */
    DateJour;
    /**
     * The Layout creator.
     */
    private final ConstraintLayout layout_creator;
    /**
     * The Creator for media content.
     */
    private final LinearLayout creator_for_media_content;
    /**
     * The Image message creator.
     */
    private final ImageView image_message_creator, image_message_friend;
    /**
     * The Recycler view creator for media content.
     */
    private final RecyclerView recyclerView_creator_for_media_content;
    private final Context context;
    private final fonctionT8Dialog.ListenerActionButtonChat listenerActionButtonChat;
    private final adapterInternalItemMessage.inflaterContentMedia inflaterContentMedia;
    private final modelGroup currentGroup;

    /**
     * Instantiates a new Multiple media content.
     *
     * @param parentView   the item view
     * @param currentGroup
     */
    public adapterFragmentMediaContent(@NonNull final View parentView, Context context, fonctionT8Dialog.ListenerActionButtonChat listenerActionButtonChat,
                                       adapterInternalItemMessage.inflaterContentMedia inflaterContentMedia, modelGroup currentGroup) {
        super(parentView);
        Message_creator = parentView.findViewById(R.id.txtMessage_creator_for_media_content);

        date_creator = parentView.findViewById(R.id.txtInfo_creator_for_media_content);
        image_message_creator = parentView.findViewById(R.id.image_message_creator_for_media_content);
        point_creator = parentView.findViewById(R.id.text_number_creator_for_media_content);

        recyclerView_creator_for_media_content = parentView.findViewById(R.id.recyclerView_creator_for_media_content);
        this.context = context;
        this.listenerActionButtonChat = listenerActionButtonChat;
        this.inflaterContentMedia = inflaterContentMedia;
        this.currentGroup = currentGroup;
        recyclerView_creator_for_media_content.setDrawingCacheEnabled(true);
        recyclerView_creator_for_media_content.setDrawingCacheQuality(View.DRAWING_CACHE_QUALITY_AUTO);

        image_message_friend = parentView.findViewById(R.id.image_message_friend_for_media_content);
        point_friend = parentView.findViewById(R.id.text_number_friend_for_media_content);

        layout_creator = parentView.findViewById(R.id.layout_creator_for_media_content);
        creator_for_media_content = parentView.findViewById(R.id.layout_text_media_content);
        DateJour = parentView.findViewById(R.id.layoutTime_for_media_content);
    }

    /**
     * Media item.
     *
     * @param item     the item
     * @param position the position
     */
    public void MediaItem(@androidx.annotation.Nullable modelMessageGroup item, @Nullable modelMessageGroup oldItem, int position) {
        if (item != null) {
            modelUserWs userReport = getUserService(item.getIdUser());
            modelUserWs userRequest = getUserService(fonctionUserPreferences.getIdUserCurrent());
            String date = new fonctionDate(context).displayTimeString(item.getDate());

            if (item.getMessage() == null || item.getMessage().isEmpty()) {
                creator_for_media_content.setVisibility(View.GONE);
            }
            if (item.getUpdates().isEmpty()) {
                Message_creator.setText(item.getMessage());
            } else {
                Message_creator.setText(item.getUpdates().get(item.getUpdates().size() - 1).getNewMessage());
            }
            layout_creator.setOnClickListener((view) -> new fonctionT8Dialog(context,
                    listenerActionButtonChat).dialogInfoPublic(itemView, userRequest, userReport, currentGroup, item, listenerActionButtonChat));

            if (userReport.getIdUser().equals(userRequest.getIdUser())) {
                if (item.isPlayAnimation()) {
                    item.setPlayAnimation(false);
                    layout_creator.setAnimation(AnimationUtils.loadAnimation(context, R.anim.enter_by_right));
                    image_message_creator.setAnimation(AnimationUtils.loadAnimation(context, R.anim.appearance));
                }
                fonctionUserPreferences.ApplyThemeForView(point_creator, -1);
                point_creator.setVisibility(View.VISIBLE);
                point_creator.setText(String.valueOf(item.getPoints()));
                fonctionUserPreferences.ApplyThemeForView(layout_creator, -1);
                if (oldItem != null && oldItem.getIdUser().equals(item.getIdUser()) &&
                        !date.isEmpty() && date.equals(new fonctionDate(context).displayTimeString(oldItem.getDate()))) {
                    image_message_creator.setVisibility(View.GONE);
                } else {
                    if (getImageUser(userRequest.getIdUser()) != null) {
                        new fonctionRounted(getImageUser(userRequest.getIdUser()), R.color.color_Light_Green, context, image_message_creator);
                    }
                }
                point_friend.setVisibility(View.GONE);
                image_message_friend.setVisibility(View.GONE);
            } else {
                if (item.isPlayAnimation()) {
                    item.setPlayAnimation(false);
                    layout_creator.setAnimation(AnimationUtils.loadAnimation(context,
                            R.anim.enter_by_left));
                    image_message_friend.setAnimation(AnimationUtils.loadAnimation(context,
                            R.anim.appearance));
                }
                point_creator.setVisibility(View.GONE);
                image_message_creator.setVisibility(View.GONE);

                fonctionUserPreferences.ApplyThemeForView(point_friend, -1);
                point_friend.setVisibility(View.VISIBLE);
                point_friend.setText(String.valueOf(item.getPoints()));
                image_message_friend.setVisibility(View.VISIBLE);
                if (oldItem != null && oldItem.getIdUser().equals(item.getIdUser()) &&
                        !date.isEmpty() && !date.equals(new fonctionDate(context).displayTimeString(oldItem.getDate()))
                ) {
                    image_message_friend.setVisibility(View.GONE);
                } else {
                    if (getImageUser(userReport.getIdUser()) != null) {
                        new fonctionRounted(getImageUser(userReport.getIdUser()), R.color.color_Light_Green, context, image_message_friend);
                    }
                }

            }
            String heures = new SimpleDateFormat("HH.mm.ss", Locale.getDefault()).format(new Date(item.getDate()));
            if (position - 1 > 0 && oldItem != null && !date.isEmpty()
                    && !date.equals(new fonctionDate(context).displayTimeString(oldItem.getDate()))) {
                DateJour.setVisibility(View.VISIBLE);
                DateJour.setText("le " + date);
            } else {
                DateJour.setVisibility(View.GONE);
            }
            adapterInternalItemMessage itemListDataAdapter = new adapterInternalItemMessage(context, item,
                    inflaterContentMedia);
            fonctionUserPreferences.ApplyThemeForView(recyclerView_creator_for_media_content, 1);
            fonctionPreCachingLayoutManager layoutManager = new fonctionPreCachingLayoutManager(context);
            DisplayMetrics displayMetrics = new DisplayMetrics();
            WindowManager windowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
            windowManager.getDefaultDisplay().getMetrics(displayMetrics);
            int height = displayMetrics.widthPixels;
            layoutManager.setOrientation(LinearLayoutManager.HORIZONTAL);
            layoutManager.setReverseLayout(false);
            layoutManager.setExtraLayoutSpace(height);
            recyclerView_creator_for_media_content.setAdapter(itemListDataAdapter);
            recyclerView_creator_for_media_content.setLayoutManager(layoutManager);
            recyclerView_creator_for_media_content.addItemDecoration(new fonctionPagerIndicator(
                    context.getResources().getColor(R.color.color_Red_Dark), context.getResources().getColor(R.color.color_Blue_Dark)));

            // on appelle la fonction date
            date_creator.setText("à " + heures);
        } else {
            layout_creator.setVisibility(View.GONE);
        }
    }
}
