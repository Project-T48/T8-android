package com.project_t48.t8.event;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.google.android.material.snackbar.Snackbar;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.design.Backdrop;
import com.project_t48.t8.design.GlassViews;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.CallFailureText;
import com.project_t48.t8.fonction.InstanceContents;
import com.project_t48.t8.fonction.UserAvatarLoader;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.map.MapPoint;
import com.project_t48.t8.map.MapRules;
import com.project_t48.t8.map.MiniMap;
import com.project_t48.t8.map.activityMap;
import com.project_t48.t8.survey.SurveyViews;
import com.project_t48.t8.survey.activitySurvey;
import com.projectt48.T6.enums.enumEventPrivate;
import com.projectt48.T6.enums.enumEventRegistration;
import com.projectt48.T6.model.modelEventArrival;
import com.projectt48.T6.model.modelGroupEvent;
import com.projectt48.T6.model.modelSurvey;
import com.projectt48.T6.model.modelUserWs;
import com.projectt48.T7.api.events;
import com.projectt48.T7.records.result;

import java.util.List;

/**
 * One event (HiF CARTE.md §4): when, where (the place, or its zone when it is hidden from this reader), the
 * registration of this account, and on the spot the private content of the organiser. The organiser answers the
 * requests here: accept, refuse, take back.
 *
 * <p>v2 (HiF INTERFACE-V2-PARTIES.md, part 7; owner, 2026-12-01: « Cartes par section », « Comme les Demandes »): on
 * the page of the web, the title in a pill, then one glass card per section under the pill of its name: Quand et où
 * (its phase, its dates, its place or zone, the mini-map of the place when this account receives it), Description,
 * Inscriptions (the organiser's rows as the requests of a group: round avatar, name, « Accepter » main, « Refuser » or
 * « Retirer » destructive, a check for who arrived), Sur place (the QR on white); « Supprimer » destructive below.
 */
public class activityEvent extends activityBase {

    private static final String EXTRA_EVENT = "event";
    private static final String EXTRA_GROUP_CREATOR = "idGroupCreator";
    private static final Gson GSON = new Gson();
    /** The side of the QR on the screen. */
    private static final int QR_DP = 240;
    /** The side of an avatar in a row of registrants, as the requests of a group. */
    private static final int AVATAR_DP = 48;
    /** The height of the mini-map of the place, as the cities'. */
    private static final int MINI_MAP_DP = 140;

    private modelGroupEvent event;
    private String idGroupCreator;
    private LinearLayout content;
    private TextView title;
    /** The private content received on the spot, shown until the screen closes. */
    private modelEventArrival arrival;

