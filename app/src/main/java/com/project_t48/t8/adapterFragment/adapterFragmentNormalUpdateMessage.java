package com.project_t48.t8.adapterFragment;

import static com.project_t48.t8.model.modelCommonWs.getImageUser;
import static com.project_t48.t8.model.modelCommonWs.getUserService;

import android.content.Context;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.fonctionDate;
import com.project_t48.t8.fonction.fonctionRounted;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.model.modelUpdateMessage;
import com.projectt48.T6.model.modelUserWs;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Objects;

public class adapterFragmentNormalUpdateMessage extends RecyclerView.ViewHolder {

    private final TextView Message_creator;
    private final TextView date_creator;
    private final TextView point_creator;
    private final TextView DateJour;
    private final Context context;
    private final ConstraintLayout layout_creator, layout_friend;
    private final ImageView image_message_creator;
    private final LinearLayout messageCreator;

    public adapterFragmentNormalUpdateMessage(@NonNull final View itemView, Context context) {
        super(itemView);
        Message_creator = itemView.findViewById(R.id.txtMessage_creator);
        messageCreator = itemView.findViewById(R.id.constraintLayout_creator);
        LinearLayout messageFriend = itemView.findViewById(R.id.constraintLayout_friend);
        date_creator = itemView.findViewById(R.id.txtInfo_creator);
        image_message_creator = itemView.findViewById(R.id.image_message_creator);
        point_creator = itemView.findViewById(R.id.text_mumber_creator);
        TextView message_friend = itemView.findViewById(R.id.txtMessage_friend);
        TextView date_friend = itemView.findViewById(R.id.txtInfo_friend);
        ImageView image_message_friend = itemView.findViewById(R.id.image_message_friend);
        TextView point_friend = itemView.findViewById(R.id.text_number_friend);
        layout_creator = itemView.findViewById(R.id.layout_creator);
        layout_friend = itemView.findViewById(R.id.layout_friend);
        DateJour = itemView.findViewById(R.id.layoutTime);
        this.context = context;
    }

    public void SimpleItem(@NonNull modelUpdateMessage item, @Nullable modelUpdateMessage oldItem, int position) {

        fonctionUserPreferences.ApplyThemeForView(messageCreator, fonctionUserPreferences.getColorTheme());
        modelUserWs userRequest = Objects.requireNonNull(getUserService(fonctionUserPreferences.getIdUserCurrent()));
        String date = new fonctionDate(context).displayTimeString(item.getDate());
        String heures = new SimpleDateFormat("HH.mm.ss", Locale.getDefault()).format(new Date(item.getDate()));
        if (position - 1 > -1 && oldItem != null && !date.isEmpty() && !date.equals(new fonctionDate(context).displayTimeString(oldItem.getDate()))) {
            DateJour.setVisibility(View.VISIBLE);
            DateJour.setTextColor(context.getResources().getColor(R.color.color_White, null));
            DateJour.setText(date);

        } else {
            DateJour.setVisibility(View.GONE);
        }

        layout_friend.setVisibility(View.GONE);
        point_creator.setVisibility(View.GONE);
        layout_creator.setVisibility(View.VISIBLE);
        Message_creator.setText(item.getNewMessage());
        fonctionUserPreferences.ApplyThemeForView(layout_creator, -1);

        // on appelle la fonction date
        date_creator.setText("à " + heures);
        if (oldItem != null && oldItem.getIdUser().equals(item.getIdUser()) &&
                !date.isEmpty() && !date.equals(new fonctionDate(context).displayTimeString(oldItem.getDate()))) {
            image_message_creator.setVisibility(View.INVISIBLE);
        } else {
            if (getImageUser(userRequest.getIdUser()) != null) {
                new fonctionRounted(getImageUser(userRequest.getIdUser()), R.color.color_Light_Green, context, image_message_creator);
            }
        }

    }
}
