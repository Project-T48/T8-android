package com.project_t48.t8.adapterFragment;

import static com.project_t48.t8.model.modelCommonWs.getUserService;

import android.content.Context;
import android.graphics.Color;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.fonctionDate;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelUserWs;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class adapterFragmentPreCallView extends RecyclerView.ViewHolder {

    private final TextView date_creator,
            date_friend;
    private final WebView viewCreator, viewFriend;
    private final ConstraintLayout layout_creator;
    private final ConstraintLayout layout_friend;
    private final Context context;
    private final ImageView image_message_creator, image_message_friend;
    private final LinearLayout messageCreator;

    public adapterFragmentPreCallView(@NonNull final View itemView, Context context) {
        super(itemView);
        viewCreator = itemView.findViewById(R.id.view_creator);
        date_creator = itemView.findViewById(R.id.txtInfo_creator);
        image_message_creator = itemView.findViewById(R.id.image_message_creator);
        messageCreator = itemView.findViewById(R.id.constraintLayout_creator);
        viewFriend = itemView.findViewById(R.id.view_friend);
        date_friend = itemView.findViewById(R.id.txtInfo_friend);
        image_message_friend = itemView.findViewById(R.id.image_message_friend);
        layout_creator = itemView.findViewById(R.id.layout_creator);
        layout_friend = itemView.findViewById(R.id.layout_friend);
        this.context = context;
    }

    public void createView(@Nullable modelMessageGroup item, @Nullable modelMessageGroup oldItem, int position) {
        if (item != null) {
            fonctionUserPreferences.ApplyThemeForView(messageCreator, fonctionUserPreferences.getColorTheme());

            // l'auteur peut être encore inconnu : la ligne s'affiche sans son nom, le profil est demandé au passage
            final modelUserWs modelForUser = getUserService(item.getIdUser());
            final fonctionDate dates = new fonctionDate(context);
            String date = dates.displayTimeString(item.getDate());
            String heures = new SimpleDateFormat("HH.mm.ss", Locale.getDefault()).format(new Date(item.getDate()));
            final boolean hideAvatar = adapterFragmentRules.sameAuthorSameDay(dates, date, item, oldItem);
            if (fonctionUserPreferences.getIdUserCurrent().equals(item.getIdUser())) {
                layout_friend.setVisibility(View.GONE);
                layout_creator.setVisibility(View.VISIBLE);
                fonctionUserPreferences.ApplyThemeForView(layout_creator, -1);
                if (item.isPlayAnimation()) {
                    item.setPlayAnimation(false);
                    layout_creator.setAnimation(AnimationUtils.loadAnimation(context, R.anim.enter_by_right));
                    image_message_creator.setAnimation(AnimationUtils.loadAnimation(context, R.anim.appearance));
                }
                viewCreator.setWebViewClient(new WebViewClient());
                viewCreator.setBackgroundColor(Color.TRANSPARENT);
                viewCreator.loadUrl("file:///android_asset/presCallAnim.html");

                // on appelle la fonction date
                date_creator.setText("à " + heures);
                adapterFragmentRules.showAvatar(image_message_creator, item.getIdUser(), hideAvatar, View.INVISIBLE);
            } else {
                layout_friend.setVisibility(View.VISIBLE);
                if (item.isPlayAnimation()) {
                    item.setPlayAnimation(false);
                    layout_friend.setAnimation(AnimationUtils.loadAnimation(context, R.anim.enter_by_left));
                    image_message_friend.setAnimation(AnimationUtils.loadAnimation(context, R.anim.appearance));
                }
                layout_creator.setVisibility(View.GONE);
                viewFriend.setWebViewClient(new WebViewClient());
                viewFriend.loadUrl("file:///android_asset/presCallAnim.html");
                viewFriend.setBackgroundColor(Color.TRANSPARENT);
                date_friend.setText("à " + heures + " par  " + (modelForUser != null ? modelForUser.getName() : "…"));
                adapterFragmentRules.showAvatar(image_message_friend, item.getIdUser(), hideAvatar, View.INVISIBLE);
            }
        } else {
            layout_friend.setVisibility(View.GONE);
            layout_creator.setVisibility(View.GONE);
        }

    }
}
