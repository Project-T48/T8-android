package com.project_t48.t8.event;

import android.Manifest;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.CallFailureText;
import com.project_t48.t8.fonction.PointsText;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.map.activityMap;
import com.project_t48.t8.survey.SurveyViews;
import com.projectt48.T6.enums.enumEventPrivate;
import com.projectt48.T6.model.modelCircleRights;
import com.projectt48.T6.model.modelGroupEvent;
import com.projectt48.T6.model.modelSurvey;

import java.util.Calendar;
import java.util.List;

/**
 * Creates an event in a group (HiF CARTE.md §4.2): a title, a description, a start and a duration, a rendezvous place
 * placed on the map (or the precise position of the phone), hidden by default, and optionally a private content handed
 * on the spot to the accepted registrants (a text, an https address, a survey of the group). It costs 5 points divided
 * by the weight of the circle; the price shown is HiF's.
 */
public class activityEventCreate extends activityBase {

    private static final String EXTRA_GROUP = "idGroup";

    private String idGroup;
    private EditText title;
    private EditText description;
    private TextView start;
    private NumberPicker hours;
    private TextView placeChosen;
    private CheckBox placeVisible;
    private RadioGroup privateKinds;
    private EditText privateText;
    private RadioGroup surveys;
    private TextView surveysState;
    private Button send;
    private int maxHours;

    private final Calendar startsAt = Calendar.getInstance();
    private boolean startChosen;
    private Double latitude;
    private Double longitude;

