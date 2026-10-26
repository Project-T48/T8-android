package com.project_t48.t8.adapter.publicinfo;

import static com.project_t48.t8.model.modelCommonWs.isUserReported24h;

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
import com.projectt48.T6.model.modelCircle;
import com.projectt48.T6.model.modelUserWs;

/**
 * La page « utilisateur » de la fiche : son nom, son cercle, le nombre de ses messages du jour, sa signature,
 * et le bouton pour le signaler (retiré sur sa propre fiche).
 */
public final class PublicInfoUserHolder extends PublicInfoHolder {

    @NonNull
    private final ItemPublicUserBinding views;

    public PublicInfoUserHolder(@NonNull ItemPublicUserBinding views) {
        super(views.getRoot());
        this.views = views;
    }

    @NonNull
    public static PublicInfoUserHolder create(@NonNull ViewGroup parent) {
        return new PublicInfoUserHolder(
                ItemPublicUserBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void bind(@NonNull modelPublicInfo info) {
        final Context context = itemView.getContext();
        final modelUserWs target = info.getUserInfo();

        // un utilisateur sans cercle connu n'a pas de nom de cercle
        final modelCircle circle = new fonctionCompilCircleRule(target.getIdUser(), null).getActualCircle();
        final int messagesToday = target.getNbMessageDay();
        views.titleInfoUser.setText(target.getName());
        views.CercleUser.setText(context.getString(R.string.info_user_circle, circle != null ? circle.getName() : "—"));
        views.nbMessageUser.setText(context.getResources().getQuantityString(R.plurals.info_user_messages_day, messagesToday, messagesToday));
        views.SignatureUser.setText(context.getString(R.string.info_user_signature, target.getSignature()));

        // on ne se signale pas soi-même : la cible de la fiche est comparée au visiteur, et non à elle-même
        final PublicInfoAccess.Report report = PublicInfoAccess.report(
                target.getIdUser().equals(info.getUserWs().getIdUser()), isUserReported24h(target.getIdUser()));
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
