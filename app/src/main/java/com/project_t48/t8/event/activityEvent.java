package com.project_t48.t8.event;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.CallFailureText;
import com.project_t48.t8.fonction.InstanceContents;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.map.MapPoint;
import com.project_t48.t8.map.MapRules;
import com.project_t48.t8.map.activityMap;
import com.project_t48.t8.session.UserDirectory;
import com.project_t48.t8.survey.SurveyViews;
import com.project_t48.t8.survey.activitySurvey;
import com.projectt48.T6.enums.enumEventPrivate;
import com.projectt48.T6.model.modelEventArrival;
import com.projectt48.T6.model.modelGroupEvent;
import com.projectt48.T6.model.modelSurvey;
import com.projectt48.T6.model.modelUserWs;
import com.projectt48.T7.api.events;
import com.projectt48.T7.records.result;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * One event (HiF CARTE.md §4): when, where (the place, or its zone when it is hidden from this reader), the
 * registration of this account, and on the spot the private content of the organiser. The organiser answers the
 * requests here: accept, refuse, take back.
 */
public class activityEvent extends activityBase {

    private static final String EXTRA_EVENT = "event";
    private static final String EXTRA_GROUP_CREATOR = "idGroupCreator";
    private static final Gson GSON = new Gson();
    /** The side of the QR on the screen. */
    private static final int QR_DP = 240;

