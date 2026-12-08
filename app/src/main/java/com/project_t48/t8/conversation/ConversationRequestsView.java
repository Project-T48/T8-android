package com.project_t48.t8.conversation;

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
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.UserAvatarLoader;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.survey.SurveyViews;
import com.projectt48.T6.enums.enumConversationState;
import com.projectt48.T6.model.modelConversationRequest;

import java.util.List;

/**
 * The requests of conversations at the top of « Demandes » (owner, 2026-12-08: « Groupes › Demandes »): those received
 * with « Accepter » and « Refuser », then those sent with « Annuler », or the day a refused one may be asked again.
 * Hidden when there is none.
 */
public final class ConversationRequestsView implements Conversations.Listener {

    private static final int AVATAR_DP = 40;

    private final LinearLayout container;
    private final Activity activity;

    private ConversationRequestsView(@NonNull LinearLayout container, @NonNull Activity activity) {
        this.container = container;
        this.activity = activity;
    }

    /** Lays the requests in {@code container} and keeps them up to date until {@link #release()}. */
    @NonNull
    public static ConversationRequestsView show(@NonNull LinearLayout container, @NonNull Activity activity) {
        final ConversationRequestsView view = new ConversationRequestsView(container, activity);
        Conversations.listen(view);
        view.lay(Conversations.requests());
        Conversations.reload(activity);
        return view;
    }

    /** Stops following the requests and hides the section. */
    public void release() {
        Conversations.unlisten(this);
        container.removeAllViews();
        container.setVisibility(View.GONE);
    }

    @Override
    public void changed(@NonNull List<modelConversationRequest> requests) {
        activity.runOnUiThread(() -> lay(requests));
    }

    private void lay(@NonNull List<modelConversationRequest> requests) {
        container.removeAllViews();
        final String me = fonctionUserPreferences.getIdUserCurrent();
        final List<modelConversationRequest> received = ConversationLook.received(requests, me);
        final List<modelConversationRequest> sent = ConversationLook.sent(requests, me);
        if (!received.isEmpty()) {
            title(R.string.conversation_requests_received);
            for (modelConversationRequest one : received) row(one, me, true);
        }
        if (!sent.isEmpty()) {
            title(R.string.conversation_requests_sent);
            for (modelConversationRequest one : sent) row(one, me, false);
        }
        container.setVisibility(received.isEmpty() && sent.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void title(@StringRes int text) {
        final TextView title = new TextView(container.getContext());
        title.setTextAppearance(R.style.TextAppearance_T8_V2_Action);
        title.setText(text);
        final int gap = gap();
        title.setPadding(gap, gap / 2, gap, gap / 2);
        container.addView(title);
    }

    private void row(@NonNull modelConversationRequest request, @Nullable String me, boolean received) {
        final Context context = container.getContext();
        final Look look = Look.of(context);
        final int gap = gap();
        final String other = ConversationLook.other(request, me);
        final String name = Conversations.nameOf(other);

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
        text.setText(sentence(context, request, name, received));
        final LinearLayout.LayoutParams words = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        words.setMarginStart(gap);
        head.addView(text, words);
        card.addView(head);

        final LinearLayout buttons = new LinearLayout(context);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.END);
        if (received) {
            button(buttons, R.string.conversation_refuse, WaveWindow.Kind.NEUTRAL, () -> Conversations.refuse(activity, request));
            button(buttons, R.string.conversation_accept, WaveWindow.Kind.MAIN, () -> Conversations.accept(activity, request));
        } else if (request.state() == enumConversationState.pending) {
            button(buttons, R.string.conversation_withdraw, WaveWindow.Kind.NEUTRAL,
                    () -> Conversations.withdraw(activity, request));
        }
        if (buttons.getChildCount() > 0) {
            final LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            place.topMargin = gap / 2;
            card.addView(buttons, place);
        }
        final LinearLayout.LayoutParams cardPlace = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        cardPlace.setMargins(gap, gap / 2, gap, gap / 2);
        container.addView(card, cardPlace);
    }

    @NonNull
    static String sentence(@NonNull Context context, @NonNull modelConversationRequest request, @NonNull String name,
                           boolean received) {
        if (received) return context.getString(R.string.conversation_request_received, name);
        if (request.state() == enumConversationState.refused) {
            return context.getString(R.string.conversation_request_refused, name, SurveyViews.date(request.retryAt()));
        }
        return context.getString(R.string.conversation_request_waiting, name);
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
            // one touch: the row goes when the requests are read again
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
