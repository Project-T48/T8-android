package com.project_t48.t8.adapterFragment;

import static com.project_t48.t8.model.modelCommonWs.getImageUser;
import static com.project_t48.t8.model.modelCommonWs.getUserService;

import android.content.Context;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.fonctionDate;
import com.project_t48.t8.fonction.fonctionRounted;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelUserWs;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Objects;

public class adapterFragmentNormalMessage extends RecyclerView.ViewHolder {

    private final TextView Message_creator;
    private final TextView
            date_creator;
    private final TextView /**
     * The Message friend.
     */
            Message_friend;
    private final TextView /**
     * The Date friend.
     */
            date_friend;
    private final TextView /**
     * The Point creator.
     */
            point_creator;
    private final TextView /**
     * The Point friend.
     */
            point_friend;
    private final TextView /**
     * The Date jour.
     */
            DateJour;
    private final Context context;
    private final fonctionT8Dialog.ListenerActionButtonChat listenerActionButtonChat;
    private final ConstraintLayout layout_creator, layout_friend;
    private final ImageView image_message_creator, image_message_friend;
    private final LinearLayout messageFriend, messageCreator;
    private final modelGroup currentGroup;

    public adapterFragmentNormalMessage(@NonNull final View itemView, Context context, fonctionT8Dialog.ListenerActionButtonChat listenerActionButtonChat, modelGroup currentGroup) {
        super(itemView);
        Message_creator = itemView.findViewById(R.id.txtMessage_creator);
        messageCreator = itemView.findViewById(R.id.constraintLayout_creator);
        messageFriend = itemView.findViewById(R.id.constraintLayout_friend);
        date_creator = itemView.findViewById(R.id.txtInfo_creator);
        image_message_creator = itemView.findViewById(R.id.image_message_creator);
        point_creator = itemView.findViewById(R.id.text_mumber_creator);

        Message_friend = itemView.findViewById(R.id.txtMessage_friend);
        date_friend = itemView.findViewById(R.id.txtInfo_friend);
        image_message_friend = itemView.findViewById(R.id.image_message_friend);
        point_friend = itemView.findViewById(R.id.text_number_friend);
        layout_creator = itemView.findViewById(R.id.layout_creator);
        layout_friend = itemView.findViewById(R.id.layout_friend);
        DateJour = itemView.findViewById(R.id.layoutTime);
        this.context = context;
        this.listenerActionButtonChat = listenerActionButtonChat;
        this.currentGroup = currentGroup;
    }

    public void SimpleItem(@NonNull modelMessageGroup item, @Nullable modelMessageGroup oldItem, int position) {

        fonctionUserPreferences.ApplyThemeForView(messageCreator, fonctionUserPreferences.getColorTheme());

        modelUserWs userReport = Objects.requireNonNull(getUserService(item.getIdUser()));
        modelUserWs userRequest = Objects.requireNonNull(getUserService(fonctionUserPreferences.getIdUserCurrent()));
        String date = new fonctionDate(context).displayTimeString(item.getDate());
        String heures = new SimpleDateFormat("HH.mm.ss", Locale.getDefault()).format(new Date(item.getDate()));

        if (position - 1 > -1 && oldItem != null && !date.isEmpty()
                && !date.equals(new fonctionDate(context).displayTimeString(oldItem.getDate()))) {
            DateJour.setVisibility(View.VISIBLE);
            DateJour.setTextColor(ContextCompat.getColor(context, R.color.color_White));
            DateJour.setText(date);
        } else {
            DateJour.setVisibility(View.GONE);
        }

        if (userReport.getIdUser().equals(userRequest.getIdUser())) {
            layout_friend.setVisibility(View.GONE);
            layout_creator.setVisibility(View.VISIBLE);
            layout_creator.setOnClickListener((view) -> new fonctionT8Dialog(context,
                    listenerActionButtonChat).dialogInfoPublic(itemView, userRequest, userReport, currentGroup, item, listenerActionButtonChat));

            fonctionUserPreferences.ApplyThemeForView(layout_creator, -1);
            if (item.isPlayAnimation()) {
                item.setPlayAnimation(false);
                layout_creator.setAnimation(AnimationUtils.loadAnimation(context, R.anim.enter_by_right));
                image_message_creator.setAnimation(AnimationUtils.loadAnimation(context, R.anim.appearance));
            }
            if (item.getUpdates().isEmpty()) {
                Message_creator.setText(item.getMessage());
            } else {
                Message_creator.setText(item.getUpdates().get(item.getUpdates().size() - 1).getNewMessage());
            }
            point_creator.setText(String.valueOf(item.getPoints()));
            fonctionUserPreferences.ApplyThemeForView(point_creator, -1);

            // on appelle la fonction date
            date_creator.setText("à " + heures);
            if (oldItem != null && oldItem.getIdUser().equals(item.getIdUser()) &&
                    !date.isEmpty() && !date.equals(new fonctionDate(context).convertMilisecond(oldItem.getDate(), false))) {
                image_message_creator.setVisibility(View.INVISIBLE);
            } else {
                if (getImageUser(userRequest.getIdUser()) != null) {
                    new fonctionRounted(getImageUser(userRequest.getIdUser()), R.color.color_Light_Green, context, image_message_creator);
                }
            }

        } else {
            layout_creator.setVisibility(View.GONE);
            layout_friend.setVisibility(View.VISIBLE);
            layout_friend.setOnClickListener((view) -> new fonctionT8Dialog(context,
                    listenerActionButtonChat).dialogInfoPublic(itemView, userRequest, userReport, currentGroup, item, listenerActionButtonChat));

            if (item.isPlayAnimation()) {
                item.setPlayAnimation(false);
                layout_friend.setAnimation(AnimationUtils.loadAnimation(context, R.anim.enter_by_left));
                image_message_friend.setAnimation(AnimationUtils.loadAnimation(context, R.anim.appearance));
            }
            if (item.getUpdates().isEmpty()) {
                Message_friend.setText(item.getMessage());
            } else {
                Message_friend.setText(item.getUpdates().get(item.getUpdates().size() - 1).getNewMessage());
            }

            date_friend.setText("à " + heures + " par  " + userRequest.getName());
            point_friend.setText(String.valueOf(item.getPoints()));
            fonctionUserPreferences.ApplyThemeForView(point_friend, -1);

            if (oldItem != null && oldItem.getIdUser().equals(item.getIdUser()) &&
                    !date.isEmpty() && date.equals(new fonctionDate(context).displayTimeString(oldItem.getDate()))) {
                image_message_friend.setVisibility(View.INVISIBLE);
            } else {
                if (getImageUser(userReport.getIdUser()) != null) {
                    new fonctionRounted(getImageUser(userReport.getIdUser()), R.color.color_Light_Green, context, image_message_friend);
                }
            }
        }

    }
}
