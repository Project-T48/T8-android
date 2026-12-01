package com.project_t48.t8.camera;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.SystemClock;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.project_t48.t8.R;
import com.project_t48.t8.design.Ambiance;
import com.project_t48.t8.design.Look;

/**
 * The look of the camera ({@code include_camera_interne}, UI v2 part 5, owner 2026-12-01: « Commandes en
 * micro-cartes »): « Fermer », the flash and the change of camera as round micro-cards of dark glass, readable on any
 * image; the pills Photo / Vidéo (the chosen one touched and bordered by the ambiance); the large round shutter in the
 * ambiance, red while it records, the duration of the recording in a pill above. The behaviour stays in
 * {@code fonctionModificationInterface.camera}; this class only shows its states.
 */
public final class CameraControls {

    /** The ring of the shutter, in dp. */
    private static final int RING_DP = 3;
    /** The opacity of the pills while a recording runs: the mode does not change then. */
    private static final float LOCKED_ALPHA = 0.5f;
    /** The opacity of the ripple of the ambiance. */
    private static final int PRESS_ALPHA = 0x40;

    private CameraControls() {
    }

    /**
     * Lays the glass on the camera whose root is {@code root}, in photo mode, not recording.
     *
     * @param withVideo false where only photos may be taken: the pill Vidéo hides
     */
    public static void dress(@NonNull View root, boolean withVideo) {
        final Look look = Look.of(root.getContext());
        final int icon = look.color(R.color.v2_camera_icon);
        for (int id : new int[]{R.id.close_camera, R.id.selected_media_buttonlight, R.id.selected_media_button_return}) {
            final ImageButton button = root.findViewById(id);
            button.setBackground(look.pressable(look.overCamera(false)));
            button.setImageTintList(ColorStateList.valueOf(icon));
        }
        final TextView duration = root.findViewById(R.id.action_text);
        duration.setBackground(look.overCamera(false));
        duration.setTextColor(icon);
        for (int id : new int[]{R.id.camera_mode_photo, R.id.camera_mode_video}) {
            ((TextView) root.findViewById(id)).setTextColor(icon);
        }
        root.findViewById(R.id.camera_mode_video).setVisibility(withVideo ? View.VISIBLE : View.GONE);
        mode(root, false);
        recording(root, false);
    }

    /** Shows the mode: its pill chosen, the shutter's icon (a camera for a photo, a film camera for a video). */
    public static void mode(@NonNull View root, boolean video) {
        final Look look = Look.of(root.getContext());
        final TextView photo = root.findViewById(R.id.camera_mode_photo);
        final TextView film = root.findViewById(R.id.camera_mode_video);
        photo.setBackground(look.pressable(look.overCamera(!video)));
        film.setBackground(look.pressable(look.overCamera(video)));
        photo.setSelected(!video);
        film.setSelected(video);
        final ImageButton shutter = root.findViewById(R.id.selected_media_button);
        shutter.setImageResource(video ? R.drawable.videocam : R.drawable.camera_alt);
        shutter.setTag(R.id.camera_mode_video, video);
        paintShutter(shutter, false);
    }

    /**
     * Shows whether a video records: the shutter red with the mark of a recording, the pills locked, the duration
     * counted in its pill every second; or the shutter of the mode back, the duration hidden.
     */
    public static void recording(@NonNull View root, boolean recording) {
        final ImageButton shutter = root.findViewById(R.id.selected_media_button);
        if (recording) shutter.setImageResource(R.drawable.rec);
        else shutter.setImageResource(Boolean.TRUE.equals(shutter.getTag(R.id.camera_mode_video))
                ? R.drawable.videocam : R.drawable.camera_alt);
        paintShutter(shutter, recording);
        for (int id : new int[]{R.id.camera_mode_photo, R.id.camera_mode_video}) {
            final View pill = root.findViewById(id);
            pill.setEnabled(!recording);
            pill.setAlpha(recording ? LOCKED_ALPHA : 1f);
        }
        final TextView duration = root.findViewById(R.id.action_text);
        final Object running = duration.getTag(R.id.action_text);
        if (running instanceof Runnable tick) duration.removeCallbacks(tick);
        duration.setTag(R.id.action_text, null);
        if (!recording) {
            duration.setVisibility(View.GONE);
            return;
        }
        final long start = SystemClock.elapsedRealtime();
        final Runnable tick = new Runnable() {
            @Override
            public void run() {
                duration.setText(duration.getContext().getString(R.string.camera_recording,
                        elapsed(SystemClock.elapsedRealtime() - start)));
                duration.postDelayed(this, 1000L);
            }
        };
        duration.setTag(R.id.action_text, tick);
        duration.setVisibility(View.VISIBLE);
        tick.run();
    }

    /** « 0:07 », « 12:30 », « 1:02:03 »: the duration of a recording, from its milliseconds. */
    @NonNull
    static String elapsed(long millis) {
        final long seconds = Math.max(0L, millis / 1000L);
        final long hours = seconds / 3600L;
        final long minutes = seconds / 60L % 60L;
        final long rest = seconds % 60L;
        return hours > 0 ? String.format(java.util.Locale.ROOT, "%d:%02d:%02d", hours, minutes, rest)
                : String.format(java.util.Locale.ROOT, "%d:%02d", minutes, rest);
    }

    /** The shutter: a disc of the ambiance (red while recording) in a white ring, answering the touch. */
    private static void paintShutter(@NonNull ImageButton shutter, boolean recording) {
        final Context context = shutter.getContext();
        final Look look = Look.of(context);
        final int fill = recording ? look.color(R.color.v2_error) : look.ambiance().accent();
        final GradientDrawable disc = new GradientDrawable();
        disc.setShape(GradientDrawable.OVAL);
        disc.setColor(fill);
        disc.setStroke(Math.round(RING_DP * context.getResources().getDisplayMetrics().density),
                look.color(R.color.v2_camera_icon));
        shutter.setBackground(new RippleDrawable(ColorStateList.valueOf(
                Ambiance.withAlpha(look.color(R.color.v2_camera_icon), PRESS_ALPHA)), disc, null));
        shutter.setImageTintList(ColorStateList.valueOf(recording ? look.color(R.color.v2_camera_icon)
                : look.ambiance().onAccent()));
    }
}
