package com.project_t48.t8.fragment;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.client.RestOrders;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.otp.OtpCodeView;
import com.projectt48.T7.api.restAccounts;
import com.projectt48.T7.records.loginStep;

import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

/**
 * T8's login through T10-rest, from the email to the token: second factor, browser step (code to enter on T10's page,
 * polled until the end), pending orders (rescue keys, export, erasure).
 *
 * <p>The calls run on a separate thread; the states come back on the main thread, where each opens the dialog that
 * suits it. The orders, for their part, ask their questions from the call's thread ({@link RestOrders.Ui}): a dialog
 * opens on the main thread and the call's thread waits for the answer.
 *
 * <p>Plugged in by {@link #ENABLED} (ACCOUNTS.md, step 3).
 */
public final class RestLoginFlow {

    /**
     * The login goes through T10-rest (HiF 2.0.0-beta-7 and T10-rest 0.0.172: t10s_ tokens accepted, profile returned
     * by {@code selectUserProfile}, renewal by t10r_). False brings back HiF's login by password.
     */
    public static final boolean ENABLED = true;

    private static final String TAG = com.project_t48.t8.fonction.LoginTrace.TAG;
    /** Beyond this, a share by intent may exceed the size of an Android transaction. */
    private static final int MAX_SHARED_EXPORT = 400_000;

    /** What the login screen does with the end of the path. */
    public interface Listener {

        /** The session is open, its token and the renewal token are stored. */
        void opened();

        /** The account has just been erased by a confirmed order. */
        void erased();

        /** Refusal, failure, abandonment; the reason in the words of {@code accounts.login}. */
        void failed(@Nullable String reason);
    }

    /**
     * Threads on demand: a path of which a question stays open (screen rotated, left) must never block the next one.
     */
    private static final ExecutorService CALLS = Executors.newCachedThreadPool(runnable -> {
        final Thread thread = new Thread(runnable, "RestLoginFlow");
        thread.setDaemon(true);
        return thread;
    });

    private final Activity activity;
    private final restAccounts rest;
    private final Listener listener;
    private final Handler main = new Handler(Looper.getMainLooper());

    /** The length of a T10 code (TOTP_CODE_LENGTH in T10's UserService): six digits. */
    public static final int OTP_LENGTH = 6;

    private String email;
    private String password;
    @Nullable
    private AlertDialog browserDialog;
    /** The open question dialog (code, keys, export, erasure), to be closed if the screen goes away. */
    @Nullable
    private AlertDialog questionDialog;
    /** The answer an order's thread is waiting for; released by {@link #stop()}. */
    @Nullable
    private volatile CountDownLatch waiting;
    private volatile boolean stopped;

    public RestLoginFlow(@NonNull Activity activity, @NonNull restAccounts rest, @NonNull Listener listener) {
        this.activity = activity;
        this.rest = rest;
        this.listener = listener;
    }

    /** First step: the email and the password. */
    public void start(@NonNull String email, @NonNull String password) {
        this.email = email;
        this.password = password;
        com.project_t48.t8.fonction.LoginTrace.step("connexion T10-rest vers "
                + com.project_t48.t8.fonction.fonctionUserPreferences.getBaseUrl());
        call(() -> rest.login(email, password));
    }

    /**
     * Stops the path (screen left, rotated): no more polling, no more dialog, and the thread that was waiting for an
     * answer is released — otherwise it would wait for a dialog destroyed with the screen. The orders stop there,
     * without opening a session.
     */
    public void stop() {
        stopped = true;
        main.removeCallbacksAndMessages(null);
        dismissBrowser();
        if (questionDialog != null) questionDialog.dismiss();
        questionDialog = null;
        final CountDownLatch pending = waiting;
        if (pending != null) pending.countDown();
    }

    private void call(@NonNull Supplier<loginStep> request) {
        CALLS.execute(() -> {
            loginStep step;
            try {
                step = request.get();
            } catch (CancellationException stoppedMeanwhile) {
                // the screen left during a question: nothing to show
                return;
            } catch (RuntimeException e) {
                Log.w(TAG, "appel de T10-rest", e);
                step = loginStep.failed("network");
            }
            final loginStep answer = step;
            main.post(() -> handle(answer));
        });
    }

