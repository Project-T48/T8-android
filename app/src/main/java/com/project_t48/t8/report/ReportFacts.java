package com.project_t48.t8.report;

import android.content.Context;
import android.os.Build;
import android.util.DisplayMetrics;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.project_t48.t8.BuildConfig;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.fonction.fonctionUserPreferences;

import java.util.Locale;

/** What the phone and T8 say about themselves when a report is made. */
final class ReportFacts {

    private ReportFacts() {
    }

    /** Reads the settings file (cached): off the main thread. */
    @NonNull
    @WorkerThread
    static BugReport.Facts collect(@NonNull Context context) {
        final DisplayMetrics metrics = context.getResources().getDisplayMetrics();
        final String screen = metrics.widthPixels + "×" + metrics.heightPixels + " à " + metrics.densityDpi + " dpi";
        return new BugReport.Facts(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE,
                Build.MANUFACTURER + " " + Build.MODEL, Build.VERSION.SDK_INT, screen,
                Locale.getDefault().toLanguageTag(), server(), T8Context.session().isStreamOpen(), account());
    }

    @NonNull
    private static String server() {
        try {
            return fonctionUserPreferences.getBaseUrl();
        } catch (RuntimeException unreadable) {
            return "(réglage illisible)";
        }
    }

    @Nullable
    private static String account() {
        try {
            return fonctionUserPreferences.getIdUserCurrent();
        } catch (RuntimeException unreadable) {
            return null;
        }
    }
}
