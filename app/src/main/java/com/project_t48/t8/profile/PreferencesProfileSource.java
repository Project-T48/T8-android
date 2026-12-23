package com.project_t48.t8.profile;

import com.project_t48.t8.client.AppAccount;
import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.CircleRulesText;
import com.project_t48.t8.fonction.fonctionCompilCircleRule;
import com.project_t48.t8.fonction.fonctionUser;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelCircle;
import com.projectt48.T6.model.modelReportedUser;
import com.projectt48.T6.model.modelUserExtra;
import com.projectt48.T6.model.modelUserWs;

/**
 * The profile read where the application keeps it: the preferences, the profile store and the circle rules. Nothing
 * is retained here: each read reflects the state of the moment.
 */
public final class PreferencesProfileSource implements ProfileSource {

    @NonNull
    private final Context context;
    /**
     * The chat session: the signed-in user's profile and reports are read there.
     */
    @NonNull
    private final ChatSession session;

    /**
     * @param context an application context: the source lives as long as the shared screen that holds it
     * @param session the chat session of the process
     */
    public PreferencesProfileSource(@NonNull Context context, @NonNull ChatSession session) {
        this.context = context;
        this.session = session;
    }

    @NonNull
    @Override
    public ProfileAccount readAccount() {
        // the profile and the account information may not have arrived: the screen is displayed empty rather than
        // crashing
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
     * Reads the data of the signed-in user's circle (profile, circles received, reports), which {@link
     * CircleRulesFormatter} then writes. The rights are those HiF computed; as long as it has not returned them,
     * there is nothing to describe.
     */
    @NonNull
    @Override
    public ProfileCircle readCircle() {
        return new ProfileCircle(readRules(), (float) AppAccount.state().points());
    }

    @Nullable
    private CircleRulesFormatter.Input readRules() {
        final String idCurrent = fonctionUserPreferences.getIdUserCurrent();
        final fonctionCompilCircleRule rule = new fonctionCompilCircleRule(session, idCurrent);
        final modelCircle actual = rule.getActualCircle();
        if (!rule.isResolved() || actual == null) return null;

        final modelReportedUser report = session.reports().find(idCurrent);
        // the tier HiF gave, while it lasts
        final CircleRulesText.Tier tier = fonctionUser.checkReportUserActual(context, report, false)
                ? new CircleRulesText.Tier(report.getTier(), report.getTierCount()) : null;

        // HiF's rights: circle held and best item bought up to it, or the starting value
        return new CircleRulesFormatter.Input(actual.getName(), tier,
                rule.infoCircleWs(R.integer.IMAGE, false),
                rule.infoCircleWs(R.integer.VIDEO, false),
                rule.infoCircleWs(R.integer.SON, false),
                new CircleRulesText.Rule(rule.getSizeRule(), rule.getTimeDisplayMessageRule(),
                        rule.getNumberRule(), rule.getNumberUserConversRule()));
    }
}
