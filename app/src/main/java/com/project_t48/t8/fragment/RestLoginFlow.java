package com.project_t48.t8.fragment;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.Log;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.project_t48.t8.R;
import com.project_t48.t8.client.RestOrders;
import com.projectt48.T7.api.restAccounts;
import com.projectt48.T7.records.loginStep;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

/**
 * La connexion de T8 par T10-rest, de l'email au jeton : second facteur, étape de navigateur (code à saisir sur la
 * page de T10, interrogée jusqu'au bout), ordres en attente (clés de secours, export, effacement).
 *
 * <p>Les appels partent sur un fil à part ; les états reviennent sur le fil principal, où chacun ouvre la boîte de
 * dialogue qui lui va. Les ordres, eux, posent leurs questions depuis le fil de l'appel ({@link RestOrders.Ui}) : une
 * boîte s'ouvre sur le fil principal et le fil de l'appel attend la réponse.
 *
 * <p><strong>Pas encore branché par défaut</strong> ({@link #ENABLED}) : HiF doit d'abord accepter les jetons
 * {@code t10s_} et rendre le profil T8 avec eux (ACCOUNTS.md, étape 2), et T10-rest gagner {@code session/renew}.
 */
public final class RestLoginFlow {

    /** La connexion passe par T10-rest. Faux tant que HiF n'accepte pas les jetons de T10. */
    public static final boolean ENABLED = false;

    private static final String TAG = "RestLoginFlow";
    /** Au-delà, un partage par intention risque de dépasser la taille d'une transaction Android. */
    private static final int MAX_SHARED_EXPORT = 400_000;

    /** Ce que l'écran de connexion fait de la fin du parcours. */
    public interface Listener {

        /** La session est ouverte, son jeton et le jeton de renouvellement sont rangés. */
        void opened();

        /** Le compte vient d'être effacé par un ordre confirmé. */
        void erased();

        /** Refus, panne, abandon ; le motif dans les mots de {@code accounts.login}. */
        void failed(@Nullable String reason);
    }

    private static final ExecutorService CALLS = Executors.newSingleThreadExecutor(runnable -> {
        final Thread thread = new Thread(runnable, "RestLoginFlow");
        thread.setDaemon(true);
        return thread;
    });

    private final Activity activity;
    private final restAccounts rest;
    private final Listener listener;
    private final Handler main = new Handler(Looper.getMainLooper());

    private String email;
    private String password;
    @Nullable
    private AlertDialog browserDialog;
    private volatile boolean stopped;

    public RestLoginFlow(@NonNull Activity activity, @NonNull restAccounts rest, @NonNull Listener listener) {
        this.activity = activity;
        this.rest = rest;
        this.listener = listener;
    }

    /** Première étape : l'email et le mot de passe. */
    public void start(@NonNull String email, @NonNull String password) {
        this.email = email;
        this.password = password;
        call(() -> rest.login(email, password));
    }

    /** Arrête le parcours (écran quitté) : plus d'interrogation, plus de boîte. */
    public void stop() {
        stopped = true;
        main.removeCallbacksAndMessages(null);
        dismissBrowser();
    }

    private void call(@NonNull Supplier<loginStep> request) {
        CALLS.execute(() -> {
            loginStep step;
            try {
                step = request.get();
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
        switch (step.kind()) {
            case OPEN -> listener.opened();
            case OTP_REQUIRED -> askOtp(step);
            case BROWSER -> showBrowser(step);
            // le captcha est passé dans le navigateur : la connexion reprend avec l'identifiant en attente
            case CONTINUE -> call(() -> rest.login(email, password, step.pendingId()));
            case ORDERS -> call(() -> RestOrders.run(rest, step, new DialogUi()));
            case ERASED -> listener.erased();
            case EXPIRED -> listener.failed("pendingExpired");
            case PENDING, SLOW_DOWN -> listener.failed("unreadable"); // seulement en réponse à poll, voir poll()
            case FAILED -> listener.failed(step.failure());
        }
    }

    // ---- second facteur ----

    private void askOtp(@NonNull loginStep step) {
        final EditText code = new EditText(activity);
        code.setInputType(InputType.TYPE_CLASS_NUMBER);
        code.setHint(R.string.rest_login_otp_hint);
        new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.rest_login_otp_title)
                .setMessage(R.string.rest_login_otp_message)
                .setView(code)
                .setCancelable(false)
                .setNegativeButton(R.string.rest_login_cancel, (dialog, which) -> listener.failed("cancelled"))
                .setPositiveButton(R.string.rest_login_otp_send, (dialog, which) -> {
                    final String typed = code.getText().toString().trim();
                    call(() -> rest.verifyOtp(step.pendingId(), typed));
                })
                .show();
    }

    // ---- étape de navigateur ----

    private void showBrowser(@NonNull loginStep step) {
        dismissBrowser();
        final String page = step.verificationUriComplete() != null ? step.verificationUriComplete()
                : step.verificationUri();
        browserDialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.rest_login_browser_title)
                .setMessage(activity.getString(R.string.rest_login_browser_message, step.code(),
                        step.verificationUri()))
                .setCancelable(false)
                .setNegativeButton(R.string.rest_login_cancel, (dialog, which) -> {
                    main.removeCallbacksAndMessages(null);
                    listener.failed("cancelled");
                })
                .setPositiveButton(R.string.rest_login_browser_open, null)
                .show();
        // le bouton ouvre la page sans fermer la boîte : le code reste sous les yeux
        browserDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> open(page));
        schedulePoll(step.pollId(), step.intervalSeconds());
    }

