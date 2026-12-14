package com.project_t48.t8.chat;

import android.content.Context;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Records a voice note (HiF FORMATS.md): AAC in an {@code .m4a} file of the cache, the loudness read every
 * {@value #SAMPLE_MS} ms for the wave. On the display thread; one recording at a time. Every step goes to Logcat
 * ({@code T8Voice}), the owner's rule of 2026-11-23.
 */
public final class VoiceRecorder {

    static final String TAG = "T8Voice";
    /** How often the loudness is read. */
    static final long SAMPLE_MS = 50;
    /** The loudest value {@link MediaRecorder#getMaxAmplitude()} gives. */
    static final int LOUDEST = 32_767;

    /** What a finished recording is. */
    public record Note(@NonNull File file, long durationMs, @NonNull List<Integer> peaks) {
    }

    /** Told while recording, on the display thread. */
    public interface Listener {
        /** Every sample: the time recorded and the last loudness, 0 to 100. */
        void onTick(long elapsedMs, int level);

        /** The limit was reached: the recording stopped by itself. */
        void onLimit();
    }

    private final Context context;
    private final long limitMs;
    private final Listener listener;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<Integer> samples = new ArrayList<>();
    @Nullable
    private MediaRecorder recorder;
    @Nullable
    private File file;
    private long startedAt;
    private long stoppedAfter;

    private final Runnable sampler = new Runnable() {
        @Override
        public void run() {
            final MediaRecorder running = recorder;
            if (running == null) return;
            int amplitude = 0;
            try {
                amplitude = running.getMaxAmplitude();
            } catch (RuntimeException ignored) {
                // a recorder stopped meanwhile: the last sample is 0
            }
            samples.add(amplitude);
            final long elapsed = SystemClock.elapsedRealtime() - startedAt;
            listener.onTick(elapsed, (int) Math.round(Math.sqrt(Math.min(1.0, amplitude / (double) LOUDEST)) * 100));
            if (elapsed >= limitMs) {
                Log.i(TAG, "note vocale arrêtée à la limite de " + limitMs + " ms");
                stop();
                listener.onLimit();
                return;
            }
            handler.postDelayed(this, SAMPLE_MS);
        }
    };

    /** @param limitMs the longest note ({@link MediaFormats#voiceLimitMs}) */
    public VoiceRecorder(@NonNull Context context, long limitMs, @NonNull Listener listener) {
        this.context = context.getApplicationContext();
        this.limitMs = limitMs;
        this.listener = listener;
    }

    public boolean isRecording() {
        return recorder != null;
    }

    /** Starts; false when the microphone could not be opened (busy, refused): the reason is in Logcat. */
    public boolean start() {
        if (recorder != null) return true;
        discard();
        samples.clear();
        final File target = new File(FormatFiles.dir(context), "voice_" + System.currentTimeMillis() + ".m4a");
        final MediaRecorder created = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                ? new MediaRecorder(context) : legacyRecorder();
        try {
            created.setAudioSource(MediaRecorder.AudioSource.MIC);
            created.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            created.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            created.setAudioChannels(1);
            created.setAudioSamplingRate(44_100);
            created.setAudioEncodingBitRate(64_000);
            created.setOutputFile(target.getAbsolutePath());
            created.prepare();
            created.start();
        } catch (IOException | RuntimeException failed) {
            Log.w(TAG, "micro impossible à ouvrir : " + failed);
            created.release();
            //noinspection ResultOfMethodCallIgnored
            target.delete();
            return false;
        }
        recorder = created;
        file = target;
        startedAt = SystemClock.elapsedRealtime();
        stoppedAfter = 0;
        Log.i(TAG, "note vocale commencée (limite " + limitMs + " ms)");
        handler.postDelayed(sampler, SAMPLE_MS);
        return true;
    }

    @SuppressWarnings("deprecation")
    @NonNull
    private static MediaRecorder legacyRecorder() {
        return new MediaRecorder();
    }

    /** Stops the recording; the note is then {@link #note()}. */
    public void stop() {
        handler.removeCallbacks(sampler);
        final MediaRecorder running = recorder;
        if (running == null) return;
        recorder = null;
        stoppedAfter = SystemClock.elapsedRealtime() - startedAt;
        try {
            running.stop();
        } catch (RuntimeException tooShort) {
            // stopped before any sound was written: there is no file to keep
            Log.w(TAG, "note vocale sans contenu : " + tooShort);
            stoppedAfter = 0;
        } finally {
            running.release();
        }
        Log.i(TAG, "note vocale arrêtée après " + stoppedAfter + " ms");
    }

    /** The finished note, or {@code null} when nothing worth sending was recorded. */
    @Nullable
    public Note note() {
        final File recorded = file;
        if (recorder != null || recorded == null || !recorded.isFile()) return null;
        if (stoppedAfter < MediaFormats.VOICE_MIN_MS) return null;
        return new Note(recorded, stoppedAfter, MediaFormats.peaks(samples, LOUDEST));
    }

    /** Stops and throws the file away: the window was closed without sending. */
    public void discard() {
        stop();
        final File recorded = file;
        file = null;
        if (recorded != null && recorded.isFile() && !recorded.delete()) {
            Log.w(TAG, "note vocale abandonnée, fichier resté dans le cache : " + recorded.getName());
        }
    }

    /** The note was handed over: its file is no longer this recorder's to delete. */
    public void handedOver() {
        file = null;
    }
}
