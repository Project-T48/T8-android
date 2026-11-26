package com.project_t48.t8.client;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T7.host.Journal;

/** T7's journal in Logcat, with the tags T7 gives ({@code T7-http}, {@code T7-stream}…). */
public final class LogcatJournal implements Journal {

    @Override
    public void log(@NonNull Level level, @NonNull String tag, @NonNull String message, @Nullable Throwable error) {
        try {
            switch (level) {
                case DEBUG -> Log.d(tag, message, error);
                case INFO -> Log.i(tag, message, error);
                case WARN -> Log.w(tag, message, error);
                case ERROR -> Log.e(tag, message, error);
            }
        } catch (RuntimeException noAndroid) {
            // a test on the JVM has no Logcat: the line is lost, the call goes on
        }
    }
}
