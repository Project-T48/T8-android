package com.project_t48.t8.instances;

import android.content.Context;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.OptIn;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.datasource.DefaultDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.ui.PlayerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.project_t48.t8.R;
import com.project_t48.t8.media.MediaAccess;
import com.project_t48.t8.survey.SurveyViews;

/**
 * Plays a video or a sound of a message of another instance (HiF DISCUSSION.md phase 4, owner, 2026-11-17), read on
 * that instance's resource server with the account's session there — the headers {@link InstanceMedia} located —
 * never with the main server's token. A window of its own, the player released when it closes.
 */
public final class InstancePlayer {

    private InstancePlayer() {
    }

    @OptIn(markerClass = UnstableApi.class)
    static void show(@NonNull Context context, @NonNull InstanceMedia.Located located, @NonNull String title) {
        final ExoPlayer player = new ExoPlayer.Builder(context)
                .setMediaSourceFactory(new DefaultMediaSourceFactory(
                        new DefaultDataSource.Factory(context, MediaAccess.httpDataSource(located.headers()))))
                .setAudioAttributes(AudioAttributes.DEFAULT, true)
                .build();
        final PlayerView view = new PlayerView(context);
        view.setPlayer(player);
        view.setUseController(true);
        final FrameLayout frame = new FrameLayout(context);
        frame.addView(view, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                SurveyViews.dp(context, 280)));
        final androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(title)
                .setView(frame)
                .setPositiveButton(R.string.outbox_close, null)
                .setOnDismissListener(closed -> player.release())
                .show();
        player.addListener(new Player.Listener() {
            @Override
            public void onPlayerError(@NonNull PlaybackException error) {
                if (dialog.isShowing()) dialog.setMessage(context.getString(R.string.instance_view_play_failed));
            }
        });
        player.setMediaItem(MediaItem.fromUri(located.url()));
        player.prepare();
        player.play();
    }
}
