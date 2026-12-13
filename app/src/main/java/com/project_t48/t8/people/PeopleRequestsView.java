package com.project_t48.t8.people;

import android.app.Activity;
import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.conversation.Conversations;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.fonction.UserAvatarLoader;
import com.project_t48.t8.survey.SurveyViews;
import com.projectt48.T6.enums.enumRequestState;
import com.projectt48.T6.model.modelFollowRequest;
import com.projectt48.T6.model.modelGroupInvitation;

import java.util.List;

/**
 * The requests of follows and the invitations into groups at the top of « Demandes » (HiF SUIVIS-ESPACES.md, owner
 * 2026-12-12), under the requests of conversations: those received with « Accepter » and « Refuser », then those sent
 * with « Annuler », or the day a refused one may be sent again. Hidden when there is none.
 */
public final class PeopleRequestsView implements People.Listener {

    private static final int AVATAR_DP = 40;

    private final LinearLayout container;
    private final Activity activity;

    private PeopleRequestsView(@NonNull LinearLayout container, @NonNull Activity activity) {
        this.container = container;
        this.activity = activity;
    }

    /** Lays the requests in {@code container} and keeps them up to date until {@link #release()}. */
    @NonNull
    public static PeopleRequestsView show(@NonNull LinearLayout container, @NonNull Activity activity) {
        final PeopleRequestsView view = new PeopleRequestsView(container, activity);
        People.listen(view);
        view.lay(People.follows(), People.invitations());
        People.reload(activity);
        return view;
    }

    /** Stops following the requests and hides the section. */
    public void release() {
        People.unlisten(this);
        container.removeAllViews();
        container.setVisibility(View.GONE);
    }

    @Override
    public void changed(@NonNull List<modelFollowRequest> follows, @NonNull List<modelGroupInvitation> invitations) {
        activity.runOnUiThread(() -> lay(follows, invitations));
    }

    private void lay(@NonNull List<modelFollowRequest> follows, @NonNull List<modelGroupInvitation> invitations) {
        container.removeAllViews();
        final String me = fonctionUserPreferences.getIdUserCurrent();
        final long now = System.currentTimeMillis();
        final List<modelGroupInvitation> invited = PeopleLook.invitationsReceived(invitations, me);
        final List<modelFollowRequest> received = PeopleLook.received(follows, me);
        final List<modelGroupInvitation> inviting = PeopleLook.invitationsSent(invitations, me, now);
        final List<modelFollowRequest> sent = PeopleLook.sent(follows, me, now);
        if (!invited.isEmpty() || !received.isEmpty()) {
            title(R.string.people_requests_received);
            for (modelGroupInvitation one : invited) {
                card(one.idFrom(), activity.getString(R.string.people_invitation_received,
                                Conversations.nameOf(one.idFrom()), text(one.groupName())),
                        () -> People.refuseInvitation(activity, one), () -> People.acceptInvitation(activity, one),
                        null);
            }
            for (modelFollowRequest one : received) {
                final String other = PeopleLook.other(one, me);
                card(other, activity.getString(PeopleLook.iFollow(one, me) ? R.string.people_invite_follow_received
                                : R.string.people_ask_follow_received, Conversations.nameOf(other)),
                        () -> People.refuse(activity, one), () -> People.accept(activity, one), null);
            }
        }
        if (!inviting.isEmpty() || !sent.isEmpty()) {
            title(R.string.people_requests_sent);
            for (modelGroupInvitation one : inviting) {
                final String name = Conversations.nameOf(one.idTo());
                final boolean refused = one.state() == enumRequestState.refused;
                card(one.idTo(), refused
                                ? activity.getString(R.string.people_invitation_refused_until, name, text(one.groupName()),
                                SurveyViews.date(one.retryAt()))
                                : activity.getString(R.string.people_invitation_waiting, name, text(one.groupName())),
                        null, null, refused ? null : () -> People.withdrawInvitation(activity, one));
            }
            for (modelFollowRequest one : sent) {
                final String other = PeopleLook.other(one, me);
                final String name = Conversations.nameOf(other);
                final boolean refused = one.state() == enumRequestState.refused;
                final String sentence = refused
                        ? activity.getString(R.string.people_follow_refused_until, name, SurveyViews.date(one.retryAt()))
                        : activity.getString(PeopleLook.iFollow(one, me) ? R.string.people_ask_follow_waiting
                        : R.string.people_invite_follow_waiting, name);
                card(other, sentence, null, null, refused ? null : () -> People.withdraw(activity, one));
            }
        }
        container.setVisibility(container.getChildCount() == 0 ? View.GONE : View.VISIBLE);
    }