    private void handle(@NonNull loginStep step) {
        if (stopped || activity.isFinishing()) return;
        // each step in Logcat, never its pendingId, its code nor its address (HiF JOURNAL-CONNEXION.md)
        com.project_t48.t8.fonction.LoginTrace.step(step.kind() == loginStep.Kind.FAILED
                ? "FAILED (" + step.failure() + ")" : step.kind().name());
        switch (step.kind()) {
            case OPEN -> listener.opened();
            case OTP_REQUIRED -> askOtp(step);
            case BROWSER -> showBrowser(step);
            // the captcha was passed in the browser: the login resumes with the pending identifier
            case CONTINUE -> call(() -> rest.login(email, password, step.pendingId()));
            case ORDERS -> call(() -> RestOrders.run(rest, step, new DialogUi()));
            case ERASED -> listener.erased();
            case EXPIRED -> listener.failed("pendingExpired");
            case PENDING, SLOW_DOWN -> listener.failed("unreadable"); // only in answer to poll, see poll()
            case FAILED -> listener.failed(step.failure());
        }
    }

    // ---- second factor ----

    /**
     * The code of the authenticator app, in the owner's boxes ({@link OtpCodeView}): one digit per box, the
     * keyboard moves on by itself, a pasted code fills every box. A whole code is sent at once; the button sends
     * it too, and keeps the box open while the code is not whole.
     */
    private void askOtp(@NonNull loginStep step) {
        final WaveWindow window = WaveWindow.create(activity).title(R.string.rest_login_otp_title)
                .message(R.string.rest_login_otp_message).cancelable(false);
        final OtpCodeView code = new OtpCodeView(window.inflater().getContext());
        code.configure(OTP_LENGTH, 1, false);
        // the keyboard comes up with the box: the code is all there is to do here
        window.add(code).keyboard(code);
        final AlertDialog dialog = window.build();

        // sent once: the last digit and the button may both ask for it
        final AtomicBoolean sent = new AtomicBoolean();
        final Runnable send = () -> {
            final String typed = code.getValue();
            if (typed.length() != OTP_LENGTH || !sent.compareAndSet(false, true)) return;
            dialog.dismiss();
            if (questionDialog == dialog) questionDialog = null;
            call(() -> rest.verifyOtp(step.pendingId(), typed));
        };
        // the button keeps the window open while the code is not whole
        window.action(R.string.rest_login_otp_send, WaveWindow.Kind.MAIN, shown -> send.run());
        window.action(R.string.rest_login_cancel, WaveWindow.Kind.NEUTRAL, shown -> {
            shown.dismiss();
            listener.failed("cancelled");
        });
        window.show("connexion : code du second facteur");
        questionDialog = dialog;
        code.onComplete(typed -> send.run());
        code.focus();
    }

    // ---- browser step ----

    private void showBrowser(@NonNull loginStep step) {
        dismissBrowser();
        final String page = step.verificationUriComplete() != null ? step.verificationUriComplete()
                : step.verificationUri();
        final WaveWindow window = WaveWindow.create(activity).title(R.string.rest_login_browser_title)
                .message(activity.getString(R.string.rest_login_browser_message, step.code(), step.verificationUri()))
                .cancelable(false);
        // the button opens the page without closing the window: the code stays in sight
        window.action(R.string.rest_login_browser_open, WaveWindow.Kind.MAIN, dialog -> open(page));
        window.action(R.string.rest_login_cancel, WaveWindow.Kind.NEUTRAL, dialog -> {
            dialog.dismiss();
            main.removeCallbacksAndMessages(null);
            listener.failed("cancelled");
        });
        browserDialog = window.build();
        window.show("connexion : étape du navigateur");
        schedulePoll(step.pollId(), step.intervalSeconds());
    }

