package com.project_t48.t8.report;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.survey.SurveyViews;

import java.io.File;
import java.io.IOException;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * « Signaler un problème » (owner, 2026-11-16): the screenshot taken by a shake (if any), what happened, the end of
 * T8's log with its secrets masked, and the facts a bug needs (version, device, server, time). Everything leaves by
 * Android's share sheet, to the application and the person the user chooses: T8 itself sends nothing.
 */
public class activityBugReport extends activityBase {

    private static final String EXTRA_SCREENSHOT = "screenshot";
    private static final int MAX_DESCRIPTION = 4000;

    @Nullable
    private File screenshot;
    @Nullable
    private CheckBox joinScreenshot;
    private CheckBox joinLog;
    private EditText description;
    private Button share;
    private TextView status;

    /**
     * @param screenshot the picture of the screen where the problem was seen, {@code null} for none
     */
    @NonNull
    public static Intent intent(@NonNull Context context, @Nullable File screenshot) {
        final Intent intent = new Intent(context, activityBugReport.class);
        if (screenshot != null) intent.putExtra(EXTRA_SCREENSHOT, screenshot.getAbsolutePath());
        return intent;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        screenshot = ownScreenshot(getIntent().getStringExtra(EXTRA_SCREENSHOT));
        // yesterday's reports go; today's screenshot is newer than that
        new Thread(() -> ReportFiles.purgeOld(getApplicationContext()), "t8-report-purge").start();

        final LinearLayout page = SurveyViews.page(this);
        page.addView(SurveyViews.title(this, getString(R.string.report_title)));
        page.addView(SurveyViews.text(this, getString(R.string.report_help)), SurveyViews.wide(this, 4));

        if (screenshot != null) {
            final ImageView preview = new ImageView(this);
            preview.setAdjustViewBounds(true);
            preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
            preview.setMaxHeight(SurveyViews.dp(this, 320));
            preview.setContentDescription(getString(R.string.report_screenshot_description));
            final Bitmap picture = preview(screenshot);
            if (picture != null) preview.setImageBitmap(picture);
            final LinearLayout.LayoutParams params = SurveyViews.wide(this, 12);
            params.gravity = Gravity.CENTER_HORIZONTAL;
            page.addView(preview, params);
            joinScreenshot = new CheckBox(this);
            joinScreenshot.setText(R.string.report_join_screenshot);
            joinScreenshot.setChecked(true);
            page.addView(joinScreenshot, SurveyViews.wide(this, 4));
        } else {
            page.addView(SurveyViews.text(this, getString(fonctionUserPreferences.isShakeReport()
                    ? R.string.report_no_screenshot_shake : R.string.report_no_screenshot_setting)), SurveyViews.wide(this, 12));
        }

        description = new EditText(this);
        description.setHint(R.string.report_description_hint);
        description.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        description.setMinLines(4);
        description.setGravity(Gravity.TOP | Gravity.START);
        description.setFilters(new InputFilter[]{new InputFilter.LengthFilter(MAX_DESCRIPTION)});
        page.addView(description, SurveyViews.wide(this, 12));

        joinLog = new CheckBox(this);
        joinLog.setText(R.string.report_join_log);
        joinLog.setChecked(true);
        page.addView(joinLog, SurveyViews.wide(this, 8));

        share = SurveyViews.button(this, R.string.report_share);
        share.setOnClickListener(view -> prepare());
        page.addView(share, SurveyViews.wide(this, 12));

        status = SurveyViews.text(this, "");
        status.setVisibility(View.GONE);
        page.addView(status, SurveyViews.wide(this, 8));
    }

    /** Only a screenshot of T8's own report folder is taken from the extra. */
    @Nullable
    private File ownScreenshot(@Nullable String path) {
        if (path == null) return null;
        final File file = new File(path);
        final File folder = ReportFiles.folder(this);
        return file.isFile() && folder.equals(file.getParentFile()) ? file : null;
    }

    /** The screenshot at half size: enough to recognise the screen, a quarter of the memory. */
    @Nullable
    private static Bitmap preview(@NonNull File file) {
        final BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = 2;
        return BitmapFactory.decodeFile(file.getAbsolutePath(), options);
    }

    /** Reads the log and writes the report off the main thread, then opens the share sheet. */
    private void prepare() {
        share.setEnabled(false);
        showStatus(getString(R.string.report_preparing));
        final boolean withLog = joinLog.isChecked();
        final File shot = screenshot != null && joinScreenshot != null && joinScreenshot.isChecked() ? screenshot : null;
        final String written = description.getText().toString();
        final Context app = getApplicationContext();
        new Thread(() -> {
            final ZonedDateTime at = ZonedDateTime.now();
            final List<String> log = withLog ? LogCapture.ownLog(BugReport.MAX_LOG_LINES) : null;
            final BugReport.Facts facts = ReportFacts.collect(app);
            File report;
            try {
                report = ReportFiles.writeText(app, BugReport.text(facts, at, written, log, shot != null));
            } catch (IOException unwritable) {
                report = null;
            }
            final File reportFile = report;
            final String subject = BugReport.subject(facts);
            final String summary = BugReport.summary(facts, at, written, shot != null);
            T8Context.getHandler().post(() -> {
                if (isFinishing() || isDestroyed()) return;
                share.setEnabled(true);
                if (reportFile == null) {
                    showStatus(getString(R.string.report_unwritable));
                    return;
                }
                status.setVisibility(View.GONE);
                send(subject, summary, reportFile, shot);
            });
        }, "t8-report").start();
    }

    private void send(@NonNull String subject, @NonNull String summary, @NonNull File report, @Nullable File shot) {
        final ArrayList<Uri> uris = new ArrayList<>();
        uris.add(ReportFiles.uri(this, report));
        if (shot != null) uris.add(ReportFiles.uri(this, shot));
        final Intent send;
        if (uris.size() == 1) {
            send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_STREAM, uris.get(0));
        } else {
            send = new Intent(Intent.ACTION_SEND_MULTIPLE);
            send.setType("*/*");
            send.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris);
        }
        send.putExtra(Intent.EXTRA_SUBJECT, subject);
        send.putExtra(Intent.EXTRA_TEXT, summary);
        // the read grant follows the chooser only through the clip data
        final ClipData clip = ClipData.newRawUri(subject, uris.get(0));
        for (int i = 1; i < uris.size(); i++) clip.addItem(new ClipData.Item(uris.get(i)));
        send.setClipData(clip);
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(Intent.createChooser(send, getString(R.string.report_share)));
        } catch (ActivityNotFoundException none) {
            showStatus(getString(R.string.report_no_application));
        }
    }

    private void showStatus(@NonNull String text) {
        status.setText(text);
        status.setVisibility(View.VISIBLE);
    }
}