    private final ActivityResultLauncher<String> locationPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) locate();
                else snack(getString(R.string.event_location_denied));
            });

    private final ActivityResultLauncher<Intent> pickOnMap = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                final Intent data = result.getData();
                if (result.getResultCode() != RESULT_OK || data == null) return;
                latitude = data.getDoubleExtra(activityMap.RESULT_LATITUDE, 0);
                longitude = data.getDoubleExtra(activityMap.RESULT_LONGITUDE, 0);
                showPlace();
            });

    @NonNull
    public static Intent intent(@NonNull Context context, @NonNull String idGroup) {
        return new Intent(context, activityEventCreate.class).putExtra(EXTRA_GROUP, idGroup);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        idGroup = getIntent().getStringExtra(EXTRA_GROUP);
        if (idGroup == null) {
            finish();
            return;
        }
        final LinearLayout page = SurveyViews.page(this);
        page.addView(SurveyViews.title(this, getString(R.string.event_create_title)));

        page.addView(SurveyViews.heading(this, getString(R.string.event_field_title)));
        title = new EditText(this);
        title.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        title.setFilters(new InputFilter[]{new InputFilter.LengthFilter(EventRules.MAX_TITLE)});
        page.addView(title);

        page.addView(SurveyViews.heading(this, getString(R.string.event_field_description)));
        description = new EditText(this);
        description.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        description.setFilters(new InputFilter[]{new InputFilter.LengthFilter(EventRules.MAX_DESCRIPTION)});
        description.setMinLines(2);
        page.addView(description);

        page.addView(SurveyViews.heading(this, getString(R.string.event_field_start)));
        start = SurveyViews.text(this, getString(R.string.event_start_none));
        page.addView(start);
        final Button pickStart = SurveyViews.quietButton(this, R.string.event_pick_start);
        pickStart.setOnClickListener(v -> pickDate());
        page.addView(pickStart);

        // the circle limits the duration: its display hours read as days (owner, 2026-11-14)
        maxHours = EventRules.maxHours(fonctionUserPreferences.getCircleRights());
        page.addView(SurveyViews.heading(this, getString(R.string.event_field_duration, maxHours / 24)));
        if (maxHours < 1) page.addView(SurveyViews.text(this, getString(R.string.event_create_no_hours)));
        hours = new NumberPicker(this);
        hours.setMinValue(1);
        hours.setMaxValue(Math.max(1, maxHours));
        hours.setValue(Math.max(1, Math.min(2, maxHours)));
        hours.setEnabled(maxHours >= 1);
        page.addView(hours);

        // the rendezvous place, on the map, hidden by default (CARTE.md §4.2)
        page.addView(SurveyViews.heading(this, getString(R.string.event_place_label)));
        placeChosen = SurveyViews.text(this, getString(R.string.event_place_none));
        page.addView(placeChosen);
        final Button onMap = SurveyViews.quietButton(this, R.string.event_place_on_map);
        onMap.setOnClickListener(v -> pickOnMap.launch(activityMap.pick(this, getString(R.string.event_place_label),
                latitude, longitude)));
        page.addView(onMap);
        final Button precise = SurveyViews.quietButton(this, R.string.event_place_precise);
        precise.setOnClickListener(v -> askPrecise());
        page.addView(precise);
        placeVisible = new CheckBox(this);
        placeVisible.setText(R.string.event_field_place_visible);
        page.addView(placeVisible, SurveyViews.wide(this, 4));
        page.addView(SurveyViews.text(this, getString(R.string.event_place_hidden_help)));

        privateSection(page);

        final modelCircleRights rights = fonctionUserPreferences.getCircleRights();
        final double cost = rights == null ? -1 : rights.cost("event");
        page.addView(SurveyViews.text(this, cost < 0 ? getString(R.string.event_cost_unknown)
                : getString(R.string.event_cost, PointsText.number(getResources(), cost))), SurveyViews.wide(this, 12));

        send = SurveyViews.button(this, R.string.event_send);
        send.setOnClickListener(v -> send());
        send.setEnabled(maxHours >= 1);
        page.addView(send, SurveyViews.wide(this, 16));
    }

    private void pickDate() {
        final Calendar now = startChosen ? startsAt : Calendar.getInstance();
        new DatePickerDialog(this, (view, year, month, day) -> {
            startsAt.set(year, month, day);
            pickTime();
        }, now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void pickTime() {
        new TimePickerDialog(this, (view, hour, minute) -> {
            startsAt.set(Calendar.HOUR_OF_DAY, hour);
            startsAt.set(Calendar.MINUTE, minute);
            startsAt.set(Calendar.SECOND, 0);
            startsAt.set(Calendar.MILLISECOND, 0);
            startChosen = true;
            start.setText(SurveyViews.date(startsAt.getTimeInMillis()));
        }, startsAt.get(Calendar.HOUR_OF_DAY), startsAt.get(Calendar.MINUTE), DateFormat.is24HourFormat(this)).show();
    }

    // ------------------------------------------------------------------ the place

    private void askPrecise() {
        if (PreciseLocation.granted(this)) locate();
        else locationPermission.launch(Manifest.permission.ACCESS_FINE_LOCATION);
    }

    private void locate() {
        placeChosen.setText(R.string.event_place_waiting);
        PreciseLocation.current(this, location -> {
            if (isFinishing() || isDestroyed()) return;
            if (location == null) {
                showPlace();
                snack(getString(R.string.event_place_failed));
                return;
            }
            latitude = location.getLatitude();
            longitude = location.getLongitude();
            showPlace();
        });
    }

    private void showPlace() {
        placeChosen.setText(latitude == null || longitude == null ? getString(R.string.event_place_none)
                : getString(R.string.event_place_chosen_precise, EventTexts.position(latitude, longitude)));
    }

    // ------------------------------------------------------------------ the private content

    private void privateSection(@NonNull LinearLayout page) {
        page.addView(SurveyViews.heading(this, getString(R.string.event_private_label)));
        page.addView(SurveyViews.text(this, getString(R.string.event_private_help)));
        privateKinds = new RadioGroup(this);
        addKind(R.string.event_private_none, enumEventPrivate.none);
        addKind(R.string.event_private_text, enumEventPrivate.text);
        addKind(R.string.event_private_url, enumEventPrivate.url);
        addKind(R.string.event_private_survey, enumEventPrivate.survey);
        page.addView(privateKinds);

        privateText = new EditText(this);
        privateText.setVisibility(View.GONE);
        page.addView(privateText);
        surveysState = SurveyViews.text(this, "");
        surveysState.setVisibility(View.GONE);
        page.addView(surveysState);
        surveys = new RadioGroup(this);
        surveys.setVisibility(View.GONE);
        page.addView(surveys);
        privateKinds.setOnCheckedChangeListener((group, checkedId) -> kindChosen(chosenKind()));
    }

    private void addKind(@StringRes int label, @NonNull enumEventPrivate kind) {
        final RadioButton button = new RadioButton(this);
        button.setId(View.generateViewId());
        button.setText(label);
        button.setTag(kind);
        privateKinds.addView(button);
        if (kind == enumEventPrivate.none) privateKinds.check(button.getId());
    }

    @NonNull
    private enumEventPrivate chosenKind() {
        final View checked = privateKinds.findViewById(privateKinds.getCheckedRadioButtonId());
        return checked != null && checked.getTag() instanceof enumEventPrivate kind ? kind : enumEventPrivate.none;
    }

    private void kindChosen(@NonNull enumEventPrivate kind) {
        privateText.setVisibility(kind == enumEventPrivate.text || kind == enumEventPrivate.url ? View.VISIBLE : View.GONE);
        if (kind == enumEventPrivate.text) {
            privateText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                    | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            privateText.setFilters(new InputFilter[]{new InputFilter.LengthFilter(EventRules.MAX_PRIVATE_TEXT)});
            privateText.setHint(R.string.event_private_text_hint);
        } else if (kind == enumEventPrivate.url) {
            privateText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
            privateText.setFilters(new InputFilter[]{new InputFilter.LengthFilter(EventRules.MAX_URL)});
            privateText.setHint(R.string.event_private_url_hint);
        }
        final boolean survey = kind == enumEventPrivate.survey;
        surveys.setVisibility(survey ? View.VISIBLE : View.GONE);
        surveysState.setVisibility(survey ? View.VISIBLE : View.GONE);
        if (survey && surveys.getChildCount() == 0) loadSurveys();
    }

    /** The open surveys of the group, one to choose. */
    private void loadSurveys() {
        surveysState.setText(R.string.event_private_survey_loading);
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        t8Call.run(() -> t8Client.get(this).surveys().ofGroup(idUser, idGroup), new t8Call.onResult<>() {
            @Override
            public void onSuccess(List<modelSurvey> found) {
                if (isFinishing() || isDestroyed()) return;
                surveys.removeAllViews();
                final long now = System.currentTimeMillis();
                for (modelSurvey survey : found) {
                    if (survey.isClosed(now)) continue;
                    final RadioButton button = new RadioButton(activityEventCreate.this);
                    button.setId(View.generateViewId());
                    button.setText(survey.getTitle());
                    button.setTag(survey.getIdSurvey());
                    surveys.addView(button);
                }
                surveysState.setText(surveys.getChildCount() == 0 ? R.string.event_private_survey_none
                        : R.string.event_private_survey_choose);
            }

            @Override
            public void onFailure(@Nullable String reason) {
                if (isFinishing() || isDestroyed()) return;
                surveysState.setText(CallFailureText.of(getResources(), reason, null));
            }
        });
    }

    @NonNull
    private String privateValue(@NonNull enumEventPrivate kind) {
        return switch (kind) {
            case none -> "";
            case text, url -> privateText.getText().toString().strip();
            case survey -> {
                final View checked = surveys.findViewById(surveys.getCheckedRadioButtonId());
                yield checked != null && checked.getTag() instanceof String id ? id : "";
            }
        };
    }

    // ------------------------------------------------------------------ sending

    private void send() {
        final String typedTitle = title.getText().toString().strip();
        final String typedDescription = description.getText().toString().strip();
        final long start = startChosen ? startsAt.getTimeInMillis() : -1;
        final enumEventPrivate kind = chosenKind();
        final String value = privateValue(kind);
        final int problem = EventRules.problemOf(typedTitle, typedDescription, latitude != null && longitude != null,
                start, hours.getValue(), maxHours, kind, value, System.currentTimeMillis());
        if (problem != 0) {
            snack(getString(problem));
            return;
        }
        final modelGroupEvent event = new modelGroupEvent();
        event.setTitle(typedTitle);
        event.setDescription(typedDescription);
        event.setLatitude(latitude);
        event.setLongitude(longitude);
        event.setStartsAt(start);
        event.setEndsAt(start + hours.getValue() * 3_600_000L);
        event.setPlaceVisible(placeVisible.isChecked());

        send.setEnabled(false);
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        t8Call.run(() -> t8Client.get(this).events().create(idUser, idGroup, event, kind, value), new t8Call.onResult<>() {
            @Override
            public void onSuccess(String idEvent) {
                if (isFinishing() || isDestroyed()) return;
                finish();
            }

            @Override
            public void onFailure(@Nullable String reason) {
                if (isFinishing() || isDestroyed()) return;
                send.setEnabled(true);
                final int refusal = EventRules.refusalOf(reason);
                snack(refusal != 0 ? getString(refusal) : CallFailureText.of(getResources(), reason, null));
            }
        });
    }

    private void snack(@NonNull String message) {
        fonctionSnackBarService.make(this, message, Snackbar.LENGTH_LONG).show();
    }
}
