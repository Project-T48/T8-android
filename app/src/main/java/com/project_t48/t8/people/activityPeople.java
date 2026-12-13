package com.project_t48.t8.people;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.conversation.Conversations;
import com.project_t48.t8.design.ActionButton;
import com.project_t48.t8.design.Backdrop;
import com.project_t48.t8.design.EdgeField;
import com.project_t48.t8.design.GlassViews;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.StateBanner;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.CallFailureText;
import com.project_t48.t8.fonction.UserAvatarLoader;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.survey.SurveyViews;
import com.projectt48.T6.enums.enumRequestState;
import com.projectt48.T6.model.modelFollowRequest;
import com.projectt48.T6.model.modelGroupInvitation;
import com.projectt48.T6.model.modelPersonFound;

import java.util.ArrayList;
import java.util.List;

/**
 * « Personnes » (HiF SUIVIS-ESPACES.md, owner 2026-12-12): find the accounts of the main server by their name or their
 * identifier, then whom the account follows and who follows it. A touch on a person opens the choices about them
 * (follow, invite to follow, invite into a group, see their space); the card says where the follow stands.
 */
public class activityPeople extends activityBase implements People.Listener {

    private static final int MAX_QUERY = 100;
    private static final int AVATAR_DP = 40;

    private EditText query;
    private ProgressBar progress;
    private StateBanner status;
    private LinearLayout results;
    private LinearLayout followsBox;
    private boolean searching;
    @Nullable
    private String lastQuery;

