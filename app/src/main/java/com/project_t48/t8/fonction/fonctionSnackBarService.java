package com.project_t48.t8.fonction;

import android.app.Activity;
import android.content.Context;
import android.graphics.PixelFormat;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.design.Notice;
import com.project_t48.t8.notify.BriefRoute;
import com.project_t48.t8.notify.Channels;
import com.project_t48.t8.notify.FrontActivity;
import com.project_t48.t8.notify.PresenceNotice;

/**
 * The one short message of T8 (HiF INTERFACE-V2-PARTIES.md, part 1): every screen, the bubble and the services say a
 * short thing through here, never through a {@code Toast} or a {@code Snackbar} of their own ({@code V2ResourcesTest}).
 * It takes the v2 glass ({@link Notice}).
 */
public class fonctionSnackBarService {
    /**
     * The Text.
     */
    @NonNull
    private final CharSequence text;
    /**
     * The Duration.
     */
    private final int duration;
    /**
     * The Window manager.
     */
    private final WindowManager windowManager;
    /**
     * The Appplication context.
     */
    @NonNull
    private final Context appplicationContext;
    /**
     * The External callback.
     */
    @Nullable
    private Snackbar.Callback externalCallback;
    /**
     * The Action.
     */
    @Nullable
    private Action action;

    /**
     * Instantiates a new Fonction snack bar service.
     *
     * @param appplicationContext the appplication context
     * @param text                the text
     * @param duration            the duration
     */
    private fonctionSnackBarService(@NonNull final Context appplicationContext, @NonNull CharSequence text, @Snackbar.Duration int duration) {
        this.appplicationContext = appplicationContext;
        this.windowManager = (WindowManager) appplicationContext.getSystemService(Context.WINDOW_SERVICE);
        this.text = text;
        this.duration = duration;
    }

    /**
     * The same, with the text in the resources of {@code applicationContext} (or of the application).
     */
    @NonNull
    public static fonctionSnackBarService make(@Nullable Context applicationContext, @StringRes int text,
                                               @Snackbar.Duration int duration) {
        final Context context = applicationContext != null ? applicationContext : com.project_t48.t8.T8Context.getAppContext();
        return make(context, context.getText(text), duration);
    }

    /**
     * Make fonction snack bar service.
     *
     * @param applicationContext the application context
     * @param text               the text
     * @param duration           the duration
     * @return the fonction snack bar service
     */
    @NonNull
    public static fonctionSnackBarService make(@Nullable Context applicationContext, @Nullable CharSequence text, @Snackbar.Duration int duration) {
        // A screen left between the call and its answer passes a null getContext(), and a missing server message a
        // null text: the banner then failed with a NullPointerException. It is shown through the application, empty
        // at worst.
        final Context context = applicationContext != null ? applicationContext : com.project_t48.t8.T8Context.getAppContext();
        return new fonctionSnackBarService(context, text != null ? text : "", duration);
    }

