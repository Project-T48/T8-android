package com.project_t48.t8.event;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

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
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.InstanceContents;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.map.MapPoint;
import com.project_t48.t8.map.MapRules;
import com.project_t48.t8.map.activityMap;
import com.project_t48.t8.session.UserDirectory;
import com.project_t48.t8.survey.SurveyViews;
import com.projectt48.T6.enums.enumEventAnswer;
import com.projectt48.T6.enums.enumEventReminder;
import com.projectt48.T6.model.modelGroupEvent;
import com.projectt48.T6.model.modelUserWs;
import com.projectt48.T7.api.events;

import java.util.ArrayList;
import java.util.List;

/**
 * One event (HiF APRES-TESTS.md §1): when and where, who comes, the answer and the reminder of this account, and the
 * presence. The author with a presence proof shows the QR and the code that change every 10 seconds; a participant
 * scans the QR (or types the code) and sends their precise position (within 250 m, from 30 minutes before the start
 * until the end).
 */
public class activityEvent extends activityBase {

    private static final String EXTRA_EVENT = "event";
    private static final String EXTRA_RECEIVED = "receivedAt";
    private static final String EXTRA_GROUP_CREATOR = "idGroupCreator";
    private static final Gson GSON = new Gson();
    /** The side of the QR on the screen. */
    private static final int QR_DP = 240;

    private modelGroupEvent event;
    private String idGroupCreator;
    private long clockOffset;
    private LinearLayout content;
    private ImageView qr;
    private String qrShown = "";
    private TextView code;
    private TextView codeSeconds;
    private EditText typed;
    /** The scanned or typed code waiting for the location permission. */
    private String pendingPayload;
    private final Handler ticker = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::showCode;

