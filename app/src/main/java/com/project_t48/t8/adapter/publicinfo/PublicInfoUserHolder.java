package com.project_t48.t8.adapter.publicinfo;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.databinding.ItemPublicUserBinding;
import com.project_t48.t8.design.ActionButton;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.Views;
import com.project_t48.t8.fonction.fonctionCompilCircleRule;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.model.modelPublicInfo;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelCircle;
import com.projectt48.T6.model.modelUserWs;

/**
 * The « user » page of the sheet: their name, their circle, the number of their messages today, their signature, and
 * the button to report them (removed on one's own sheet).
 */
final class PublicInfoUserHolder extends PublicInfoHolder {

    @NonNull
    private final ItemPublicUserBinding views;
    /**
     * The chat session: the user's circle and their exclusions.
     */
    @NonNull
    private final ChatSession session;

    PublicInfoUserHolder(@NonNull ItemPublicUserBinding views, @NonNull ChatSession session) {
        super(views.getRoot());
        this.views = views;
        this.session = session;
        // v2 (part 4): the card in glass, the circle in a micro-card, « Signaler » in the error colour
        final Look look = Look.of(itemView.getContext());
        views.cardUserPublic.setBackground(look.card(false));
        views.CercleUser.setBackground(look.micro(true));
        views.imageUserCity.setBackground(look.micro(false));
        views.imageUserCity.setClipToOutline(true);
        ActionButton.dress(views.buttonSignalUser, WaveWindow.Kind.DESTRUCTIVE);
    }

    @NonNull
    static PublicInfoUserHolder create(@NonNull ViewGroup parent, @NonNull ChatSession session) {
        return new PublicInfoUserHolder(
                ItemPublicUserBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false), session);
    }

    @Override
    public void bind(@NonNull modelPublicInfo info) {
        final Context context = itemView.getContext();
        final modelUserWs target = info.getUserInfo();

        // a user without a known circle has no circle name
        final modelCircle circle = new fonctionCompilCircleRule(session, target.getIdUser()).getActualCircle();
        final int messagesToday = target.getNbMessageDay();
        views.titleInfoUser.setText(target.getName());
        final String circleLine = context.getString(R.string.info_user_circle, circle != null ? circle.getName() : "—");
        // an account of the 13th circle is tagged, never hidden from its sheet (HiF UNDERGROUND.md §6.3)
        views.CercleUser.setText(session.reports().inLastTier(target.getIdUser())
                ? context.getString(R.string.tag_13_circle_after, circleLine) : circleLine);
        views.nbMessageUser.setText(context.getResources().getQuantityString(R.plurals.info_user_messages_day, messagesToday, messagesToday));
        views.SignatureUser.setText(context.getString(R.string.info_user_signature, target.getSignature()));
        bindCity(context, target.getIdUser());

        // one does not report oneself: the sheet's target is compared with the visitor, and not with itself
        final PublicInfoAccess.Report report = PublicInfoAccess.report(
                target.getIdUser().equals(info.getUserWs().getIdUser()), session.reports().inLastTier(target.getIdUser()));
        if (report == PublicInfoAccess.Report.OWN) {
            disable(views.buttonSignalUser, R.string.report_user_disabled_autor);
            Views.setVisible(views.buttonSignalUser, false);
            return;
        }
        // nobody reports in the 13th circle (HiF UNDERGROUND.md §6.3)
        Views.setVisible(views.buttonSignalUser,
                session.reports().rights(com.project_t48.t8.chat.ChatServers.of(context).idUser()).reports());
        if (report == PublicInfoAccess.Report.ALREADY) {
            disable(views.buttonSignalUser, R.string.report_user_disabled_true_request);
        } else {
            enable(views.buttonSignalUser, R.string.report_user_enable);
            views.buttonSignalUser.setOnClickListener(v -> {
                new fonctionT8Dialog(context, null).actionReport(info);
                // the user is reported: the button can no longer be used again
                disable(views.buttonSignalUser, R.string.report_user_disabled_true_request);
            });
        }
    }

    /**
     * The city the account shares, if it shares one and HiF lets the visitor see it (the same rule as this card), with
     * its mini-map where the HiF serves the zone (HiF CARTE.md §3.1).
     */
    private void bindCity(@NonNull Context context, @Nullable String idTarget) {
        views.textUserCity.setTag(idTarget);
        com.project_t48.t8.map.MiniMap.show(views.imageUserCity, views.textUserCity, null, null);
        if (idTarget == null || !com.project_t48.t8.fonction.InstanceContents.mapOffered(context)) return;
        com.project_t48.t8.map.CityLoader.user(context, idTarget, city -> {
            if (idTarget.equals(views.textUserCity.getTag())) {
                com.project_t48.t8.map.MiniMap.show(views.imageUserCity, views.textUserCity, city,
                        context.getString(R.string.user_city_last));
            }
        });
    }
}