    private modelGroupEvent event;
    private String idGroupCreator;
    private LinearLayout content;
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
        return new Intent(context, activityEvent.class).putExtra(EXTRA_EVENT, eventJson)
                .putExtra(EXTRA_GROUP_CREATOR, idGroupCreator);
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
        content = SurveyViews.page(this);
        show();
    }

    private void show() {
        content.removeAllViews();
        final long now = System.currentTimeMillis();
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        final boolean organiser = event.getIdAuthor().equals(idUser);

        content.addView(SurveyViews.title(this, event.getTitle()));
        content.addView(SurveyViews.text(this, EventTexts.state(getResources(), event, now)), SurveyViews.wide(this, 4));
        content.addView(SurveyViews.text(this, getString(R.string.event_when, SurveyViews.date(event.getStartsAt()),
                SurveyViews.date(event.getEndsAt()))));
        content.addView(SurveyViews.text(this, EventTexts.place(getResources(), event)));
        if (event.isPlaceShown() && MapRules.onEarth(event.getLatitude(), event.getLongitude())
                && InstanceContents.mapOffered(this)) {
            final Button onMap = SurveyViews.quietButton(this, R.string.map_show);
            onMap.setOnClickListener(v -> startActivity(activityMap.intent(this, event.getTitle(),
                    List.of(new MapPoint(event.getLatitude(), event.getLongitude(), event.getTitle(),
                            SurveyViews.date(event.getStartsAt()))), 0, 0, 0)));
            content.addView(onMap, SurveyViews.wide(this, 4));
        }
        if (!event.getDescription().isEmpty()) {
            content.addView(SurveyViews.text(this, event.getDescription()), SurveyViews.wide(this, 8));
        }

        content.addView(SurveyViews.heading(this, getString(R.string.event_registrations_label)));
        content.addView(SurveyViews.text(this, EventTexts.counts(getResources(), event)));
        if (organiser) organiserSection(now);
        else registrationSection(idUser, now);
        arrivalSection(now);

        // its organiser or the creator of its group deletes it (owner, 2026-11-14)
        if (EventRules.mayDelete(idUser, event.getIdAuthor(), idGroupCreator)) {
            final Button delete = SurveyViews.quietButton(this, R.string.event_delete);
            delete.setOnClickListener(v -> confirmDelete());
            content.addView(delete, SurveyViews.wide(this, 24));
        }
    }

    // ------------------------------------------------------------------ the member's registration

    private void registrationSection(@Nullable String idUser, long now) {
        final int state = EventRules.stateOf(event);
        if (state != 0) content.addView(SurveyViews.text(this, getString(state)), SurveyViews.wide(this, 4));
        if (EventRules.canRequest(event, idUser, now)) {
            content.addView(SurveyViews.text(this, getString(R.string.event_request_help)), SurveyViews.wide(this, 8));
            final Button request = SurveyViews.button(this, R.string.event_request);
            request.setOnClickListener(v -> act(() -> t8Client.get(this).events().request(idUser, event.getIdEvent()),
                    R.string.event_request_sent));
            content.addView(request, SurveyViews.wide(this, 4));
        } else if (EventRules.canWithdraw(event, now)) {
            final Button withdraw = SurveyViews.quietButton(this, R.string.event_withdraw);
            // final, like leaving a group (owner, 2026-11-15): said before, as for a group
            withdraw.setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                    .setMessage(R.string.event_withdraw_confirm)
                    .setPositiveButton(R.string.event_withdraw, (dialog, which) -> act(() ->
                            t8Client.get(this).events().withdraw(idUser, event.getIdEvent()), R.string.event_withdrawn))
                    .setNegativeButton(android.R.string.cancel, null)
                    .show());
            content.addView(withdraw, SurveyViews.wide(this, 4));
        }
    }

    // ------------------------------------------------------------------ the organiser's answers

    private void organiserSection(long now) {
        final boolean open = !event.isPast(now);
        if (!event.getRequested().isEmpty()) {
            content.addView(SurveyViews.text(this, getString(R.string.event_requests_label)), SurveyViews.wide(this, 8));
            for (String idMember : event.getRequested()) {
                memberRow(idMember, open ? R.string.event_accept : 0, events.decision.accept,
                        open ? R.string.event_refuse : 0, events.decision.refuse);
            }
        } else if (open) {
            content.addView(SurveyViews.text(this, getString(R.string.event_requests_none)), SurveyViews.wide(this, 8));
        }
        if (!event.getAccepted().isEmpty()) {
            content.addView(SurveyViews.text(this, getString(R.string.event_accepted_label)), SurveyViews.wide(this, 8));
            for (String idMember : event.getAccepted()) {
                memberRow(idMember, open ? R.string.event_remove : 0, events.decision.remove, 0, null);
            }
        }
        if (!event.getArrived().isEmpty()) {
            content.addView(SurveyViews.text(this, getString(R.string.event_list_arrived, names(event.getArrived()))),
                    SurveyViews.wide(this, 8));
        }
    }

    /** A member's name with up to two answers. */
    private void memberRow(@NonNull String idMember, @StringRes int first, @NonNull events.decision firstDecision,
                           @StringRes int second, @Nullable events.decision secondDecision) {
        final LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(SurveyViews.text(this, names(List.of(idMember))),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        if (first != 0) row.addView(decisionButton(idMember, first, firstDecision));
        if (second != 0 && secondDecision != null) row.addView(decisionButton(idMember, second, secondDecision));
        content.addView(row, SurveyViews.wide(this, 4));
    }

    @NonNull
    private Button decisionButton(@NonNull String idMember, @StringRes int label, @NonNull events.decision decision) {
        final Button button = SurveyViews.quietButton(this, label);
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        button.setOnClickListener(v -> act(() -> t8Client.get(this).events().decide(idUser, event.getIdEvent(), idMember,
                decision), 0));
        return button;
    }

    /** « Ana, Bob » with the names already known; the others are asked for the next display. */
    @NonNull
    private String names(@NonNull List<String> idUsers) {
        final UserDirectory users = T8Context.session().users();
        final List<String> known = new ArrayList<>();
        final List<String> unknown = new ArrayList<>();
        for (String idUser : idUsers) {
            final modelUserWs user = users.peek(idUser);
            if (user != null && !TextUtils.isEmpty(user.getName())) known.add(user.getName());
            else unknown.add(idUser);
        }
        if (!unknown.isEmpty()) users.request(unknown);
        final String others = unknown.isEmpty() ? "" : getResources().getQuantityString(R.plurals.event_others,
                unknown.size(), unknown.size());
        return known.isEmpty() ? others : TextUtils.join(", ", known) + (others.isEmpty() ? "" : ", " + others);
    }

    // ------------------------------------------------------------------ the arrival

    private void arrivalSection(long now) {
        if (arrival != null) {
            showArrival();
            return;
        }
        if (EventRules.canArrive(event, now)) {
            content.addView(SurveyViews.heading(this, getString(R.string.event_arrival_label)));
            content.addView(SurveyViews.text(this, getString(event.getPrivateKind() == enumEventPrivate.none
                    ? R.string.event_arrival_help : R.string.event_arrival_help_private)));
            final Button here = SurveyViews.button(this, R.string.event_arrival_here);
            here.setOnClickListener(v -> arrive());
            content.addView(here, SurveyViews.wide(this, 8));
        } else if (event.getMyState() == com.projectt48.T6.enums.enumEventRegistration.accepted && !event.isPast(now)) {
            content.addView(SurveyViews.text(this, getString(R.string.event_arrival_later)), SurveyViews.wide(this, 8));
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
            final String idUser = fonctionUserPreferences.getIdUserCurrent();
            t8Call.run(() -> t8Client.get(this).events().arrive(idUser, event.getIdEvent(), latitude, longitude),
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

    /** The private content: its QR, the content itself, and a button to open it. */
    private void showArrival() {
        content.addView(SurveyViews.heading(this, getString(R.string.event_arrival_label)));
        content.addView(SurveyViews.text(this, getString(R.string.event_my_arrived)));
        final String text = ArrivalQr.text(arrival);
        if (text.isEmpty()) return;
        content.addView(SurveyViews.text(this, getString(R.string.event_private_received)), SurveyViews.wide(this, 8));
        final ImageView qr = new ImageView(this);
        qr.setContentDescription(getString(R.string.event_private_label));
        final int side = SurveyViews.dp(this, QR_DP);
        qr.setImageBitmap(ArrivalQr.bitmap(text, side));
        final LinearLayout.LayoutParams square = new LinearLayout.LayoutParams(side, side);
        square.gravity = Gravity.CENTER_HORIZONTAL;
        square.topMargin = SurveyViews.dp(this, 8);
        content.addView(qr, square);
        if (arrival.kind() != enumEventPrivate.survey) {
            content.addView(SurveyViews.text(this, arrival.value()), SurveyViews.wide(this, 8));
        }
        final Button open = SurveyViews.button(this, switch (arrival.kind()) {
            case text -> R.string.event_private_copy;
            case url -> R.string.event_private_open_url;
            default -> R.string.event_private_open_survey;
        });
        open.setOnClickListener(v -> openPrivate());
        content.addView(open, SurveyViews.wide(this, 8));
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
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        final String idGroup = event.getIdGroup();
        t8Call.run(() -> t8Client.get(this).surveys().ofGroup(idUser, idGroup), new t8Call.onResult<>() {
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
    private void act(@NonNull Supplier<result<Boolean>> call, @StringRes int done) {
        t8Call.run(call, new t8Call.onResult<>() {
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
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        final String idGroup = event.getIdGroup();
        t8Call.run(() -> t8Client.get(this).events().ofGroup(idUser, idGroup), new t8Call.onResult<>() {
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
        new MaterialAlertDialogBuilder(this)
                .setMessage(R.string.event_delete_confirm)
                .setPositiveButton(R.string.event_delete, (dialog, which) -> delete())
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void delete() {
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        t8Call.run(() -> t8Client.get(this).events().delete(idUser, event.getIdEvent()), new t8Call.onResult<>() {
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
