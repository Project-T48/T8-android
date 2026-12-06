package com.project_t48.t8.notify;

import android.content.Context;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RawRes;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.fonctionUserPreferences;

/**
 * The only place T8 plays a sound (HiF INTERFACE-V2-PARTIES.md §16; owner, 2026-12-06: « Un endroit, coupé par
 * canal »). A sound belongs to the channel of its sort: it does not play when the user turned that channel off in
 * Android, nor when the setting « Son » of T8 is off. One player at a time, released when it ends or when the next
 * one starts, always on the main thread.
 */
public final class Sounds {

    /** What T8 sounds, and the sort of notification it belongs to. */
    public enum Sound {
        /** The stream's session opened (the only « connecté » sound, BULLE-V2 C9). */
        CONNECTED(R.raw.connexion_ws, T8Channel.Kind.STREAM),
        /** The stream ended. */
        LOST(R.raw.echec_ws, T8Channel.Kind.STREAM),
        /** A message of the account went out in a group of the bubble. */
        SENT(R.raw.sendmessage, T8Channel.Kind.GROUP_MESSAGE),
        /** A message came in a group of the bubble. */
        RECEIVED(R.raw.reception_ws, T8Channel.Kind.GROUP_MESSAGE),
        /** A message came on a favourite instance. */
        INSTANCE_RECEIVED(R.raw.reception_ws, T8Channel.Kind.INSTANCE_MESSAGE);

        @RawRes
        private final int raw;
        @NonNull
        private final T8Channel.Kind kind;

        Sound(@RawRes int raw, @NonNull T8Channel.Kind kind) {
            this.raw = raw;
            this.kind = kind;
        }

        @RawRes
        public int raw() {
            return raw;
        }

        /** The sort whose channel, turned off, silences this sound. */
        @NonNull
        public T8Channel.Kind kind() {
            return kind;
        }
    }

    /** Made at the first sound: the rule {@link #plays} is read without Android. */
    @Nullable
    private static Handler main;
    @Nullable
    private static MediaPlayer player;

    private Sounds() {
    }

    /** True when a sound may play: the setting « Son » on and the channel of its sort not turned off. */
    public static boolean plays(boolean setting, boolean channelOn) {
        return setting && channelOn;
    }

    /** Plays {@code sound}, from any thread, unless its channel or the setting « Son » is off. */
    public static void play(@NonNull Context context, @NonNull Sound sound) {
        final Context app = context.getApplicationContext();
        final boolean setting = fonctionUserPreferences.getSon();
        final boolean channel = Channels.on(app, sound.kind());
        if (!plays(setting, channel)) {
            Log.i(Channels.TAG, "son " + sound.name() + " muet : " + (setting ? "canal "
                    + T8Channel.of(sound.kind()).id() + " coupé" : "réglage « Son » coupé"));
            return;
        }
        if (main == null) main = new Handler(Looper.getMainLooper());
        main.post(() -> {
            // the previous player is released and the next created on the same thread: released from another thread
            // while a sound was being created, a player could stay forever
            if (player != null) player.release();
            player = MediaPlayer.create(app, sound.raw());
            if (player == null) return;
            final MediaPlayer started = player;
            started.setOnCompletionListener(done -> {
                done.release();
                if (player == done) player = null;
            });
            started.start();
        });
    }
}
