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
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.CallFailureText;
import com.project_t48.t8.fonction.PointsText;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.survey.SurveyViews;
import com.projectt48.T6.model.modelCircleRights;
import com.projectt48.T6.model.modelGroupEvent;
import com.projectt48.T6.model.modelMapZone;

import java.util.Calendar;

/**
 * Creates an event in a group (HiF APRES-TESTS.md §1): a title, a description, a start and a duration, a place (the
 * precise position, on the user's choice, or their city found by HiF from the IP), the places and the presence proof.
 * It costs 5 points divided by the weight of the circle; the price shown is HiF's.
 */
public class activityEventCreate extends activityBase {

    private static final String EXTRA_GROUP = "idGroup";

    private String idGroup;
    private EditText title;
    private EditText description;
    private TextView start;
    private NumberPicker hours;
    private EditText places;
    private CheckBox presence;
    private TextView placeChosen;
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

        page.addView(SurveyViews.heading(this, getString(R.string.event_field_places)));
        places = new EditText(this);
        places.setInputType(InputType.TYPE_CLASS_NUMBER);
        places.setHint("0");
        places.setMinHeight(SurveyViews.dp(this, 48));
        page.addView(places);

        page.addView(SurveyViews.heading(this, getString(R.string.event_place_label)));
        placeChosen = SurveyViews.text(this, getString(R.string.event_place_none));
        page.addView(placeChosen);
        final Button precise = SurveyViews.quietButton(this, R.string.event_place_precise);
        precise.setOnClickListener(v -> askPrecise());
        page.addView(precise);
        final Button city = SurveyViews.quietButton(this, R.string.event_place_city);
        city.setOnClickListener(v -> askCity());
        page.addView(city);

        presence = new CheckBox(this);
        presence.setText(R.string.event_field_presence);
        page.addView(presence, SurveyViews.wide(this, 12));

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
            placeChosen.setText(getString(R.string.event_place_chosen_precise,
                    EventTexts.position(latitude, longitude)));
        });
    }

    private void askCity() {
        placeChosen.setText(R.string.event_place_waiting);
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        t8Call.run(() -> t8Client.get(this).maps().zone(idUser), new t8Call.onResult<>() {
            @Override
            public void onSuccess(modelMapZone zone) {
                if (isFinishing() || isDestroyed()) return;
                if (!zone.isLocated()) {
                    showPlace();
                    snack(getString(R.string.event_place_city_unknown));
                    return;
                }
                latitude = zone.getLatitude();
                longitude = zone.getLongitude();
                placeChosen.setText(getString(R.string.event_place_chosen_city, zone.getCity()));
            }

            @Override
            public void onFailure(@Nullable String reason) {
                if (isFinishing() || isDestroyed()) return;
                showPlace();
                snack(CallFailureText.of(getResources(), reason, null));
            }
        });
    }

    private void showPlace() {
        placeChosen.setText(latitude == null || longitude == null ? getString(R.string.event_place_none)
                : getString(R.string.event_place_chosen_precise, EventTexts.position(latitude, longitude)));
    }

    // ------------------------------------------------------------------ sending

    private void send() {
        final String typedTitle = title.getText().toString().strip();
        final String typedDescription = description.getText().toString().strip();
        final int placeCount = EventRules.placesOf(places.getText());
        final long start = startChosen ? startsAt.getTimeInMillis() : -1;
        final int problem = EventRules.problemOf(typedTitle, typedDescription, latitude != null && longitude != null,
                start, hours.getValue(), maxHours, placeCount, System.currentTimeMillis());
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
        event.setPlaces(placeCount);
        event.setPresenceProof(presence.isChecked());

        send.setEnabled(false);
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        t8Call.run(() -> t8Client.get(this).events().create(idUser, idGroup, event), new t8Call.onResult<>() {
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
