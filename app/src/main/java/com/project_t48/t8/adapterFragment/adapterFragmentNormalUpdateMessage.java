package com.project_t48.t8.adapterFragment;


import android.content.Context;
import android.view.View;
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
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.fonction.Views;
import com.projectt48.T6.model.modelUpdateMessage;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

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
        date_creator = itemView.findViewById(R.id.txtInfo_creator);
        image_message_creator = itemView.findViewById(R.id.image_message_creator);
        point_creator = itemView.findViewById(R.id.text_mumber_creator);
        layout_creator = itemView.findViewById(R.id.layout_creator);
        layout_friend = itemView.findViewById(R.id.layout_friend);
        DateJour = itemView.findViewById(R.id.layoutTime);
        this.context = context;
    }

    public void SimpleItem(@NonNull modelUpdateMessage item, @Nullable modelUpdateMessage oldItem, int position) {

        fonctionUserPreferences.ApplyThemeForView(messageCreator, fonctionUserPreferences.getColorTheme());
        final String idCurrent = fonctionUserPreferences.getIdUserCurrent();
        final fonctionDate dates = new fonctionDate(context);
        String date = dates.displayTimeString(item.getDate());
        String heures = new SimpleDateFormat("HH.mm.ss", Locale.getDefault()).format(new Date(item.getDate()));
        final boolean newDay = position - 1 > -1 && oldItem != null && !date.isEmpty()
                && !date.equals(dates.displayTimeString(oldItem.getDate()));
        if (newDay) {
            DateJour.setTextColor(ContextCompat.getColor(context, R.color.color_White));
            DateJour.setText(date);
        }
        Views.setVisible(DateJour, newDay);

        layout_friend.setVisibility(View.GONE);
        point_creator.setVisibility(View.GONE);
        layout_creator.setVisibility(View.VISIBLE);
        Message_creator.setText(item.getNewMessage());
        fonctionUserPreferences.ApplyThemeForView(layout_creator, -1);

        // on appelle la fonction date
        date_creator.setText("à " + heures);
        // masqué si le message précédent est du même auteur le même jour
        adapterFragmentRules.showAvatar(image_message_creator, idCurrent,
                adapterFragmentRules.sameAuthorSameDay(dates, date, item, oldItem), View.INVISIBLE);

    }
}
