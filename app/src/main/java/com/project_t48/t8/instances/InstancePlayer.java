package com.project_t48.t8.instances;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.OptIn;
import androidx.appcompat.app.AlertDialog;
import androidx.core.widget.TextViewCompat;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.datasource.DefaultDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.ui.PlayerView;

import com.project_t48.t8.R;
import com.project_t48.t8.design.WaveWindow;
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
        final WaveWindow window = WaveWindow.create(context).title(title);
        final PlayerView view = new PlayerView(context);
        view.setPlayer(player);
        view.setUseController(true);
        final FrameLayout frame = new FrameLayout(context);
        frame.addView(view, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                SurveyViews.dp(context, 280)));
        window.add(frame);
        // said under the player when it fails
        final TextView failed = new TextView(window.inflater().getContext());
        TextViewCompat.setTextAppearance(failed, R.style.TextAppearance_T8_V2_Body);
        failed.setText(R.string.instance_view_play_failed);
        failed.setVisibility(View.GONE);
        window.add(failed);
        window.action(R.string.outbox_close, WaveWindow.Kind.NEUTRAL, null);
        final AlertDialog dialog = window.build();
        dialog.setOnDismissListener(closed -> player.release());
        if (window.show("instance : lecture d'un média") == null) {
            player.release();
            return;
        }
        player.addListener(new Player.Listener() {
            @Override
            public void onPlayerError(@NonNull PlaybackException error) {
                if (dialog.isShowing()) failed.setVisibility(View.VISIBLE);
            }
        });
        player.setMediaItem(MediaItem.fromUri(located.url()));
        player.prepare();
        player.play();
    }
}
