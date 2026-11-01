package com.project_t48.t8.profile;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.CircleRulesText;
import com.project_t48.t8.fonction.fonctionCompilCircleRule;
import com.project_t48.t8.fonction.fonctionFindCircleRuleCurrent;
import com.project_t48.t8.fonction.fonctionFindCircleRuleLegacy;
import com.project_t48.t8.fonction.fonctionUser;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelCircle;
import com.projectt48.T6.model.modelReportedUser;
import com.projectt48.T6.model.modelUserExtra;
import com.projectt48.T6.model.modelUserWs;

/**
 * Le profil lu là où l'application le garde : les préférences, le magasin des profils et les règles des
 * cercles. Rien ici n'est retenu : chaque lecture reflète l'état du moment.
 */
public final class PreferencesProfileSource implements ProfileSource {

    @NonNull
    private final Context context;
    /**
     * La session de chat : le profil et les signalements de l'utilisateur connecté s'y lisent.
     */
    @NonNull
    private final ChatSession session;

    /**
     * @param context un contexte d'application : la source vit autant que l'écran partagé qui la tient
     * @param session la session de chat du processus
     */
    public PreferencesProfileSource(@NonNull Context context, @NonNull ChatSession session) {
        this.context = context;
        this.session = session;
    }

    @NonNull
    @Override
    public ProfileAccount readAccount() {
        // le profil et les infos du compte peuvent ne pas être arrivés : l'écran s'affiche vide plutôt que de planter
        final String idCurrent = fonctionUserPreferences.getIdUserCurrent();
        final modelUserWs user = session.users().await(idCurrent);
        final modelUserExtra extra = fonctionUserPreferences.getUsersExtra(idCurrent);
        return new ProfileAccount(idCurrent,
                user != null && user.getName() != null ? user.getName() : "",
                user != null && user.getSignature() != null ? user.getSignature() : "",
                extra != null && extra.getEmail() != null ? extra.getEmail() : "",
                extra != null && extra.isRead13Circle(),
                extra != null ? extra.getDateNaissance() : null,
                extra != null ? extra.getDateInscription() : null);
    }

    /**
     * Relève les données du cercle de l'utilisateur connecté (profil, cercles reçus, signalements), que
     * {@link CircleRulesFormatter} écrit ensuite. Sans profil ni cercles reçus il n'y a rien à décrire,
     * et les règles courante et ancienne lèvent une exception sans cercle courant.
     */
    @NonNull
    @Override
    public ProfileCircle readCircle() {
        return new ProfileCircle(readRules(), fonctionUserPreferences.getPoints());
    }

    @Nullable
    private CircleRulesFormatter.Input readRules() {
        final String idCurrent = fonctionUserPreferences.getIdUserCurrent();
        final fonctionCompilCircleRule rule = new fonctionCompilCircleRule(session, idCurrent, null);
        final modelCircle actual = rule.getActualCircle();
        if (!rule.isResolved() || actual == null) return null;

        final modelReportedUser report = session.reports().find(idCurrent);
        final int reports = fonctionUser.checkReportUserActual(context, report, false) ? Math.round(report.getNumberReport()) : 0;

        final fonctionFindCircleRuleCurrent circleRuleCurrent = new fonctionFindCircleRuleCurrent(session, idCurrent);
        final fonctionFindCircleRuleLegacy circleRuleLegacy = new fonctionFindCircleRuleLegacy(session, idCurrent);

        // les droits d'envoi sont ceux du cercle courant ; la règle courante et l'ancienne n'en diffèrent
        // que par leurs valeurs
        return new CircleRulesFormatter.Input(actual.getName(), reports,
                rule.infoCircleWs(R.integer.IMAGE, false),
                rule.infoCircleWs(R.integer.VIDEO, false),
                rule.infoCircleWs(R.integer.SON, false),
                new CircleRulesText.Rule(circleRuleCurrent.getSizeRule(), circleRuleCurrent.getTimeDisplayMessageRule(),
                        circleRuleCurrent.getNumberRule(), circleRuleCurrent.getNumberUserConversRule()),
                new CircleRulesText.Rule(circleRuleLegacy.getSizeRule(), circleRuleLegacy.getTimeDisplayMessageRule(),
                        circleRuleLegacy.getNumberRule(), circleRuleLegacy.getNumberUserConversRule()));
    }
}