    private final ActivityResultLauncher<String> locationPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted && pendingPayload != null) sendPresence(pendingPayload);
                else if (!granted) snack(getString(R.string.event_location_denied));
            });

    private final ActivityResultLauncher<Intent> scan = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                final Intent data = result.getData();
                if (result.getResultCode() != RESULT_OK || data == null || event == null) return;
                final String scanned = data.getStringExtra(activityScanPresence.EXTRA_PAYLOAD);
                if (!event.getIdEvent().equals(events.scannedEvent(scanned))) {
                    snack(getString(R.string.event_scan_other));
                    return;
                }
                prove(scanned);
            });

    /**
     * The screen of an event just read, with the device's time it arrived (for the server's clock) and the creator of
     * its group (who may delete it too).
     */
    @NonNull
    public static Intent intent(@NonNull Context context, @NonNull String eventJson, long receivedAt,
                                @Nullable String idGroupCreator) {
        return new Intent(context, activityEvent.class).putExtra(EXTRA_EVENT, eventJson).putExtra(EXTRA_RECEIVED, receivedAt)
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
        clockOffset = events.clockOffset(event, getIntent().getLongExtra(EXTRA_RECEIVED, System.currentTimeMillis()));
        idGroupCreator = getIntent().getStringExtra(EXTRA_GROUP_CREATOR);
        content = SurveyViews.page(this);
        show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (code != null) ticker.post(tick);
    }

    @Override
    protected void onPause() {
        super.onPause();
        ticker.removeCallbacks(tick);
    }

    private void show() {
        ticker.removeCallbacks(tick);
        qr = null;
        qrShown = "";
        code = null;
        codeSeconds = null;
        typed = null;
        content.removeAllViews();
        final long now = System.currentTimeMillis();
        final boolean author = event.getIdAuthor().equals(fonctionUserPreferences.getIdUserCurrent());

        content.addView(SurveyViews.title(this, event.getTitle()));
        content.addView(SurveyViews.text(this, EventTexts.state(getResources(), event, now)), SurveyViews.wide(this, 4));
        content.addView(SurveyViews.text(this, getString(R.string.event_when, SurveyViews.date(event.getStartsAt()),
                SurveyViews.date(event.getEndsAt()))));
        content.addView(SurveyViews.text(this, getString(R.string.event_where,
                EventTexts.position(event.getLatitude(), event.getLongitude()))));
        if (MapRules.onEarth(event.getLatitude(), event.getLongitude()) && InstanceContents.mapOffered(this)) {
            final Button onMap = SurveyViews.quietButton(this, R.string.map_show);
            onMap.setOnClickListener(v -> startActivity(activityMap.intent(this, event.getTitle(),
                    List.of(new MapPoint(event.getLatitude(), event.getLongitude(), event.getTitle(),
                            SurveyViews.date(event.getStartsAt()))), 0, 0, 0)));
            content.addView(onMap, SurveyViews.wide(this, 4));
        }
        if (!event.getDescription().isEmpty()) {
            content.addView(SurveyViews.text(this, event.getDescription()), SurveyViews.wide(this, 8));
        }

        content.addView(SurveyViews.heading(this, getString(R.string.event_answers_label)));
        content.addView(SurveyViews.text(this, EventTexts.counts(getResources(), event)));
        names(event.getComing(), line -> getString(R.string.event_list_coming, line));
        names(event.getWaiting(), line -> getString(R.string.event_list_waiting, line));
        names(event.getMaybe(), line -> getString(R.string.event_list_maybe, line));
        names(event.getPresent(), line -> getString(R.string.event_list_present, line));

        if (!event.isPast(now)) answerSection();
        presenceSection(author, now);

        // its author or the creator of its group deletes it (owner, 2026-11-14)
        if (EventRules.mayDelete(fonctionUserPreferences.getIdUserCurrent(), event.getIdAuthor(), idGroupCreator)) {
            final Button delete = SurveyViews.quietButton(this, R.string.event_delete);
            delete.setOnClickListener(v -> confirmDelete());
            content.addView(delete, SurveyViews.wide(this, 24));
        }
    }

    /** « Coming: Ana, Bob » with the names already known; the others are asked for the next display. */
    private void names(@NonNull List<String> idUsers, @NonNull java.util.function.Function<String, String> sentence) {
        if (idUsers.isEmpty()) return;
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
        final String line = known.isEmpty() ? others : TextUtils.join(", ", known) + (others.isEmpty() ? "" : ", " + others);
        content.addView(SurveyViews.text(this, sentence.apply(line)));
    }

    // ------------------------------------------------------------------ the answer

    private void answerSection() {
        content.addView(SurveyViews.heading(this, getString(R.string.event_answer_label)));
        if (event.getMyAnswer() == enumEventAnswer.yes) {
            content.addView(SurveyViews.text(this, getString(event.isMyWaiting() ? R.string.event_waiting_now
                    : R.string.event_coming_now)));
        }
        final RadioGroup reminders = new RadioGroup(this);
        addReminder(reminders, R.string.event_reminder_none, enumEventReminder.none);
        addReminder(reminders, R.string.event_reminder_hour, enumEventReminder.hour);
        addReminder(reminders, R.string.event_reminder_day, enumEventReminder.day);

        final LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        for (enumEventAnswer answer : enumEventAnswer.values()) {
            final Button button = answer == event.getMyAnswer()
                    ? SurveyViews.button(this, labelOf(answer)) : SurveyViews.quietButton(this, labelOf(answer));
            button.setOnClickListener(v -> answer(answer, chosenReminder(reminders)));
            buttons.addView(button, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        }
        content.addView(buttons, SurveyViews.wide(this, 4));
        content.addView(SurveyViews.text(this, getString(R.string.event_reminder_label)), SurveyViews.wide(this, 8));
        content.addView(reminders);
    }

    private void addReminder(@NonNull RadioGroup group, int label, @NonNull enumEventReminder reminder) {
        final RadioButton button = new RadioButton(this);
        button.setId(View.generateViewId());
        button.setText(label);
        button.setTag(reminder);
        group.addView(button);
        if (reminder == event.getMyReminder()) group.check(button.getId());
    }

    @NonNull
    private static enumEventReminder chosenReminder(@NonNull RadioGroup group) {
        final View checked = group.findViewById(group.getCheckedRadioButtonId());
        return checked != null && checked.getTag() instanceof enumEventReminder reminder ? reminder : enumEventReminder.none;
    }

    private static int labelOf(@NonNull enumEventAnswer answer) {
        return switch (answer) {
            case yes -> R.string.event_answer_yes;
            case maybe -> R.string.event_answer_maybe;
            case no -> R.string.event_answer_no;
        };
    }

    private void answer(@NonNull enumEventAnswer answer, @NonNull enumEventReminder reminder) {
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        t8Call.run(() -> t8Client.get(this).events().answer(idUser, event.getIdEvent(), answer, reminder),
                new t8Call.onResult<>() {
                    @Override
                    public void onSuccess(Boolean waiting) {
                        if (isFinishing() || isDestroyed()) return;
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
                final long receivedAt = System.currentTimeMillis();
                for (modelGroupEvent candidate : found) {
                    if (candidate.getIdEvent().equals(event.getIdEvent())) {
                        event = candidate;
                        clockOffset = events.clockOffset(candidate, receivedAt);
                        show();
                        if (code != null) ticker.post(tick);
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

    // ------------------------------------------------------------------ the presence

    private void presenceSection(boolean author, long now) {
        if (!event.isPresenceProof()) return;
        content.addView(SurveyViews.heading(this, getString(R.string.event_presence_label)));
        if (author && !event.getPresenceSecret().isEmpty() && !event.isPast(now)) {
            content.addView(SurveyViews.text(this, getString(R.string.event_presence_qr_help)));
            qr = new ImageView(this);
            qr.setContentDescription(getString(R.string.event_presence_label));
            final int side = SurveyViews.dp(this, QR_DP);
            final LinearLayout.LayoutParams square = new LinearLayout.LayoutParams(side, side);
            square.gravity = Gravity.CENTER_HORIZONTAL;
            square.topMargin = SurveyViews.dp(this, 8);
            content.addView(qr, square);
            code = SurveyViews.title(this, "");
            code.setTextSize(44);
            code.setLetterSpacing(0.2f);
            content.addView(code, SurveyViews.wide(this, 8));
            codeSeconds = SurveyViews.text(this, "");
            content.addView(codeSeconds);
            showCode();
        }
        if (event.isMyPresent()) {
            content.addView(SurveyViews.text(this, getString(R.string.event_presence_mine)));
        } else if (!author && EventRules.canProvePresence(event, now)) {
            content.addView(SurveyViews.text(this, getString(R.string.event_presence_help)));
            final Button scanQr = SurveyViews.button(this, R.string.event_presence_scan);
            scanQr.setOnClickListener(v -> scan.launch(activityScanPresence.intent(this)));
            content.addView(scanQr, SurveyViews.wide(this, 8));
            content.addView(SurveyViews.text(this, getString(R.string.event_presence_or_type)), SurveyViews.wide(this, 12));
            typed = new EditText(this);
            typed.setInputType(InputType.TYPE_CLASS_NUMBER);
            typed.setHint(R.string.event_presence_hint);
            typed.setFilters(new InputFilter[]{new InputFilter.LengthFilter(6)});
            content.addView(typed);
            final Button here = SurveyViews.quietButton(this, R.string.event_presence_here);
            here.setOnClickListener(v -> {
                if (!EventRules.isCode(typed.getText())) {
                    typed.setError(getString(R.string.event_presence_hint));
                    return;
                }
                prove(EventRules.typedPayload(event.getIdEvent(), typed.getText(), System.currentTimeMillis(),
                        clockOffset));
            });
            content.addView(here, SurveyViews.wide(this, 4));
        } else if (!author && !event.isPast(now)) {
            content.addView(SurveyViews.text(this, getString(R.string.event_presence_later)));
        }
    }

    private void showCode() {
        if (code == null || codeSeconds == null) return;
        final long now = System.currentTimeMillis();
        code.setText(EventRules.codeNow(event, now, clockOffset));
        codeSeconds.setText(getString(R.string.event_presence_seconds, EventRules.secondsLeft(now, clockOffset)));
        if (qr != null) {
            // drawn again only when the 10-second step changes
            final String text = events.qr(event, now, clockOffset);
            if (!text.equals(qrShown)) {
                qrShown = text;
                qr.setImageBitmap(text.isEmpty() ? null : PresenceQr.bitmap(text, SurveyViews.dp(this, QR_DP)));
            }
        }
        ticker.removeCallbacks(tick);
        ticker.postDelayed(tick, 1000);
    }

    /** Sends this code with the precise position, once the user has allowed it. */
    private void prove(@NonNull String payload) {
        pendingPayload = payload;
        if (PreciseLocation.granted(this)) sendPresence(payload);
        else locationPermission.launch(Manifest.permission.ACCESS_FINE_LOCATION);
    }

    private void sendPresence(@NonNull String payload) {
        pendingPayload = null;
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
            t8Call.run(() -> t8Client.get(this).events().presence(idUser, event.getIdEvent(), payload, latitude, longitude),
                    new t8Call.onResult<>() {
                        @Override
                        public void onSuccess(Boolean done) {
                            if (isFinishing() || isDestroyed()) return;
                            snack(getString(R.string.event_presence_done));
                            reload();
                        }

                        @Override
                        public void onFailure(@Nullable String reason) {
                            refused(reason);
                        }
                    });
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
