package com.project_t48.t8.chat;

import androidx.appcompat.app.AlertDialog;
import android.content.Context;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityPermission;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.function.Consumer;

/**
 * The window that records a sound (HiF FORMATS.md): a voice note, or the sound of a slideshow. The microphone is
 * asked first; « Enregistrer » starts, « Arrêter » stops, « Envoyer » / « Joindre » hands the note over. Closed any
 * other way, the recording is thrown away.
 */
public final class VoiceWindow {

    private VoiceWindow() {
    }

    /**
     * @param limitMs the longest sound ({@link MediaFormats#voiceLimitMs})
     * @param title   what is recorded
     * @param done    the label of the action that hands the note over
     * @param onNote  the note, on the display thread
     */
    public static void open(@NonNull Context context, long limitMs, @StringRes int title, @StringRes int done,
                            @NonNull Consumer<VoiceRecorder.Note> onNote) {
        activityPermission.ensure(context, activityPermission.Kind.MICROPHONE,
                () -> show(context, limitMs, title, done, onNote));
    }

    private static void show(@NonNull Context context, long limitMs, @StringRes int title, @StringRes int done,
                             @NonNull Consumer<VoiceRecorder.Note> onNote) {
        final WaveWindow window = WaveWindow.create(context).title(title).cancelable(false);
        final Context themed = window.inflater().getContext();
        final LinearLayout body = new LinearLayout(themed);
        body.setOrientation(LinearLayout.VERTICAL);
        final WaveBars bars = new WaveBars(themed, Look.of(context).ambiance().accent());
        body.addView(bars, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, px(context, 72)));
        final TextView clock = new TextView(themed);
        clock.setGravity(Gravity.CENTER);
        clock.setTextAppearance(R.style.TextAppearance_T8_V2_Body);
        clock.setText(context.getString(R.string.format_voice_clock, MediaFormats.clock(0), MediaFormats.clock(limitMs)));
        body.addView(clock);
        window.add(body);

        // the last levels heard, scrolling in from the right while recording
        final Deque<Integer> live = new ArrayDeque<>();
        final Button[] buttons = new Button[2];
        final VoiceRecorder[] self = new VoiceRecorder[1];
        final VoiceRecorder recorder = new VoiceRecorder(context, limitMs, new VoiceRecorder.Listener() {
            @Override
            public void onTick(long elapsedMs, int level) {
                live.addLast(level);
                while (live.size() > com.projectt48.T6.model.format.modelVoiceWave.PEAKS) live.removeFirst();
                bars.setPeaks(new ArrayList<>(live));
                clock.setText(context.getString(R.string.format_voice_clock, MediaFormats.clock(elapsedMs),
                        MediaFormats.clock(limitMs)));
            }

            @Override
            public void onLimit() {
                stopped(context, buttons, bars, self[0]);
            }
        });
        self[0] = recorder;
        buttons[0] = window.action(R.string.format_voice_record, WaveWindow.Kind.MAIN, shown -> {
            if (recorder.isRecording()) {
                recorder.stop();
                stopped(context, buttons, bars, recorder);
            } else if (recorder.start()) {
                live.clear();
                buttons[0].setText(R.string.format_voice_stop);
                buttons[1].setEnabled(false);
            } else {
                clock.setText(R.string.format_voice_failed);
            }
        });
        buttons[1] = window.action(done, WaveWindow.Kind.NEUTRAL, shown -> {
            final VoiceRecorder.Note note = recorder.note();
            if (note == null) {
                clock.setText(R.string.format_voice_too_short);
                return;
            }
            recorder.handedOver();
            shown.dismiss();
            onNote.accept(note);
        });
        buttons[1].setEnabled(false);
        window.action(R.string.format_cancel, WaveWindow.Kind.NEUTRAL, null);
        final AlertDialog dialog = window.show("format : enregistrement d'un son");
        // closed without handing the note over: the microphone stops, the file goes
        if (dialog != null) dialog.setOnDismissListener(gone -> recorder.discard());
        else recorder.discard();
    }

    /** The recording stopped: the whole wave shows, and the note may leave. */
    private static void stopped(@NonNull Context context, @NonNull Button[] buttons, @NonNull WaveBars bars,
                                @androidx.annotation.Nullable VoiceRecorder recorder) {
        buttons[0].setText(R.string.format_voice_again);
        buttons[1].setEnabled(true);
        if (recorder != null) {
            final VoiceRecorder.Note note = recorder.note();
            if (note != null) bars.setPeaks(note.peaks());
        }
    }

    private static int px(@NonNull Context context, int dp) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp,
                context.getResources().getDisplayMetrics()));
    }
}