    private final ActivityResultLauncher<String> locationPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) sendArrival();
                else snack(getString(R.string.event_location_denied));
            });

    /** The screen of an event just read, with the creator of its group (who may delete it too). */
    @NonNull
    public static Intent intent(@NonNull Context context, @NonNull String eventJson, @Nullable String idGroupCreator) {
        return com.project_t48.t8.chat.ChatServers.tag(new Intent(context, activityEvent.class).putExtra(EXTRA_EVENT, eventJson)
                .putExtra(EXTRA_GROUP_CREATOR, idGroupCreator), context);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            event = GSON.fromJson(getIntent().getStringExtra(EXTRA_EVENT), modelGroupEvent.class);
        } catch (JsonParseException unreadable) {
            event = null;
        }
        if (event == null) {
            finish();
            return;
        }
        idGroupCreator = getIntent().getStringExtra(EXTRA_GROUP_CREATOR);
        Backdrop.install(this,this.getWindow().getDecorView(), false);
        setContentView(R.layout.activity_event);
        title = findViewById(R.id.event_title);
        title.setBackground(Look.of(this).micro(true));
        content = findViewById(R.id.event_content);
        show();
    }

    private void show() {
        content.removeAllViews();
        final long now = System.currentTimeMillis();
        final String idUser = server().idUser();
        final boolean organiser = event.getIdAuthor().equals(idUser);
        title.setText(event.getTitle());

        final LinearLayout when = section(R.string.event_section_when);
        final com.google.android.material.chip.ChipGroup phase = GlassViews.chips(this,
                List.of(getString(EventRules.phaseChip(EventRules.phase(event, now)))));
        if (phase != null) when.addView(phase);
        when.addView(text(R.style.TextAppearance_T8_V2_Body, getString(R.string.event_when,
                SurveyViews.date(event.getStartsAt()), SurveyViews.date(event.getEndsAt())), false),
                GlassViews.wide(this, R.dimen.v2_space_s));
        when.addView(text(R.style.TextAppearance_T8_V2_Small, EventTexts.place(getResources(), event), true),
                GlassViews.wide(this, R.dimen.v2_space_xs));
        if (event.isPlaceShown() && MapRules.onEarth(event.getLatitude(), event.getLongitude())
                && InstanceContents.mapOffered(this)) {
            placeOnMap(when);
        }

        if (!event.getDescription().isEmpty()) {
            section(R.string.event_section_description).addView(text(R.style.TextAppearance_T8_V2_Body,
                    event.getDescription(), false));
        }

        final LinearLayout registrations = section(R.string.event_registrations_label);
        registrations.addView(text(R.style.TextAppearance_T8_V2_Body, EventTexts.counts(getResources(), event), false));
        if (organiser) organiserSection(registrations, now);
        else registrationSection(registrations, idUser, now);
        arrivalSection(now);

        // its organiser or the creator of its group deletes it (owner, 2026-11-14)
        if (EventRules.mayDelete(idUser, event.getIdAuthor(), idGroupCreator)) {
            final Button delete = GlassViews.action(this, R.string.event_delete, WaveWindow.Kind.DESTRUCTIVE);
            delete.setOnClickListener(v -> confirmDelete());
            content.addView(delete, GlassViews.wide(this, R.dimen.v2_space_xl));
        }
    }

    /** A section: the pill of its name, then its glass card, whose column is returned. */
    @NonNull
    private LinearLayout section(@StringRes int name) {
        content.addView(GlassViews.heading(this, getString(name)), GlassViews.fitted(this, R.dimen.v2_space_l));
        final LinearLayout card = GlassViews.card(this, false);
        content.addView(card, GlassViews.wide(this, R.dimen.v2_space_s));
        return card;
    }

    /** A text of the page, in its v2 style; {@code secondary} for the lines that complete another. */
    @NonNull
    private TextView text(int appearance, @NonNull CharSequence value, boolean secondary) {
        final TextView view = GlassViews.text(this, appearance, value);
        view.setTextColor(Look.of(this).color(secondary ? R.color.v2_text_secondary : R.color.v2_text));
        return view;
    }

    /** The mini-map of the place, which opens the big map, and « Voir sur la carte ». */
    private void placeOnMap(@NonNull LinearLayout card) {
        final Look look = Look.of(this);
        final ImageView mini = new ImageView(this);
        mini.setScaleType(ImageView.ScaleType.CENTER_CROP);
        mini.setContentDescription(getString(R.string.event_place_map_description));
        mini.setBackground(look.micro(false));
        mini.setClipToOutline(true);
        mini.setOnClickListener(v -> openMap());
        card.addView(mini, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                Math.round(MINI_MAP_DP * getResources().getDisplayMetrics().density)));
        ((LinearLayout.LayoutParams) mini.getLayoutParams()).topMargin =
                getResources().getDimensionPixelSize(R.dimen.v2_space_s);
        MiniMap.showPlace(mini, event.getLatitude(), event.getLongitude());
        final Button onMap = GlassViews.action(this, R.string.map_show, WaveWindow.Kind.NEUTRAL);
        onMap.setOnClickListener(v -> openMap());
        card.addView(onMap, GlassViews.wide(this, R.dimen.v2_space_s));
    }

    private void openMap() {
        startActivity(activityMap.intent(this, event.getTitle(), List.of(new MapPoint(event.getLatitude(),
                event.getLongitude(), event.getTitle(), SurveyViews.date(event.getStartsAt()))), 0, 0, 0));
    }

    // ------------------------------------------------------------------ the member's registration

    private void registrationSection(@NonNull LinearLayout card, @Nullable String idUser, long now) {
        final int state = EventRules.stateOf(event);
        if (state != 0) card.addView(text(R.style.TextAppearance_T8_V2_Small, getString(state), true),
                GlassViews.wide(this, R.dimen.v2_space_xs));
        if (EventRules.canRequest(event, idUser, now)) {
            card.addView(text(R.style.TextAppearance_T8_V2_Small, getString(R.string.event_request_help), true),
                    GlassViews.wide(this, R.dimen.v2_space_s));
            final Button request = GlassViews.action(this, R.string.event_request, WaveWindow.Kind.MAIN);
            request.setOnClickListener(v -> act((client, me) -> client.events().request(me, event.getIdEvent()),
                    R.string.event_request_sent));
            card.addView(request, GlassViews.wide(this, R.dimen.v2_space_m));
        } else if (EventRules.canWithdraw(event, now)) {
            final Button withdraw = GlassViews.action(this, R.string.event_withdraw, WaveWindow.Kind.DESTRUCTIVE);
            // final, like leaving a group (owner, 2026-11-15): said before, as for a group
            withdraw.setOnClickListener(v -> {
                final WaveWindow window = WaveWindow.create(this).message(R.string.event_withdraw_confirm);
                window.action(R.string.event_withdraw, WaveWindow.Kind.DESTRUCTIVE, dialog -> {
                    dialog.dismiss();
                    act((client, me) -> client.events().withdraw(me, event.getIdEvent()), R.string.event_withdrawn);
                });
                window.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
                window.show("événement : se retirer");
            });
            card.addView(withdraw, GlassViews.wide(this, R.dimen.v2_space_m));
        }
    }

    // ------------------------------------------------------------------ the organiser's answers

    private void organiserSection(@NonNull LinearLayout card, long now) {
        final boolean open = !event.isPast(now);
        if (!event.getRequested().isEmpty()) {
            card.addView(text(R.style.TextAppearance_T8_V2_Label, getString(R.string.event_requests_label), true),
                    GlassViews.wide(this, R.dimen.v2_space_m));
            for (String idMember : event.getRequested()) {
                memberRow(card, idMember, false, open ? R.string.event_refuse : 0, events.decision.refuse,
                        open ? R.string.event_accept : 0, events.decision.accept);
            }
        } else if (open) {
            card.addView(text(R.style.TextAppearance_T8_V2_Small, getString(R.string.event_requests_none), true),
                    GlassViews.wide(this, R.dimen.v2_space_s));
        }
        if (!event.getAccepted().isEmpty()) {
            card.addView(text(R.style.TextAppearance_T8_V2_Label, getString(R.string.event_accepted_label), true),
                    GlassViews.wide(this, R.dimen.v2_space_m));
            for (String idMember : event.getAccepted()) {
                memberRow(card, idMember, event.getArrived().contains(idMember), open ? R.string.event_remove : 0,
                        events.decision.remove, 0, null);
            }
        }
    }

    /**
     * A member as a request of a group: the round avatar and the name, a check when they arrived, then the answers as
     * micro-cards at the end (the destructive one first, the main one last).
     */
    private void memberRow(@NonNull LinearLayout card, @NonNull String idMember, boolean arrived,
                           @StringRes int destructive, @Nullable events.decision destructiveDecision,
                           @StringRes int main, @Nullable events.decision mainDecision) {
        final com.project_t48.t8.session.ChatSession session = com.project_t48.t8.chat.ChatServers.session(server());
        final modelUserWs user = session.users().peek(idMember);
        if (user == null || TextUtils.isEmpty(user.getName())) session.users().request(List.of(idMember));

        final LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        final ImageView avatar = new ImageView(this);
        avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        avatar.setImportantForAccessibility(ImageView.IMPORTANT_FOR_ACCESSIBILITY_NO);
        Look.round(avatar);
        final int side = Math.round(AVATAR_DP * getResources().getDisplayMetrics().density);
        row.addView(avatar, new LinearLayout.LayoutParams(side, side));
        UserAvatarLoader.load(session.avatars(), avatar, user, AVATAR_DP);
        final LinearLayout who = new LinearLayout(this);
        who.setOrientation(LinearLayout.VERTICAL);
        who.addView(text(R.style.TextAppearance_T8_V2_Action, user == null || TextUtils.isEmpty(user.getName())
                ? getString(R.string.event_member_unknown) : user.getName(), false));
        if (arrived) {
            // the check and its words: never the colour alone
            who.addView(text(R.style.TextAppearance_T8_V2_Small, "\u2713 " + getString(R.string.event_chip_arrived), true));
        }
        final LinearLayout.LayoutParams rest = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        rest.setMarginStart(getResources().getDimensionPixelSize(R.dimen.v2_space_m));
        row.addView(who, rest);
        card.addView(row, GlassViews.wide(this, R.dimen.v2_space_s));

        if (destructive == 0 && main == 0) return;
        final LinearLayout answers = new LinearLayout(this);
        answers.setOrientation(LinearLayout.HORIZONTAL);
        answers.setGravity(Gravity.END);
        if (destructive != 0 && destructiveDecision != null) {
            answers.addView(decisionButton(idMember, destructive, destructiveDecision, WaveWindow.Kind.DESTRUCTIVE));
        }
        if (main != 0 && mainDecision != null) {
            final Button button = decisionButton(idMember, main, mainDecision, WaveWindow.Kind.MAIN);
            final LinearLayout.LayoutParams after = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            after.setMarginStart(getResources().getDimensionPixelSize(R.dimen.v2_space_s));
            answers.addView(button, after);
        }
        card.addView(answers, GlassViews.wide(this, R.dimen.v2_space_s));
    }

    @NonNull
    private Button decisionButton(@NonNull String idMember, @StringRes int label, @NonNull events.decision decision,
                                  @NonNull WaveWindow.Kind kind) {
        final Button button = GlassViews.action(this, label, kind);
        button.setOnClickListener(v -> act((client, me) -> client.events().decide(me, event.getIdEvent(), idMember,
                decision), 0));
        return button;
    }

    // ------------------------------------------------------------------ the arrival

    private void arrivalSection(long now) {
        if (arrival != null) {
            showArrival(section(R.string.event_arrival_label));
            return;
        }
        if (EventRules.canArrive(event, now)) {
            final LinearLayout card = section(R.string.event_arrival_label);
            card.addView(text(R.style.TextAppearance_T8_V2_Body, getString(event.getPrivateKind() == enumEventPrivate.none
                    ? R.string.event_arrival_help : R.string.event_arrival_help_private), false));
            final Button here = GlassViews.action(this, R.string.event_arrival_here, WaveWindow.Kind.MAIN);
            here.setOnClickListener(v -> arrive());
            card.addView(here, GlassViews.wide(this, R.dimen.v2_space_m));
        } else if (event.getMyState() == enumEventRegistration.accepted && !event.isPast(now)) {
            section(R.string.event_arrival_label).addView(text(R.style.TextAppearance_T8_V2_Body,
                    getString(R.string.event_arrival_later), false));
        }
    }

    private void arrive() {
        if (PreciseLocation.granted(this)) sendArrival();
        else locationPermission.launch(Manifest.permission.ACCESS_FINE_LOCATION);
    }

    /** Sends the precise position, used by HiF for this check only. */
    private void sendArrival() {
        snack(getString(R.string.event_place_waiting));
        PreciseLocation.current(this, location -> {
            if (isFinishing() || isDestroyed()) return;
            if (location == null) {
                snack(getString(R.string.event_place_failed));
                return;
            }
            final double latitude = location.getLatitude();
            final double longitude = location.getLongitude();
            server().callAs((client, me) -> client.events().arrive(me, event.getIdEvent(), latitude, longitude),
                    new t8Call.onResult<>() {
                        @Override
                        public void onSuccess(modelEventArrival received) {
                            if (isFinishing() || isDestroyed()) return;
                            arrival = received;
                            snack(getString(R.string.event_arrival_done));
                            reload();
                        }

                        @Override
                        public void onFailure(@Nullable String reason) {
                            refused(reason);
                        }
                    });
        });
    }

    /** The private content: its QR on white, the content itself, and a button to open it. */
    private void showArrival(@NonNull LinearLayout card) {
        card.addView(text(R.style.TextAppearance_T8_V2_Body, getString(R.string.event_my_arrived), false));
        final String text = ArrivalQr.text(arrival);
        if (text.isEmpty()) return;
        card.addView(text(R.style.TextAppearance_T8_V2_Small, getString(R.string.event_private_received), true),
                GlassViews.wide(this, R.dimen.v2_space_s));
        final ImageView qr = new ImageView(this);
        qr.setContentDescription(getString(R.string.event_private_label));
        final int side = Math.round(QR_DP * getResources().getDisplayMetrics().density);
        qr.setImageBitmap(ArrivalQr.bitmap(text, side));
        // a QR is read black on white whatever the mode: a white micro-card around it
        final GradientDrawable white = new GradientDrawable();
        white.setColor(android.graphics.Color.WHITE);
        white.setCornerRadius(getResources().getDimension(R.dimen.v2_radius_micro));
        qr.setBackground(white);
        final int padding = getResources().getDimensionPixelSize(R.dimen.v2_space_s);
        qr.setPadding(padding, padding, padding, padding);
        final LinearLayout.LayoutParams square = new LinearLayout.LayoutParams(side + 2 * padding, side + 2 * padding);
        square.gravity = Gravity.CENTER_HORIZONTAL;
        square.topMargin = getResources().getDimensionPixelSize(R.dimen.v2_space_m);
        card.addView(qr, square);
        if (arrival.kind() != enumEventPrivate.survey) {
            card.addView(text(R.style.TextAppearance_T8_V2_Body, arrival.value(), false),
                    GlassViews.wide(this, R.dimen.v2_space_m));
        }
        final Button open = GlassViews.action(this, switch (arrival.kind()) {
            case text -> R.string.event_private_copy;
            case url -> R.string.event_private_open_url;
            default -> R.string.event_private_open_survey;
        }, WaveWindow.Kind.MAIN);
        open.setOnClickListener(v -> openPrivate());
        card.addView(open, GlassViews.wide(this, R.dimen.v2_space_m));
    }

    private void openPrivate() {
        switch (arrival.kind()) {
            case text -> {
                final ClipboardManager clipboard = getSystemService(ClipboardManager.class);
                if (clipboard != null) clipboard.setPrimaryClip(ClipData.newPlainText(event.getTitle(), arrival.value()));
                snack(getString(R.string.event_private_copied));
            }
            case url -> {
                // HiF accepts only https addresses (CARTE.md §4.4); checked again before leaving the application
                if (!EventRules.httpsAddress(arrival.value())) return;
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(arrival.value())));
                } catch (ActivityNotFoundException noBrowser) {
                    snack(getString(R.string.event_private_no_browser));
                }
            }
            case survey -> openSurvey(arrival.value());
            default -> {
            }
        }
    }

    /** The survey of the group handed on the spot, read from the group's surveys. */
    private void openSurvey(@NonNull String idSurvey) {
        final String idGroup = event.getIdGroup();
        server().callAs((client, me) -> client.surveys().ofGroup(me, idGroup), new t8Call.onResult<>() {
            @Override
            public void onSuccess(List<modelSurvey> found) {
                if (isFinishing() || isDestroyed()) return;
                for (modelSurvey survey : found) {
                    if (survey.getIdSurvey().equals(idSurvey)) {
                        startActivity(activitySurvey.intent(activityEvent.this, GSON.toJson(survey)));
                        return;
                    }
                }
                snack(getString(R.string.event_private_survey_gone));
            }

            @Override
            public void onFailure(@Nullable String reason) {
                if (isFinishing() || isDestroyed()) return;
                snack(CallFailureText.of(getResources(), reason, null));
            }
        });
    }

    // ------------------------------------------------------------------ calls

    /** A call that changes the event; on success, the event is read again. */
    private void act(@NonNull java.util.function.BiFunction<com.projectt48.T7.api.clientT7, String, result<Boolean>> call,
                     @StringRes int done) {
        // the account's id on the server of the screen, as that server knows it when the call leaves
        server().callAs(call, new t8Call.onResult<>() {
            @Override
            public void onSuccess(Boolean ok) {
                if (isFinishing() || isDestroyed()) return;
                if (done != 0) snack(getString(done));
                reload();
            }

            @Override
            public void onFailure(@Nullable String reason) {
                refused(reason);
            }
        });
    }

    /** Reads the event again (from its group's list) and shows it. */
    private void reload() {
        final String idGroup = event.getIdGroup();
        server().callAs((client, me) -> client.events().ofGroup(me, idGroup), new t8Call.onResult<>() {
            @Override
            public void onSuccess(List<modelGroupEvent> found) {
                if (isFinishing() || isDestroyed()) return;
                for (modelGroupEvent candidate : found) {
                    if (candidate.getIdEvent().equals(event.getIdEvent())) {
                        event = candidate;
                        show();
                        return;
                    }
                }
                finish();
            }

            @Override
            public void onFailure(@Nullable String reason) {
                refused(reason);
            }
        });
    }

    // ------------------------------------------------------------------ deleting

    private void confirmDelete() {
        final WaveWindow window = WaveWindow.create(this).message(R.string.event_delete_confirm);
        window.action(R.string.event_delete, WaveWindow.Kind.DESTRUCTIVE, dialog -> {
            dialog.dismiss();
            delete();
        });
        window.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
        window.show("événement : supprimer");
    }

    private void delete() {
        server().callAs((client, me) -> client.events().delete(me, event.getIdEvent()), new t8Call.onResult<>() {
            @Override
            public void onSuccess(Boolean deleted) {
                if (isFinishing() || isDestroyed()) return;
                finish();
            }

            @Override
            public void onFailure(@Nullable String reason) {
                refused(reason);
            }
        });
    }

    private void refused(@Nullable String reason) {
        if (isFinishing() || isDestroyed()) return;
        final int refusal = EventRules.refusalOf(reason);
        snack(refusal != 0 ? getString(refusal) : CallFailureText.of(getResources(), reason, null));
    }

    private void snack(@NonNull String message) {
        fonctionSnackBarService.make(this, message, Snackbar.LENGTH_LONG).show();
    }
}
