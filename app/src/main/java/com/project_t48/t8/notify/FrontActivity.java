package com.project_t48.t8.notify;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.lang.ref.WeakReference;

/**
 * The screen of T8 in front, if any (HiF INTERFACE-V2-PARTIES.md §16, part 10): a short message goes to it as a
 * Material snackbar, whatever context asked for it (a service, the application, a screen that left meanwhile).
 */
public final class FrontActivity implements Application.ActivityLifecycleCallbacks {

    private static volatile WeakReference<Activity> resumed = new WeakReference<>(null);

    private FrontActivity() {
    }

    /** Follows the screens of the process; called once, at its start. */
    public static void install(@NonNull Application application) {
        application.registerActivityLifecycleCallbacks(new FrontActivity());
    }

    /** The screen of T8 the user sees now, {@code null} when T8 is behind another application. */
    @Nullable
    public static Activity get() {
        final Activity activity = resumed.get();
        return activity != null && !activity.isFinishing() && !activity.isDestroyed() ? activity : null;
    }

    @Override
    public void onActivityResumed(@NonNull Activity activity) {
        resumed = new WeakReference<>(activity);
    }

    @Override
    public void onActivityPaused(@NonNull Activity activity) {
        if (resumed.get() == activity) resumed = new WeakReference<>(null);
    }

    @Override
    public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {
    }

    @Override
    public void onActivityStarted(@NonNull Activity activity) {
    }

    @Override
    public void onActivityStopped(@NonNull Activity activity) {
    }

    @Override
    public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {
    }

    @Override
    public void onActivityDestroyed(@NonNull Activity activity) {
        if (resumed.get() == activity) resumed = new WeakReference<>(null);
    }
}
