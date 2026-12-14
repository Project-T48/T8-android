package com.project_t48.t8.chat;

import android.annotation.SuppressLint;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.media.MediaMuxer;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;

/**
 * A short loop (HiF FORMATS.md: « 3 à 6 s de vidéo sans son »): the attached video measured, then copied without its
 * sound track — no new encoding, the frames are the author's — to a new {@code .mp4} of the cache that takes its place.
 * Off the display thread. Logcat: {@code T8Loop}.
 */
public final class ShortLoops {

    static final String TAG = "T8Loop";

    private ShortLoops() {
    }

    /** The duration of a video of this phone, in ms; 0 when it cannot be read. */
    public static long durationMs(@NonNull String path) {
        final MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            retriever.setDataSource(path);
            final String time = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            return time == null ? 0 : Long.parseLong(time);
        } catch (RuntimeException unreadable) {
            Log.w(TAG, "durée de la vidéo illisible : " + unreadable);
            return 0;
        } finally {
            try {
                retriever.release();
            } catch (IOException ignored) {
                // nothing more to free
            }
        }
    }

    /**
     * The video without its sound, or {@code null} when it has no video track or cannot be copied (the reason is in
     * Logcat).
     */
    @SuppressLint("WrongConstant")
    @Nullable
    public static File withoutSound(@NonNull File source, @NonNull File cacheDir) {
        final File target = new File(cacheDir, "loop_" + System.currentTimeMillis() + ".mp4");
        final MediaExtractor extractor = new MediaExtractor();
        MediaMuxer muxer = null;
        try {
            extractor.setDataSource(source.getAbsolutePath());
            int videoTrack = -1;
            MediaFormat format = null;
            for (int i = 0; i < extractor.getTrackCount(); i++) {
                final MediaFormat candidate = extractor.getTrackFormat(i);
                final String mime = candidate.getString(MediaFormat.KEY_MIME);
                if (mime != null && mime.startsWith("video/")) {
                    videoTrack = i;
                    format = candidate;
                    break;
                }
            }
            if (videoTrack < 0) {
                Log.w(TAG, "aucune piste vidéo dans " + source.getName());
                return null;
            }
            extractor.selectTrack(videoTrack);
            muxer = new MediaMuxer(target.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            final int written = muxer.addTrack(format);
            if (format.containsKey(MediaFormat.KEY_ROTATION)) {
                muxer.setOrientationHint(format.getInteger(MediaFormat.KEY_ROTATION));
            } else {
                final Integer rotation = rotationOf(source);
                if (rotation != null) muxer.setOrientationHint(rotation);
            }
            muxer.start();
            final int capacity = format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)
                    ? Math.max(format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE), 1 << 20) : 4 << 20;
            final ByteBuffer buffer = ByteBuffer.allocate(capacity);
            final MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            while (true) {
                final int size = extractor.readSampleData(buffer, 0);
                if (size < 0) break;
                info.set(0, size, extractor.getSampleTime(), extractor.getSampleFlags());
                muxer.writeSampleData(written, buffer, info);
                extractor.advance();
            }
            muxer.stop();
            Log.i(TAG, "boucle sans son écrite : " + source.length() + " → " + target.length() + " octets");
            return target;
        } catch (IOException | RuntimeException failed) {
            Log.w(TAG, "boucle impossible à copier sans son : " + failed);
            //noinspection ResultOfMethodCallIgnored
            target.delete();
            return null;
        } finally {
            extractor.release();
            if (muxer != null) {
                try {
                    muxer.release();
                } catch (RuntimeException ignored) {
                    // already stopped or failed
                }
            }
        }
    }

    /** The rotation the file's header gives, when the track format does not carry it. */
    @Nullable
    private static Integer rotationOf(@NonNull File source) {
        final MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            retriever.setDataSource(source.getAbsolutePath());
            final String rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION);
            return rotation == null ? null : Integer.parseInt(rotation);
        } catch (RuntimeException unreadable) {
            return null;
        } finally {
            try {
                retriever.release();
            } catch (IOException ignored) {
                // nothing more to free
            }
        }
    }
}