    private void open(@Nullable String page) {
        if (page == null) return;
        try {
            activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(page)));
        } catch (ActivityNotFoundException e) {
            fonctionSnackBarService.make(activity, R.string.rest_login_browser_missing, Snackbar.LENGTH_LONG).show();
        }
    }

    private void schedulePoll(@Nullable String pollId, int seconds) {
        if (pollId == null) {
            dismissBrowser();
            listener.failed("unreadable");
            return;
        }
        main.postDelayed(() -> poll(pollId, seconds), seconds * 1000L);
    }

    private void poll(@NonNull String pollId, int seconds) {
        if (stopped) return;
        CALLS.execute(() -> {
            final loginStep step = rest.poll(pollId);
            main.post(() -> {
                if (stopped) return;
                switch (step.kind()) {
                    case PENDING -> schedulePoll(pollId, seconds);
                    // T10 asks to slow down: its new interval holds for what follows
                    case SLOW_DOWN -> schedulePoll(pollId, Math.max(seconds, step.intervalSeconds()));
                    default -> {
                        dismissBrowser();
                        handle(step);
                    }
                }
            });
        });
    }

    private void dismissBrowser() {
        if (browserDialog != null) browserDialog.dismiss();
        browserDialog = null;
    }

    // ---- pending orders ----

    /** The orders' questions, asked on the main thread while the call's thread waits. */
    private final class DialogUi implements RestOrders.Ui {

        @Override
        public boolean keysNoted(@NonNull List<String> keys) {
            return ask(R.string.rest_login_keys_title,
                    activity.getString(R.string.rest_login_keys_message, String.join("\n", keys)),
                    R.string.rest_login_keys_noted, 0, R.string.rest_login_keys_not_now) == AlertDialog.BUTTON_POSITIVE;
        }

        @Override
        public boolean wantsExport() {
            return ask(R.string.rest_login_export_title, activity.getString(R.string.rest_login_export_message),
                    R.string.rest_login_export_fetch, 0, R.string.rest_login_export_skip) == AlertDialog.BUTTON_POSITIVE;
        }

        @Override
        public void exported(@NonNull String content) {
            // nothing is kept by the application: the person chooses where the export goes (files, email, cloud)
            main.post(() -> {
                if (content.length() > MAX_SHARED_EXPORT) {
                    fonctionSnackBarService.make(activity, R.string.rest_login_export_too_big, Snackbar.LENGTH_LONG).show();
                    return;
                }
                final Intent send = new Intent(Intent.ACTION_SEND)
                        .setType("application/json")
                        .putExtra(Intent.EXTRA_SUBJECT, activity.getString(R.string.rest_login_export_title))
                        .putExtra(Intent.EXTRA_TEXT, content);
                try {
                    activity.startActivity(Intent.createChooser(send, activity.getString(R.string.rest_login_export_title)));
                } catch (ActivityNotFoundException e) {
                    fonctionSnackBarService.make(activity, R.string.rest_login_export_failed, Snackbar.LENGTH_LONG).show();
                }
            });
        }

        @NonNull
        @Override
        public RestOrders.Erasure erasure(@NonNull String order) {
            final int choice = ask(R.string.rest_login_erasure_title,
                    activity.getString(R.string.rest_login_erasure_message, order),
                    R.string.rest_login_erasure_erase, WaveWindow.Kind.DESTRUCTIVE, R.string.rest_login_erasure_withdraw,
                    R.string.rest_login_erasure_later);
            if (choice == AlertDialog.BUTTON_NEUTRAL) return RestOrders.Erasure.WITHDRAW;
            if (choice != AlertDialog.BUTTON_POSITIVE) return RestOrders.Erasure.LATER;
            // irreversible: a second question before erasing
            final int confirm = ask(R.string.rest_login_erasure_confirm_title,
                    activity.getString(R.string.rest_login_erasure_confirm_message),
                    R.string.rest_login_erasure_confirm_yes, WaveWindow.Kind.DESTRUCTIVE, 0, R.string.rest_login_cancel);
            return confirm == AlertDialog.BUTTON_POSITIVE ? RestOrders.Erasure.ERASE : RestOrders.Erasure.LATER;
        }

        /**
         * Opens a dialog on the main thread and waits for the chosen button.
         *
         * @throws CancellationException if the screen has left: the path stops without opening anything
         */
        private int ask(int title, @NonNull String message, int positive, int neutral, int negative) {
            return ask(title, message, positive, WaveWindow.Kind.MAIN, neutral, negative);
        }

        /**
         * The same, the first answer drawn as {@code positiveKind} (erasing is in the error colour).
         */
        private int ask(int title, @NonNull String message, int positive, @NonNull WaveWindow.Kind positiveKind,
                        int neutral, int negative) {
            if (stopped) throw new CancellationException();
            final AtomicInteger chosen = new AtomicInteger(0);
            final CountDownLatch answered = new CountDownLatch(1);
            waiting = answered;
            main.post(() -> {
                if (stopped || activity.isFinishing()) {
                    answered.countDown();
                    return;
                }
                final WaveWindow window = WaveWindow.create(activity).title(title).message(message).cancelable(false);
                window.action(positive, positiveKind, dialog -> {
                    chosen.set(AlertDialog.BUTTON_POSITIVE);
                    dialog.dismiss();
                });
                if (neutral != 0) {
                    window.action(neutral, WaveWindow.Kind.NEUTRAL, dialog -> {
                        chosen.set(AlertDialog.BUTTON_NEUTRAL);
                        dialog.dismiss();
                    });
                }
                window.action(negative, WaveWindow.Kind.NEUTRAL, dialog -> {
                    chosen.set(AlertDialog.BUTTON_NEGATIVE);
                    dialog.dismiss();
                });
                final AlertDialog dialog = window.build();
                dialog.setOnDismissListener(closed -> answered.countDown());
                questionDialog = dialog;
                // refused by Android: no answer, the flow goes on as for a window closed without a choice
                if (window.show("connexion : " + activity.getString(title)) == null) answered.countDown();
            });
            try {
                answered.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new CancellationException();
            } finally {
                waiting = null;
            }
            if (stopped) throw new CancellationException();
            return chosen.get();
        }
    }
}
