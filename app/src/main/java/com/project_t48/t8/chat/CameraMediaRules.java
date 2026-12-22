package com.project_t48.t8.chat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumRefMedia;

/**
 * What the user's circle rule says of a media they want to attach, taken with the camera or chosen in the picker.
 *
 * <p>The rule's values are given by the caller: what is judged here depends neither on the profile nor on the
 * preferences. Two limits, always (owner's decision, 2026-11-13): the <b>size</b> in MB for an image as for a video,
 * and the <b>duration</b> in minutes for a video. HiF applies the same on arrival.
 */
public final class CameraMediaRules {

    /**
     * The decision for a media.
     */
    public enum Verdict {
        /**
         * The media is attached to the message.
         */
        ACCEPTED,
        /**
         * The circle allows this kind of media, but this one exceeds the size or duration permitted.
         */
        TOO_LARGE,
        /**
         * The circle does not allow this kind of media.
         */
        NOT_ALLOWED
    }

    private CameraMediaRules() {
    }

    /**
     * @param mediaType        image or video; any other kind is not allowed
     * @param sizeMb           the media's size in MB, rounded up
     * @param durationMin      a video's duration in minutes, rounded up; ignored for an image
     * @param imageAllowed     the circle allows images
     * @param videoAllowed     the circle allows videos
     * @param sizeLimitMb      the permitted size of a media, in MB
     * @param durationLimitMin the permitted duration of a video, in minutes
     * @param compressImages   images are reduced before sending: their original size no longer matters
     */
    @NonNull
    public static Verdict check(@Nullable enumRefMedia mediaType, long sizeMb, long durationMin,
                                boolean imageAllowed, boolean videoAllowed,
                                long sizeLimitMb, long durationLimitMin, boolean compressImages) {
        final boolean image = mediaType == enumRefMedia.simpleImage;
        final boolean video = mediaType == enumRefMedia.simpleVideo;
        if (!((image && imageAllowed) || (video && videoAllowed))) return Verdict.NOT_ALLOWED;

        if (image) return sizeMb <= sizeLimitMb || compressImages ? Verdict.ACCEPTED : Verdict.TOO_LARGE;
        return sizeMb <= sizeLimitMb && durationMin <= durationLimitMin ? Verdict.ACCEPTED : Verdict.TOO_LARGE;
    }

    /**
     * The extension of a path, dot included (« .jpg »), or an empty string if the file has none. A dot in a folder is
     * not an extension.
     */
    @NonNull
    public static String extensionOf(@NonNull String path) {
        final int dot = path.lastIndexOf('.');
        final int separator = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        return dot > separator ? path.substring(dot) : "";
    }
}
