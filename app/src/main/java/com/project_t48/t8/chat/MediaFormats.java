package com.project_t48.t8.chat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.model.format.enumMessageFormat;
import com.projectt48.T6.model.format.modelVoiceWave;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The pure rules of the media batch of the formats (HiF FORMATS.md step 3): before/after, annotated photo, voice
 * note, sound slideshow, short loop. No Android here: the tests read them on the JVM.
 */
public final class MediaFormats {

    /** The shortest loop, in ms (FORMATS.md §1: « 3 à 6 s »). */
    public static final long LOOP_MIN_MS = 3_000;
    /** The longest loop, in ms, when the master HiF does not say it (its setting: 3 to 6 s, HiF beta-133). */
    public static final long LOOP_MAX_MS = 6_000;
    /** What the measure of a video may miss the bounds of a loop by (a few frames). */
    static final long LOOP_TOLERANCE_MS = 250;
    /** The shortest voice note worth sending; a touch by mistake makes none. */
    public static final long VOICE_MIN_MS = 1_000;
    /**
     * The longest a photo of a slideshow stays when the sound is long (when the master HiF does not say it: its setting
     * is 4 to 8 s, HiF beta-133), and the shortest when it is short.
     */
    static final long SLIDE_MAX_MS = 8_000;
    static final long SLIDE_MIN_MS = 1_500;

    private MediaFormats() {
    }

    /** Does a video of this duration make a short loop? */
    public static boolean loopFits(long durationMs) {
        return loopFits(durationMs, (int) (LOOP_MAX_MS / 1000));
    }

    /** The same under the master's longest loop, in seconds (0 or less: {@link #LOOP_MAX_MS}). */
    public static boolean loopFits(long durationMs, int maxSeconds) {
        final long max = maxSeconds > 0 ? Math.max(LOOP_MIN_MS, maxSeconds * 1000L) : LOOP_MAX_MS;
        return durationMs >= LOOP_MIN_MS - LOOP_TOLERANCE_MS && durationMs <= max + LOOP_TOLERANCE_MS;
    }

    /**
     * The longest voice note the author may send: the circle's media duration (whole minutes), never above what the
     * master HiF sets (owner, 2026-12-14: « fixée par le HiF master »); 0 when the circle allows no sound.
     *
     * @param masterSeconds the master's setting, read on its card at start ({@code instanceContents.voiceNoteSeconds})
     */
    public static long voiceLimitMs(long circleMinutes, int masterSeconds) {
        if (circleMinutes <= 0 || masterSeconds <= 0) return 0;
        return Math.min(masterSeconds * 1_000L, circleMinutes * 60_000L);
    }

    /**
     * The {@value modelVoiceWave#PEAKS} peaks of a wave, 0 to 100, from the loudness read while recording (any number
     * of samples, any scale; {@code 32767} is the loudest {@code MediaRecorder.getMaxAmplitude} gives). Each peak is
     * the loudest sample of its share of the recording, on a square-root scale so a quiet voice still shows.
     */
    @NonNull
    public static List<Integer> peaks(@NonNull List<Integer> samples, int loudest) {
        final List<Integer> peaks = new ArrayList<>(modelVoiceWave.PEAKS);
        final int top = Math.max(1, loudest);
        for (int i = 0; i < modelVoiceWave.PEAKS; i++) {
            if (samples.isEmpty()) {
                peaks.add(0);
                continue;
            }
            final int from = (int) ((long) i * samples.size() / modelVoiceWave.PEAKS);
            final int to = Math.max(from + 1, (int) ((long) (i + 1) * samples.size() / modelVoiceWave.PEAKS));
            int max = 0;
            for (int j = from; j < Math.min(to, samples.size()); j++) {
                final Integer sample = samples.get(j);
                if (sample != null) max = Math.max(max, Math.abs(sample));
            }
            final double share = Math.min(1.0, (double) max / top);
            peaks.add((int) Math.round(Math.sqrt(share) * 100));
        }
        return peaks;
    }

    /**
     * Which photo of a slideshow shows at this point of its sound: the sound shared evenly between the photos, each
     * staying between {@link #SLIDE_MIN_MS} and {@link #SLIDE_MAX_MS}; past the last, the photos start again.
     *
     * @param durationMs the sound's duration; unknown (0 or less): each photo stays {@link #SLIDE_MAX_MS} / 2
     */
    public static int slideAt(long positionMs, long durationMs, int photos) {
        return slideAt(positionMs, durationMs, photos, 0);
    }

    /** The same under the master's longest slide, in seconds (0 or less: {@link #SLIDE_MAX_MS}). */
    public static int slideAt(long positionMs, long durationMs, int photos, int maxSeconds) {
        if (photos <= 1) return 0;
        final long each = slideMs(durationMs, photos, maxSeconds > 0 ? maxSeconds * 1000L : SLIDE_MAX_MS);
        return (int) ((Math.max(0, positionMs) / each) % photos);
    }

    /** How long each photo of a slideshow stays. */
    static long slideMs(long durationMs, int photos, long maxMs) {
        final long max = Math.max(SLIDE_MIN_MS, maxMs);
        if (durationMs <= 0) return max / 2;
        final long even = durationMs / Math.max(1, photos);
        return Math.max(SLIDE_MIN_MS, Math.min(max, even));
    }

    /** A duration as the reader reads it: « 0:42 », « 4:05 ». */
    @NonNull
    public static String clock(long durationMs) {
        final long seconds = Math.max(0, (durationMs + 500) / 1000);
        return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }

    /**
     * The form the attached media keep: the one chosen when they still are what it carries (before then after, one
     * photo, photos then one sound, one video), else the classic one, to which a veil or a single view still apply.
     */
    @NonNull
    public static enumMessageFormat keptFor(@Nullable enumMessageFormat chosen, @NonNull List<enumRefMedia> media) {
        if (chosen == null || chosen == enumMessageFormat.textCard) return enumMessageFormat.classic;
        return chosen.carries(media) ? chosen : enumMessageFormat.classic;
    }

    /**
     * What the attachments must be before a form can be chosen; {@code null} when they already fit.
     *
     * @param circleMedia the circle's number of media of a message: a slideshow keeps one for its sound
     */
    @Nullable
    public static Need need(@NonNull enumMessageFormat kind, @NonNull List<enumRefMedia> media, int circleMedia) {
        final long images = media.stream().filter(type -> type == enumRefMedia.simpleImage).count();
        final long videos = media.stream().filter(type -> type == enumRefMedia.simpleVideo).count();
        return switch (kind) {
            case beforeAfter -> images == 2 && media.size() == 2 ? null : Need.TWO_PHOTOS;
            case annotated -> images == 1 && media.size() == 1 ? null : Need.ONE_PHOTO;
            case shortLoop -> videos == 1 && media.size() == 1 ? null : Need.ONE_VIDEO;
            // the sound comes after, recorded: only the photos are needed first
            case soundSlideshow -> images >= 1 && images == media.size()
                    && images <= slideshowPhotos(circleMedia) ? null : Need.PHOTOS;
            default -> null;
        };
    }

    /**
     * The most photos a slideshow carries: the circle's number of media of a message, less the sound (owner,
     * 2026-12-14: the circle's rule, never a ceiling of the format). HiF checks the same at insertMessage.
     */
    public static int slideshowPhotos(int circleMedia) {
        return Math.max(0, circleMedia - 1);
    }

    /** What is missing among the attachments for a form. */
    public enum Need {
        TWO_PHOTOS, ONE_PHOTO, ONE_VIDEO, PHOTOS
    }
}