    private void open(@Nullable String page) {
        if (page == null) return;
        try {
            activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(page)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(activity, R.string.rest_login_browser_missing, Toast.LENGTH_LONG).show();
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
                    // T10 demande de ralentir : son nouvel intervalle vaut pour la suite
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

    // ---- ordres en attente ----

    /** Les questions des ordres, posées sur le fil principal pendant que le fil de l'appel attend. */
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
            // rien n'est gardé par l'application : la personne choisit où va l'export (fichiers, courriel, nuage)
            main.post(() -> {
                if (content.length() > MAX_SHARED_EXPORT) {
                    Toast.makeText(activity, R.string.rest_login_export_too_big, Toast.LENGTH_LONG).show();
                    return;
                }
                final Intent send = new Intent(Intent.ACTION_SEND)
                        .setType("application/json")
                        .putExtra(Intent.EXTRA_SUBJECT, activity.getString(R.string.rest_login_export_title))
                        .putExtra(Intent.EXTRA_TEXT, content);
                try {
                    activity.startActivity(Intent.createChooser(send, activity.getString(R.string.rest_login_export_title)));
                } catch (ActivityNotFoundException e) {
                    Toast.makeText(activity, R.string.rest_login_export_failed, Toast.LENGTH_LONG).show();
                }
            });
        }

        @NonNull
        @Override
        public RestOrders.Erasure erasure(@NonNull String order) {
            final int choice = ask(R.string.rest_login_erasure_title,
                    activity.getString(R.string.rest_login_erasure_message, order),
                    R.string.rest_login_erasure_erase, R.string.rest_login_erasure_withdraw,
                    R.string.rest_login_erasure_later);
            if (choice == AlertDialog.BUTTON_NEUTRAL) return RestOrders.Erasure.WITHDRAW;
            if (choice != AlertDialog.BUTTON_POSITIVE) return RestOrders.Erasure.LATER;
            // irréversible : une seconde question avant d'effacer
            final int confirm = ask(R.string.rest_login_erasure_confirm_title,
                    activity.getString(R.string.rest_login_erasure_confirm_message),
                    R.string.rest_login_erasure_confirm_yes, 0, R.string.rest_login_cancel);
            return confirm == AlertDialog.BUTTON_POSITIVE ? RestOrders.Erasure.ERASE : RestOrders.Erasure.LATER;
        }

        /** Ouvre une boîte sur le fil principal et attend le bouton choisi ({@code 0} si l'écran est quitté). */
        private int ask(int title, @NonNull String message, int positive, int neutral, int negative) {
            final AtomicInteger chosen = new AtomicInteger(0);
            final CountDownLatch answered = new CountDownLatch(1);
            main.post(() -> {
                if (stopped || activity.isFinishing()) {
                    answered.countDown();
                    return;
                }
                final MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(activity)
                        .setTitle(title)
                        .setMessage(message)
                        .setCancelable(false)
                        .setPositiveButton(positive, (dialog, which) -> chosen.set(which))
                        .setNegativeButton(negative, (dialog, which) -> chosen.set(which));
                if (neutral != 0) builder.setNeutralButton(neutral, (dialog, which) -> chosen.set(which));
                builder.setOnDismissListener(dialog -> answered.countDown());
                builder.show();
            });
            try {
                answered.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return chosen.get();
        }
    }
}