    @NonNull
    private static String text(@Nullable String value) {
        return value == null ? "" : value;
    }

    private void title(@StringRes int text) {
        final TextView title = new TextView(container.getContext());
        title.setTextAppearance(R.style.TextAppearance_T8_V2_Action);
        title.setText(text);
        final int gap = gap();
        title.setPadding(gap, gap / 2, gap, gap / 2);
        container.addView(title);
    }

    /**
     * One card: the other account's photo, the sentence, then « Refuser » and « Accepter » for a request received, or
     * « Annuler » for one sent that waits.
     */
    private void card(@Nullable String other, @NonNull String sentence, @Nullable Runnable refuse,
                      @Nullable Runnable accept, @Nullable Runnable withdraw) {
        final Context context = container.getContext();
        final Look look = Look.of(context);
        final int gap = gap();

        final LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(look.card(false));
        card.setPadding(gap, gap, gap, gap);

        final LinearLayout head = new LinearLayout(context);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        final ImageView photo = new ImageView(context);
        photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        Look.round(photo);
        photo.setBackground(look.micro(true));
        final int side = fonctionModificationInterface.convertDpToPx(context, AVATAR_DP);
        head.addView(photo, new LinearLayout.LayoutParams(side, side));
        try {
            UserAvatarLoader.load(T8Context.session().avatars(), photo, T8Context.session().users().peek(other),
                    AVATAR_DP);
        } catch (RuntimeException noSession) {
            // no session: the empty round
        }
        final TextView text = new TextView(context);
        text.setTextAppearance(R.style.TextAppearance_T8_V2_Body);
        text.setTextColor(look.color(R.color.v2_text));
        text.setText(sentence);
        final LinearLayout.LayoutParams words = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        words.setMarginStart(gap);
        head.addView(text, words);
        card.addView(head);

        final LinearLayout buttons = new LinearLayout(context);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.END);
        if (refuse != null) button(buttons, R.string.people_refuse, WaveWindow.Kind.NEUTRAL, refuse);
        if (accept != null) button(buttons, R.string.people_accept, WaveWindow.Kind.MAIN, accept);
        if (withdraw != null) button(buttons, R.string.people_withdraw, WaveWindow.Kind.NEUTRAL, withdraw);
        if (buttons.getChildCount() > 0) {
            final LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            place.topMargin = gap / 2;
            card.addView(buttons, place);
        }
        // a touch on the card: the choices about that person (follow, invite, space)
        if (other != null) card.setOnClickListener(v -> People.actions(activity, other));
        final LinearLayout.LayoutParams cardPlace = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        cardPlace.setMargins(gap, gap / 2, gap, gap / 2);
        container.addView(card, cardPlace);
    }

    private void button(@NonNull LinearLayout row, @StringRes int label, @NonNull WaveWindow.Kind kind,
                        @NonNull Runnable action) {
        final Context context = row.getContext();
        final Look look = Look.of(context);
        final TextView button = new TextView(context);
        button.setTextAppearance(R.style.TextAppearance_T8_V2_Action);
        button.setText(label);
        button.setGravity(Gravity.CENTER);
        button.setBackground(look.pressable(look.action(kind)));
        final int gap = gap();
        button.setPadding(gap, gap / 2, gap, gap / 2);
        button.setMinHeight(context.getResources().getDimensionPixelSize(R.dimen.v2_touch));
        button.setOnClickListener(v -> {
            // one touch: the card goes when the requests are read again
            v.setEnabled(false);
            action.run();
        });
        final LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        place.setMarginStart(gap / 2);
        row.addView(button, place);
    }

    private int gap() {
        return container.getResources().getDimensionPixelSize(R.dimen.v2_space_s);
    }
}
