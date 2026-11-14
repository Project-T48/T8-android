package com.project_t48.t8.adapter.publicinfo;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;

import com.project_t48.t8.R;
import com.project_t48.t8.databinding.ItemPublicUserBinding;
import com.project_t48.t8.fonction.Views;
import com.project_t48.t8.fonction.fonctionCompilCircleRule;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.model.modelPublicInfo;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelCircle;
import com.projectt48.T6.model.modelUserWs;

/**
 * La page « utilisateur » de la fiche : son nom, son cercle, le nombre de ses messages du jour, sa signature,
 * et le bouton pour le signaler (retiré sur sa propre fiche).
 */
final class PublicInfoUserHolder extends PublicInfoHolder {

    @NonNull
    private final ItemPublicUserBinding views;
    /**
     * La session de chat : le cercle de l'utilisateur et ses expulsions.
     */
    @NonNull
    private final ChatSession session;

    PublicInfoUserHolder(@NonNull ItemPublicUserBinding views, @NonNull ChatSession session) {
        super(views.getRoot());
        this.views = views;
        this.session = session;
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

        // un utilisateur sans cercle connu n'a pas de nom de cercle
        final modelCircle circle = new fonctionCompilCircleRule(session, target.getIdUser()).getActualCircle();
        final int messagesToday = target.getNbMessageDay();
        views.titleInfoUser.setText(target.getName());
        final String circleLine = context.getString(R.string.info_user_circle, circle != null ? circle.getName() : "—");
        // a banished account is tagged, never hidden from its sheet (HiF APRES-TESTS.md §11)
        views.CercleUser.setText(session.reports().isSuspended(target.getIdUser())
                ? context.getString(R.string.tag_13_circle_after, circleLine) : circleLine);
        views.nbMessageUser.setText(context.getResources().getQuantityString(R.plurals.info_user_messages_day, messagesToday, messagesToday));
        views.SignatureUser.setText(context.getString(R.string.info_user_signature, target.getSignature()));

        // on ne se signale pas soi-même : la cible de la fiche est comparée au visiteur, et non à elle-même
        final PublicInfoAccess.Report report = PublicInfoAccess.report(
                target.getIdUser().equals(info.getUserWs().getIdUser()), session.reports().isSuspended(target.getIdUser()));
        if (report == PublicInfoAccess.Report.OWN) {
            disable(views.buttonSignalUser, R.string.report_user_disabled_autor);
            Views.setVisible(views.buttonSignalUser, false);
            return;
        }
        Views.setVisible(views.buttonSignalUser, true);
        if (report == PublicInfoAccess.Report.ALREADY) {
            disable(views.buttonSignalUser, R.string.report_user_disabled_true_request);
        } else {
            enable(views.buttonSignalUser, R.string.report_user_enable);
            views.buttonSignalUser.setOnClickListener(v -> {
                new fonctionT8Dialog(context, null).actionReport(info);
                // l'utilisateur est signalé : le bouton ne peut plus resservir
                disable(views.buttonSignalUser, R.string.report_user_disabled_true_request);
            });
        }
    }
}