    @NonNull
    public static Intent intent(@NonNull Context context) {
        return new Intent(context, activityPeople.class);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Backdrop.install(this, this.getWindow().getDecorView(), true);
        setContentView(R.layout.activity_people);
        final Look look = Look.of(this);
        findViewById(R.id.people_title).setBackground(look.micro(true));
        findViewById(R.id.people_card).setBackground(look.card(false));

        query = findViewById(R.id.people_query);
        EdgeField.dress(query);
        query.setFilters(new InputFilter[]{new InputFilter.LengthFilter(MAX_QUERY)});
        query.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_SEARCH) return false;
            search();
            return true;
        });
        final Button go = findViewById(R.id.people_go);
        ActionButton.dress(go, WaveWindow.Kind.MAIN);
        go.setOnClickListener(view -> search());

        progress = findViewById(R.id.people_progress);
        progress.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(look.ambiance().accent()));
        status = findViewById(R.id.people_status);
        results = findViewById(R.id.people_results);
        followsBox = findViewById(R.id.people_follows);

        People.listen(this);
        layFollows(People.follows());
        People.reload(this);
    }

    @Override
    protected void onDestroy() {
        People.unlisten(this);
        super.onDestroy();
    }

    @Override
    public void changed(@NonNull List<modelFollowRequest> follows, @NonNull List<modelGroupInvitation> invitations) {
        runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) return;
            layFollows(follows);
            // the states of the people found follow the change (a request sent from their card)
            if (lastQuery != null && !searching) run(lastQuery);
        });
    }

    private void search() {
        final String text = query.getText() == null ? "" : query.getText().toString().strip();
        if (text.isEmpty()) {
            query.setError(getString(R.string.people_query_empty));
            return;
        }
        if (searching) return;
        hideKeyboard();
        run(text);
    }

    private void run(@NonNull String text) {
        final String me = fonctionUserPreferences.getIdUserCurrent();
        final Context app = getApplicationContext();
        searching = true;
        lastQuery = text;
        progress.setVisibility(View.VISIBLE);
        status.hide();
        t8Call.run(() -> t8Client.get(app).people().search(me, text), new t8Call.onResult<>() {
            @Override
            public void onSuccess(List<modelPersonFound> found) {
                finished();
                if (isFinishing() || isDestroyed()) return;
                android.util.Log.i(PeopleLook.TAG, "recherche « " + text + " » : " + found.size() + " personne(s)");
                showFound(found);
            }

            @Override
            public void onFailure(@Nullable String reason) {
                finished();
                if (isFinishing() || isDestroyed()) return;
                android.util.Log.w(PeopleLook.TAG, "recherche « " + text + " » impossible : " + reason);
                results.removeAllViews();
                status.show(StateBanner.Kind.ERROR, CallFailureText.of(getResources(), reason, null));
            }

            private void finished() {
                searching = false;
                progress.setVisibility(View.GONE);
            }
        });
    }

    private void showFound(@NonNull List<modelPersonFound> found) {
        results.removeAllViews();
        if (found.isEmpty()) {
            status.show(StateBanner.Kind.EMPTY, getString(R.string.people_empty));
            return;
        }
        final String me = fonctionUserPreferences.getIdUserCurrent();
        final long now = System.currentTimeMillis();
        // the names and photos of the people found, for the choices and the requests
        final List<String> ids = new ArrayList<>();
        for (modelPersonFound one : found) ids.add(one.idUser());
        try {
            T8Context.session().users().request(ids);
        } catch (RuntimeException noSession) {
            // no session: the names come from the search itself
        }
        for (modelPersonFound one : found) {
            final List<String> lines = new ArrayList<>();
            if (me != null && me.equals(one.idUser())) {
                lines.add(getString(R.string.people_it_is_you));
            } else {
                final String following = followLine(PeopleLook.stepOf(one.iFollow(), me, now), true, one.iFollow());
                final String follower = followLine(PeopleLook.stepOf(one.followsMe(), me, now), false, one.followsMe());
                if (following != null) lines.add(following);
                if (follower != null) lines.add(follower);
            }
            results.addView(card(one.idUser(), one.name(), one.signature(), lines,
                            me == null || !me.equals(one.idUser())),
                    GlassViews.wide(this, R.dimen.v2_space_s));
        }
    }

    /** Where one direction of a follow stands, in a line; {@code null} when there is nothing to say. */
    @Nullable
    private String followLine(@NonNull PeopleLook.Step step, boolean following, @Nullable modelFollowRequest row) {
        return switch (step) {
            case ASK -> null;
            case WAITING -> getString(following ? R.string.people_line_asked : R.string.people_line_invited);
            case ANSWER -> getString(following ? R.string.people_line_invites_you : R.string.people_line_asks_you);
            case DONE -> getString(following ? R.string.people_line_following : R.string.people_line_follows_you);
            case WAIT_RETRY -> getString(R.string.people_wait_retry_short, SurveyViews.date(row == null ? 0 : row.retryAt()));
        };
    }

    /** Whom the account follows and who follows it, the follows accepted. */
    private void layFollows(@NonNull List<modelFollowRequest> rows) {
        followsBox.removeAllViews();
        final String me = fonctionUserPreferences.getIdUserCurrent();
        if (me == null) return;
        final List<modelFollowRequest> following = new ArrayList<>();
        final List<modelFollowRequest> followers = new ArrayList<>();
        for (modelFollowRequest row : rows) {
            if (row.state() != enumRequestState.accepted) continue;
            if (me.equals(row.idFollower())) following.add(row);
            else if (me.equals(row.idFollowed())) followers.add(row);
        }
        section(getString(R.string.people_following_title, following.size()), getString(R.string.people_following_none),
                following, me, true);
        section(getString(R.string.people_followers_title, followers.size()), getString(R.string.people_followers_none),
                followers, me, false);
    }

    private void section(@NonNull String title, @NonNull String none, @NonNull List<modelFollowRequest> rows,
                         @NonNull String me, boolean following) {
        followsBox.addView(GlassViews.heading(this, title), GlassViews.fitted(this, R.dimen.v2_space_l));
        if (rows.isEmpty()) {
            followsBox.addView(GlassViews.text(this, R.style.TextAppearance_T8_V2_Small, none),
                    GlassViews.wide(this, R.dimen.v2_space_s));
            return;
        }
        for (modelFollowRequest row : rows) {
            final String other = PeopleLook.other(row, me);
            final LinearLayout card = card(other, Conversations.nameOf(other), null, List.of(), true);
            final Button end = GlassViews.action(this, following ? R.string.people_unfollow
                    : R.string.people_remove_follower, WaveWindow.Kind.NEUTRAL);
            end.setOnClickListener(v -> People.end(this, row));
            card.addView(end, GlassViews.wide(this, R.dimen.v2_space_s));
            followsBox.addView(card, GlassViews.wide(this, R.dimen.v2_space_s));
        }
    }

    /** One person: the photo and the name, the signature, the lines of state; a touch opens the choices. */
    @NonNull
    private LinearLayout card(@Nullable String idUser, @Nullable String name, @Nullable String signature,
                              @NonNull List<String> lines, boolean actions) {
        final LinearLayout card = GlassViews.card(this, actions && idUser != null);
        final LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        final Look look = Look.of(this);
        final ImageView photo = new ImageView(this);
        photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        Look.round(photo);
        photo.setBackground(look.micro(true));
        final int side = fonctionModificationInterface.convertDpToPx(this, AVATAR_DP);
        head.addView(photo, new LinearLayout.LayoutParams(side, side));
        try {
            UserAvatarLoader.load(T8Context.session().avatars(), photo, T8Context.session().users().peek(idUser),
                    AVATAR_DP);
        } catch (RuntimeException noSession) {
            // no session: the empty round
        }
        final TextView title = GlassViews.text(this, R.style.TextAppearance_T8_V2_Action,
                TextUtils.isEmpty(name) ? (idUser == null ? "" : idUser) : name);
        final LinearLayout.LayoutParams words = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        words.setMarginStart(getResources().getDimensionPixelSize(R.dimen.v2_space_s));
        head.addView(title, words);
        card.addView(head);
        if (!TextUtils.isEmpty(signature)) {
            final TextView words2 = GlassViews.text(this, R.style.TextAppearance_T8_V2_Body, signature);
            words2.setMaxLines(2);
            words2.setEllipsize(TextUtils.TruncateAt.END);
            card.addView(words2, GlassViews.wide(this, R.dimen.v2_space_xs));
        }
        for (String line : lines) {
            card.addView(GlassViews.text(this, R.style.TextAppearance_T8_V2_Small, line),
                    GlassViews.wide(this, R.dimen.v2_space_xs));
        }
        if (actions && idUser != null) card.setOnClickListener(v -> People.actions(this, idUser));
        return card;
    }

    private void hideKeyboard() {
        final InputMethodManager keyboard = getSystemService(InputMethodManager.class);
        if (keyboard != null) keyboard.hideSoftInputFromWindow(query.getWindowToken(), 0);
    }
}
