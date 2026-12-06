package com.project_t48.t8.notify;

import android.app.NotificationManager;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import com.project_t48.t8.R;

import java.util.List;

/**
 * The channels of T8 in the Android notification bar (HiF INTERFACE-V2-PARTIES.md §16, part 10; owner, 2026-12-06:
 * « Cinq + permanente »): what a user may want to turn off, plus the permanent notification. Seven channels of the
 * earlier versions become these six; every notification of T8 says its sort ({@link Kind}) and gets its channel here,
 * never a channel of its own. Pure.
 */
public enum T8Channel {
    /** The permanent notification: the state of the connection, the bubble, their buttons. Silent. */
    PRESENCE("t8_presence", R.string.channel_presence, R.string.channel_presence_about,
            NotificationManager.IMPORTANCE_LOW),
    /** The messages of the groups, of the favourite instances and of the ephemeral group. */
    MESSAGES("t8_messages", R.string.channel_messages, R.string.channel_messages_about,
            NotificationManager.IMPORTANCE_DEFAULT),
    /** The requests for the private groups and their answers. */
    REQUESTS("t8_requests", R.string.channel_requests, R.string.channel_requests_about,
            NotificationManager.IMPORTANCE_DEFAULT),
    /** The events: reminders, registrations asked, decisions. */
    EVENTS("t8_events", R.string.channel_events, R.string.channel_events_about,
            NotificationManager.IMPORTANCE_DEFAULT),
    /** The server: maintenance, capacity. */
    SERVER("t8_server", R.string.channel_server, R.string.channel_server_about, NotificationManager.IMPORTANCE_HIGH),
    /** The files being sent, and the sendings that failed. Silent. */
    UPLOADS("t8_uploads", R.string.channel_uploads, R.string.channel_uploads_about,
            NotificationManager.IMPORTANCE_LOW);

    /** What T8 has to tell outside of itself. */
    public enum Kind {
        /** The state of the stream (connected, slow, cut). */
        STREAM,
        /** The bubble running, its groups. */
        BUBBLE,
        /** A message in a group of the bubble (only its sound: the bubble shows the message itself). */
        GROUP_MESSAGE,
        /** A message of a favourite instance. */
        INSTANCE_MESSAGE,
        /** A message of the ephemeral group. */
        EPHEMERAL_MESSAGE,
        /** A request for a private group, or its answer. */
        GROUP_REQUEST,
        /** A reminder, a registration asked or decided for an event. */
        EVENT,
        /** A maintenance of the server. */
        MAINTENANCE,
        /** The server full, or free again. */
        CAPACITY,
        /** A file being sent, or a sending that failed. */
        UPLOAD
    }

    /**
     * The channels of the versions before part 10: deleted once, so the settings of Android only show the six above.
     * Never reuse one of these ids.
     */
    public static final List<String> RETIRED = List.of("t8_937", "t8_003", "t8_upload", "server_maintenance",
            "event_reminders", "instances", "t8.groups");

    @NonNull
    private final String id;
    @StringRes
    private final int name;
    @StringRes
    private final int about;
    private final int importance;

    T8Channel(@NonNull String id, @StringRes int name, @StringRes int about, int importance) {
        this.id = id;
        this.name = name;
        this.about = about;
        this.importance = importance;
    }

    /** The channel a sort of notification goes to. */
    @NonNull
    public static T8Channel of(@NonNull Kind kind) {
        return switch (kind) {
            case STREAM, BUBBLE -> PRESENCE;
            case GROUP_MESSAGE, INSTANCE_MESSAGE, EPHEMERAL_MESSAGE -> MESSAGES;
            case GROUP_REQUEST -> REQUESTS;
            case EVENT -> EVENTS;
            case MAINTENANCE, CAPACITY -> SERVER;
            case UPLOAD -> UPLOADS;
        };
    }

    @NonNull
    public String id() {
        return id;
    }

    @StringRes
    public int label() {
        return name;
    }

    @StringRes
    public int about() {
        return about;
    }

    /** The importance given when the channel is created; afterwards only the user changes it. */
    public int importance() {
        return importance;
    }
}
