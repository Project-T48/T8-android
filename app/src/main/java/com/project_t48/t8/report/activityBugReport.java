package com.project_t48.t8.report;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;

import com.google.android.material.chip.ChipGroup;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.design.ActionButton;
import com.project_t48.t8.design.Backdrop;
import com.project_t48.t8.design.EdgeField;
import com.project_t48.t8.design.GlassViews;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.T9Switch;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T7.net.ServerAddress;

import java.io.File;
import java.io.IOException;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * « Signaler un problème » (owner, 2026-11-16): the screenshot taken by a shake (if any), what happened, the end of
 * T8's log with its secrets masked, and the facts a bug needs (version, device, server, time). Everything leaves by
 * Android's share sheet, to the application and the person the user chooses: T8 itself sends nothing.
 *
 * <p>v2 (HiF INTERFACE-V2-PARTIES.md, part 9; owner, 2026-12-01: « Capture encadrée + interrupteurs »): on the page of
 * the web, a glass card: the screenshot in a glass frame, what happened in a T9 field, what is joined as T9 switches,
 * the facts the report says as chips; « Partager le rapport » under it. What leaves does not change.
 */
public class activityBugReport extends activityBase {

    private static final String EXTRA_SCREENSHOT = "screenshot";

    @Nullable
    private File screenshot;
    @Nullable
    private SwitchCompat joinScreenshot;
    private SwitchCompat joinLog;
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

        Backdrop.install(this,this.getWindow().getDecorView(), true);
        setContentView(R.layout.activity_bug_report);
        final Look look = Look.of(this);
        findViewById(R.id.report_title).setBackground(look.micro(true));
        ((TextView) findViewById(R.id.report_help)).setTextColor(look.color(R.color.v2_text_secondary));
        findViewById(R.id.report_card).setBackground(look.card(false));

        if (screenshot != null) {
            final ImageView preview = findViewById(R.id.report_screenshot);
            preview.setBackground(look.frame(getResources().getDimension(R.dimen.v2_radius_card), false));
            preview.setClipToOutline(true);
            final Bitmap picture = preview(screenshot);
            if (picture != null) preview.setImageBitmap(picture);
            preview.setVisibility(View.VISIBLE);
            joinScreenshot = findViewById(R.id.report_join_screenshot);
            T9Switch.dress(joinScreenshot);
            joinScreenshot.setVisibility(View.VISIBLE);
        } else {
            final TextView none = findViewById(R.id.report_no_screenshot);
            none.setBackground(look.micro(false));
            none.setText(fonctionUserPreferences.isShakeReport() ? R.string.report_no_screenshot_shake
                    : R.string.report_no_screenshot_setting);
            none.setVisibility(View.VISIBLE);
        }

        description = findViewById(R.id.report_description);
        EdgeField.dress(description);
        joinLog = findViewById(R.id.report_join_log);
        T9Switch.dress(joinLog);

        share = findViewById(R.id.report_share);
        ActionButton.dress(share, WaveWindow.Kind.MAIN);
        share.setOnClickListener(view -> prepare());

        status = findViewById(R.id.report_status);
        status.setBackground(look.micro(false));

        showFacts();
    }

    /** The facts the report says (the settings file is read off the main thread), as chips. */
    private void showFacts() {
        final Context app = getApplicationContext();
        new Thread(() -> {
            final BugReport.Facts facts = ReportFacts.collect(app);
            T8Context.getHandler().post(() -> {
                if (isFinishing() || isDestroyed()) return;
                final ChipGroup chips = GlassViews.chips(this, List.of(
                        getString(R.string.report_fact_version, facts.versionName(), facts.versionCode()),
                        getString(R.string.report_fact_device, facts.device(), facts.sdk()),
                        ServerAddress.authority(facts.server())));
                if (chips == null) return;
                ((ViewGroup) findViewById(R.id.report_facts)).addView(chips);
                findViewById(R.id.report_facts_label).setVisibility(View.VISIBLE);
            });
        }, "t8-report-facts").start();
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
