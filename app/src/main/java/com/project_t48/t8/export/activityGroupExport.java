package com.project_t48.t8.export;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.chat.ChatServers;
import com.project_t48.t8.client.LogcatJournal;
import com.project_t48.t8.client.sessionExpiry;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.survey.SurveyViews;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T7.chat.GroupExportFormat;
import com.projectt48.T7.chat.GroupExportRequest;
import com.projectt48.T7.chat.GroupExportResult;
import com.projectt48.T7.records.result;

import java.io.IOException;
import java.io.OutputStream;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * « Exporter mes groupes » (HiF EXPORT.md §6, owner 2026-11-30): the account's groups as a zip that HiF builds, saved
 * where the user chooses through Android's file picker — no storage permission, T8 keeps no copy.
 *
 * <p>The choices are the owner's {@code exportGroup(idGroups, includeNoUserContent, exportFormat)} and his flag of the
 * thirteenth circle: every group of the account (HiF finds them, those never opened on this phone included) or the
 * groups ticked here, the messages of the others or not, the thirteenth circle or not, JSON, XML or YAML.
 *
 * <p>Every step and every failure goes to Logcat under {@value #TAG}; T7 writes its own under {@code T7Export}. Never
 * the content of a group.
 */
public class activityGroupExport extends activityBase {

    static final String TAG = "T8Export";

    private static final String STATE_PENDING = "pendingExport";
    private static final String STATE_GROUPS = "pendingGroups";
    private static final String STATE_OTHERS = "pendingOthers";
    private static final String STATE_THIRTEENTH = "pendingThirteenth";
    private static final String STATE_FORMAT = "pendingFormat";

    private CheckBox everyGroup;
    private CheckBox others;
    private CheckBox thirteenth;
    private RadioGroup formats;
    private Button save;
    private TextView status;
    private final Map<String, CheckBox> groups = new LinkedHashMap<>();
    private final Map<Integer, GroupExportFormat> formatOf = new LinkedHashMap<>();

    /** The request waiting for the file picker; kept across a rotation. */
    @Nullable
    private GroupExportRequest pending;

    private final ActivityResultLauncher<String> picker = registerForActivityResult(
            new ActivityResultContracts.CreateDocument(GroupExportChoice.MIME_ZIP), this::saveTo);

    @NonNull
    public static Intent intent(@NonNull Context context) {
        return new Intent(context, activityGroupExport.class);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final LinearLayout page = SurveyViews.page(this);
        page.addView(SurveyViews.title(this, getString(R.string.export_title)));
        page.addView(SurveyViews.text(this, getString(R.string.export_help)), SurveyViews.wide(this, 4));

        everyGroup = new CheckBox(this);
        everyGroup.setText(R.string.export_every_group);
        everyGroup.setChecked(true);
        page.addView(everyGroup, SurveyViews.wide(this, 16));

        final LinearLayout list = SurveyViews.column(this);
        final List<modelGroup> known = knownGroups();
        for (modelGroup group : known) {
            if (group == null || group.getIdGroup() == null || group.getIdGroup().isEmpty()) continue;
            final CheckBox box = new CheckBox(this);
            final String name = group.getName();
            box.setText(name == null || name.isBlank() ? group.getIdGroup() : name);
            box.setEnabled(false);
            groups.put(group.getIdGroup(), box);
            list.addView(box);
        }
        if (groups.isEmpty()) list.addView(SurveyViews.text(this, getString(R.string.export_no_group_here)));
        page.addView(list, SurveyViews.wide(this, 4));
        everyGroup.setOnCheckedChangeListener((view, checked) -> {
            for (CheckBox box : groups.values()) box.setEnabled(!checked);
        });

        page.addView(SurveyViews.heading(this, getString(R.string.export_content)), SurveyViews.wide(this, 16));
        others = new CheckBox(this);
        others.setText(R.string.export_others);
        page.addView(others, SurveyViews.wide(this, 4));
        thirteenth = new CheckBox(this);
        thirteenth.setText(R.string.export_thirteenth);
        page.addView(thirteenth, SurveyViews.wide(this, 4));

        page.addView(SurveyViews.heading(this, getString(R.string.export_format)), SurveyViews.wide(this, 16));
        formats = new RadioGroup(this);
        formats.setOrientation(RadioGroup.HORIZONTAL);
        for (GroupExportFormat format : GroupExportFormat.values()) {
            final RadioButton button = new RadioButton(this);
            button.setId(View.generateViewId());
            button.setText(format.name());
            formatOf.put(button.getId(), format);
            formats.addView(button);
            if (format == GroupExportFormat.JSON) formats.check(button.getId());
        }
        page.addView(formats, SurveyViews.wide(this, 4));

        save = SurveyViews.button(this, R.string.export_save);
        save.setOnClickListener(view -> choose());
        page.addView(save, SurveyViews.wide(this, 20));

        status = SurveyViews.text(this, "");
        status.setVisibility(View.GONE);
        page.addView(status, SurveyViews.wide(this, 8));

        pending = restore(savedInstanceState);
        Log.i(TAG, "screen opened: " + groups.size() + " group(s) on this phone"
                + (pending != null ? ", an export waits for its file" : ""));
    }

    /** The groups this phone knows on the main server, to tick; HiF knows more when « every group » is kept. */
    @NonNull
    private static List<modelGroup> knownGroups() {
        try {
            return new ArrayList<>(ChatServers.session(ChatServers.main()).groups().snapshot());
        } catch (RuntimeException noSession) {
            Log.w(TAG, "the groups of this phone could not be read", noSession);
            return new ArrayList<>();
        }
    }

    /** The choices made: the request, then Android's file picker. */
    private void choose() {
        final List<String> ticked = new ArrayList<>();
        for (Map.Entry<String, CheckBox> group : groups.entrySet()) {
            if (group.getValue().isChecked()) ticked.add(group.getKey());
        }
        final GroupExportRequest request = GroupExportChoice.request(everyGroup.isChecked(), ticked,
                others.isChecked(), thirteenth.isChecked(), formatOf.get(formats.getCheckedRadioButtonId()));
        if (request == null) {
            Log.i(TAG, "no group chosen");
            show(getString(R.string.export_choose_group));
            return;
        }
        pending = request;
        Log.i(TAG, "choices: " + (request.allGroups() ? "every group" : request.idGroups().size() + " group(s)")
                + ", format " + request.format() + ", includeNoUserContent " + request.includeNoUserContent()
                + ", include13CircleContent " + request.include13CircleContent() + "; file picker opened");
        try {
            picker.launch(GroupExportChoice.fileName(System.currentTimeMillis(), ZoneId.systemDefault()));
        } catch (RuntimeException noPicker) {
            // a phone without a documents provider
            Log.w(TAG, "the file picker could not be opened", noPicker);
            pending = null;
            show(getString(R.string.export_no_picker));
        }
    }

    /** The file chosen (or {@code null}: the picker was closed): the export runs off the main thread into it. */
    private void saveTo(@Nullable Uri file) {
        final GroupExportRequest request = pending;
        pending = null;
        if (file == null || request == null) {
            Log.i(TAG, file == null ? "file picker closed without a file" : "a file came back without a pending export");
            return;
        }
        Log.i(TAG, "file chosen, export started");
        save.setEnabled(false);
        show(getString(R.string.export_running));

        final Context app = getApplicationContext();
        ChatServers.main().callAs((client, idUser) -> result.success(write(app, file,
                out -> client.groups().export(request, out, new LogcatJournal()))), new t8Call.onResult<>() {
            @Override
            public void onSuccess(GroupExportResult outcome) {
                finished(outcome);
            }

            @Override
            public void onFailure(@Nullable String reason) {
                // the call could not even start (no account on the main server yet): the file is empty
                Log.w(TAG, "export not started: " + reason);
                delete(app, file);
                finished(new GroupExportResult(GroupExportResult.Outcome.UNAVAILABLE, 0, 0,
                        reason == null ? "" : reason));
            }
        });
    }

    /** What writes the zip into the opened file. */
    @FunctionalInterface
    interface Export {
        GroupExportResult into(OutputStream out);
    }

    /**
     * Opens the chosen file, lets T7 write the zip into it, closes it, and deletes it unless the zip is whole. Runs off
     * the main thread.
     */
    @NonNull
    static GroupExportResult write(@NonNull Context context, @NonNull Uri file, @NonNull Export export) {
        GroupExportResult outcome;
        try (OutputStream out = context.getContentResolver().openOutputStream(file)) {
            if (out == null) {
                Log.w(TAG, "the chosen file could not be opened");
                outcome = new GroupExportResult(GroupExportResult.Outcome.WRITE_FAILED, 0, 0, "open");
            } else {
                outcome = export.into(out);
            }
        } catch (IOException | RuntimeException e) {
            // opening refused (SecurityException, FileNotFoundException), or closing failed: the bytes may be lost
            Log.w(TAG, "the chosen file failed: " + e.getClass().getSimpleName(), e);
            outcome = new GroupExportResult(GroupExportResult.Outcome.WRITE_FAILED, 0, 0, "file");
        }
        Log.i(TAG, "export " + outcome.outcome() + ", " + outcome.bytes() + " bytes"
                + (outcome.reason().isEmpty() ? "" : ", " + outcome.reason()));
        if (!GroupExportChoice.keepFile(outcome)) delete(context, file);
        return outcome;
    }

    /** Deletes a file that holds nothing usable: an empty or cut zip left in the user's folder would mislead. */
    static void delete(@NonNull Context context, @NonNull Uri file) {
        try {
            final boolean deleted = DocumentsContract.deleteDocument(context.getContentResolver(), file);
            Log.i(TAG, deleted ? "unusable file deleted" : "the unusable file could not be deleted");
        } catch (Exception e) {
            Log.w(TAG, "the unusable file could not be deleted: " + e.getClass().getSimpleName(), e);
        }
    }

    private void finished(@NonNull GroupExportResult outcome) {
        if (isFinishing() || isDestroyed()) return;
        save.setEnabled(true);
        if (outcome.outcome() == GroupExportResult.Outcome.BUSY) {
            show(getString(R.string.export_busy, GroupExportChoice.minutes(outcome)));
        } else {
            show(getString(GroupExportChoice.message(outcome.outcome())));
        }
        // a lost session concerns the whole application, as for every call (t8Call)
        if (outcome.outcome() == GroupExportResult.Outcome.SESSION) sessionExpiry.handle(T8Context.getAppContext());
    }

    private void show(@NonNull String text) {
        status.setText(text);
        status.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle state) {
        super.onSaveInstanceState(state);
        final GroupExportRequest request = pending;
        if (request == null) return;
        state.putBoolean(STATE_PENDING, true);
        state.putStringArrayList(STATE_GROUPS, new ArrayList<>(request.idGroups()));
        state.putBoolean(STATE_OTHERS, request.includeNoUserContent());
        state.putBoolean(STATE_THIRTEENTH, request.include13CircleContent());
        state.putString(STATE_FORMAT, request.format().name());
    }

    @Nullable
    private static GroupExportRequest restore(@Nullable Bundle state) {
        if (state == null || !state.getBoolean(STATE_PENDING)) return null;
        final ArrayList<String> ids = state.getStringArrayList(STATE_GROUPS);
        GroupExportFormat format;
        try {
            format = GroupExportFormat.valueOf(state.getString(STATE_FORMAT, GroupExportFormat.JSON.name()));
        } catch (IllegalArgumentException unknown) {
            format = GroupExportFormat.JSON;
        }
        return new GroupExportRequest(ids == null ? List.of() : ids, state.getBoolean(STATE_OTHERS),
                state.getBoolean(STATE_THIRTEENTH), format);
    }
}