    /**
     * Show.
     *
     * <p>Where it shows ({@link BriefRoute}; owner, 2026-12-06, part 10: « Bulle seulement »): over the bubble while it
     * runs, with the overlay permission (without it {@code addView} throws a {@code BadTokenException}), even with a
     * screen of T8 in front, since the bubble floats over it (2026-12-07); else in the screen of T8 in front as a
     * Material snackbar, whatever context asked (else in the screen that asked, while it lives); otherwise nowhere,
     * written to Logcat ({@value Channels#TAG}). Never a {@code Toast}.
     */
    public void show() {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            Activity screen = FrontActivity.get();
            if (screen == null && appplicationContext instanceof Activity asking
                    && !asking.isFinishing() && !asking.isDestroyed()) {
                screen = asking;
            }
            final BriefRoute route = BriefRoute.of(screen != null, PresenceNotice.bubbleRuns(),
                    Settings.canDrawOverlays(appplicationContext));
            final boolean shown = switch (route) {
                case SCREEN -> showInActivity(screen);
                case BUBBLE -> showOverlay();
                case NONE -> false;
            };
            if (!shown) Log.i(Channels.TAG, "message court non montré (" + route + ") : " + text);
        });
    }

    /**
     * Sets the message at the bottom of the activity's screen.
     *
     * @return false if the message could not be set there
     */
    private boolean showInActivity(@NonNull Activity activity) {
        try {
            final View content = activity.findViewById(android.R.id.content);
            if (content == null) return false;

            final Snackbar snackbar = Snackbar.make(content, text, duration);
            Notice.dress(snackbar, activity);
            if (externalCallback != null) snackbar.addCallback(externalCallback);
            if (action != null) snackbar.setAction(action.text, action.listener);
            snackbar.show();
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * Sets the first of the two overlay windows; the second follows when it is attached.
     *
     * @return false if the system refused the window
     */
    private boolean showOverlay() {
        try {
            int LAYOUT_FLAG;
            LAYOUT_FLAG = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
            WindowManager.LayoutParams layoutParams = createDefaultLayoutParams(LAYOUT_FLAG, null);
            windowManager.addView(new FrameLayout(appplicationContext) {
                @Override
                protected void onAttachedToWindow() {
                    super.onAttachedToWindow();
                    onRootViewAvailable(this);
                }

            }, layoutParams);
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * On root view available.
     *
     * @param rootView the root view
     */
    private void onRootViewAvailable(@NonNull final FrameLayout rootView) {
        // the mode of the user's choice, as the bubble it is mostly laid over (bug of 2026-12-01: always dark, it brought
        // the dark ambiance over a light bubble, « les 2 couleurs d'ambiance »)
        final CoordinatorLayout snackbarContainer = new CoordinatorLayout(NightMode.frozen(appplicationContext,
                appplicationContext.getResources().getConfiguration().uiMode)) {
            @Override
            public void onAttachedToWindow() {
                super.onAttachedToWindow();
                onSnackbarContainerAttached(rootView, this);
            }
        };
        try {
            windowManager.addView(snackbarContainer, createDefaultLayoutParams(WindowManager.LayoutParams.TYPE_APPLICATION_PANEL, rootView.getWindowToken()));
        } catch (RuntimeException e) {
            // the root window is already laid: it is removed, and the message is only written down (no Toast)
            try {
                windowManager.removeView(rootView);
            } catch (RuntimeException ignored) {
                // already removed
            }
            Log.w(Channels.TAG, "message court par-dessus les autres applications impossible : " + e);
        }
    }

    /**
     * On snackbar container attached.
     *
     * @param rootView          the root view
     * @param snackbarContainer the snackbar container
     */
    private void onSnackbarContainerAttached(@NonNull final View rootView, @NonNull final CoordinatorLayout snackbarContainer) {
        Snackbar snackbar = Snackbar.make(snackbarContainer, text, duration);
        Notice.dress(snackbar, snackbarContainer.getContext());
        snackbar.addCallback(new Snackbar.Callback() {
            @Override
            public void onDismissed(Snackbar snackbar, int event) {
                super.onDismissed(snackbar, event);
                // Clean up (NOTE! This callback can be called multiple times)
                if (snackbarContainer.getParent() != null && rootView.getParent() != null) {
                    windowManager.removeView(snackbarContainer);
                    windowManager.removeView(rootView);
                }
                if (externalCallback != null) {
                    externalCallback.onDismissed(snackbar, event);
                }
            }

            @Override
            public void onShown(Snackbar snackbar) {
                super.onShown(snackbar);
                if (externalCallback != null) {
                    externalCallback.onShown(snackbar);
                }
            }
        });
        if (action != null) {
            snackbar.setAction(action.text, action.listener);
        }
        snackbar.show();
    }

    /**
     * Create default layout params window manager . layout params.
     *
     * @param type        the type
     * @param windowToken the window token
     * @return the window manager . layout params
     */
    @NonNull
    private WindowManager.LayoutParams createDefaultLayoutParams(int type, @Nullable IBinder windowToken) {
        WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams();
        layoutParams.format = PixelFormat.TRANSLUCENT;
        layoutParams.width = WindowManager.LayoutParams.MATCH_PARENT;
        layoutParams.height = WindowManager.LayoutParams.WRAP_CONTENT;
        layoutParams.gravity = GravityCompat.getAbsoluteGravity(Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM, ViewCompat.LAYOUT_DIRECTION_LTR);
        // never the focus: a message laid over the opened bubble must not take the keyboard from its input bar
        layoutParams.flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
        layoutParams.type = type;
        layoutParams.token = windowToken;
        return layoutParams;
    }

    /**
     * Sets callback.
     *
     * @param callback the callback
     * @return the callback
     */
    @NonNull
    public fonctionSnackBarService setCallback(@Nullable Snackbar.Callback callback) {
        this.externalCallback = callback;
        return this;
    }

    /**
     * Sets action.
     *
     * @param text     the text
     * @param listener the listener
     * @return the action
     */
    @NonNull
    public fonctionSnackBarService setAction(CharSequence text, final View.OnClickListener listener) {
        action = new Action(text, listener);
        return this;
    }

    /**
     * The type Action.
     */
    private static class Action {
        /**
         * The Text.
         */
        private final CharSequence text;
        /**
         * The Listener.
         */
        private final View.OnClickListener listener;

        /**
         * Instantiates a new Action.
         *
         * @param text     the text
         * @param listener the listener
         */
        public Action(CharSequence text, View.OnClickListener listener) {
            this.text = text;
            this.listener = listener;
        }
    }
}
