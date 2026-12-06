package com.project_t48.t8.shell;

import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.fonctionProtectedUser;
import com.project_t48.t8.service.serviceStartWebSocket;
import com.project_t48.t8.session.ChatSession;
import com.project_t48.t8.webSocket.webSocketHiF;
import com.projectt48.T6.enums.enumWs;

/**
 * The state pill of the global service, in the top bar of the main screen (HiF INTERFACE-V2-PARTIES.md, part 3;
 * owner, 2026-11-30: « Pastille en haut, G3 corrigé »): a dot and a word, the state decided by {@link ServiceUiState}.
 * A touch opens a bottom panel: what the state means and what can be done (restart, stop, or wait).
 *
 * <p>G3: the state is read again every {@link #REFRESH_MS} while the screen is shown, because T7 says nothing when its
 * retries start or stop; each change is written to Logcat (tag {@value #TAG}) with the facts it was read from. Everything
 * happens on the UI thread.
 */
public final class ServiceStatePill {

    /** The tag of the journal of the pill. */
    public static final String TAG = "T8Service";
    /** How often the state is read again while the screen is shown. */
    static final long REFRESH_MS = 2_000L;

    private final TextView pill;
    @NonNull
    private final ChatSession session;
    private final Look look;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable refresh = new Runnable() {
        @Override
        public void run() {
            show(null);
            handler.postDelayed(this, REFRESH_MS);
        }
    };
    @Nullable
    private ServiceUiState shown;

    public ServiceStatePill(@NonNull TextView pill, @NonNull ChatSession session) {
        this.pill = pill;
        this.session = session;
        look = Look.of(pill.getContext());
        pill.setBackground(look.micro(true));
        pill.setOnClickListener(v -> openPanel());
    }

    /** The screen is shown: the state is followed, and a failure nothing took back is restarted. */
    public void start() {
        handler.removeCallbacks(refresh);
        restartAfterFailure();
        handler.post(refresh);
    }

    /**
     * Back in front on a failure nothing takes back: the stream restarts by itself, as the button « Relancer » does
     * (bug of 2026-12-06). T7 1.14.0 tries again in every other case; this is the net for what is left.
     */
    private void restartAfterFailure() {
        final ServiceUiState.Facts facts = facts(session);
        final ServiceUiState state = ServiceUiState.of(facts);
        if (!ServiceUiState.restartsInFront(state, com.project_t48.t8.fonction.fonctionUserPreferences.isStartWebSocket())) {
            return;
        }
        Log.i(TAG, "retour au premier plan sur un échec que rien ne reprend (fin gardée " + facts.lastEnd()
                + ", service " + facts.serviceRunning() + ") : relance automatique du flux");
        restartService("le retour au premier plan");
    }

    /** The screen is hidden: nothing is read any more. */
    public void stop() {
        handler.removeCallbacks(refresh);
    }

    /**
     * Reads the state again and shows it.
     *
     * @param exit the end the stream just announced, or {@code null} when the screen only reads the state again
     */
    public void show(@Nullable enumWs exit) {
        final boolean ready = session.isStreamOpen();
        final boolean retrying = webSocketHiF.isRetrying();
        ServiceEnds.announced(exit);
        if (ready) ServiceEnds.forget();
        // closing the stream follows an end announced, never the display of the pill; a retried loss is no end (D7)
        if (ServiceUiState.mustCloseStream(ready, exit, retrying)) webSocketHiF.disconnect();
        final ServiceUiState.Facts facts = facts(session);
        bind(ServiceUiState.of(facts), facts, exit);
    }

    /**
     * The facts of the state, read without changing anything: the pill and the permanent notification (part 10)
     * read the same state.
     */
    @NonNull
    public static ServiceUiState.Facts facts(@NonNull ChatSession session) {
        final ServiceUiState.Facts awaited = new ServiceUiState.Facts(session.isStreamOpen(), webSocketHiF.keysRefused(),
                webSocketHiF.isRetrying(), ServiceEnds.last(), serviceRunning());
        return new ServiceUiState.Facts(awaited.ready(), awaited.keysRefused(), awaited.retrying(), awaited.lastEnd(),
                awaited.serviceRunning(), ServiceWait.read(awaited.waiting(), android.os.SystemClock.elapsedRealtime()));
    }

    private void bind(@NonNull ServiceUiState state, @NonNull ServiceUiState.Facts facts, @Nullable enumWs exit) {
        if (state != shown) {
            Log.i(TAG, "pastille : " + (shown == null ? "—" : shown.name()) + " → " + state.name() + " (fin annoncée "
                    + exit + ", gardée " + facts.lastEnd() + ", flux prêt " + facts.ready() + ", reprise "
                    + facts.retrying() + ", clés refusées " + facts.keysRefused() + ", service " + facts.serviceRunning()
                    + ", attente " + facts.waitingMs() / 1000 + " s, flux T7 ouvert " + session.isStreamOpen() + ")");
        }
        shown = state;
        pill.setText(label(state));
        pill.setCompoundDrawablesRelativeWithIntrinsicBounds(dot(state), null, null, null);
        pill.setContentDescription(pill.getContext().getString(R.string.state_pill_description,
                pill.getContext().getString(label(state))));
    }

    /** The dot of a state: green connected, the ambiance while it waits, red when it failed, grey when stopped. */
    @NonNull
    private GradientDrawable dot(@NonNull ServiceUiState state) {
        final int color = switch (state) {
            case CONNECTED -> look.color(R.color.v2_wave_green);
            case CONNECTING, RECONNECTING -> look.ambiance().accent();
            case KEYS_UNAVAILABLE, STALLED, FAILED -> look.color(R.color.v2_error_edge);
            case STOPPED -> look.color(R.color.v2_text_secondary);
        };
        final int size = pill.getResources().getDimensionPixelSize(R.dimen.v2_space_s);
        final GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(color);
        dot.setSize(size, size);
        return dot;
    }

    /** The word of the pill: the same as the title of the permanent notification. */
    @StringRes
    static int label(@NonNull ServiceUiState state) {
        return com.project_t48.t8.notify.PresenceRules.title(state);
    }

    @StringRes
    static int detail(@NonNull ServiceUiState state) {
        return com.project_t48.t8.notify.PresenceRules.detail(state);
    }

    /** The panel of the pill: what the state means; restart a stream that is down, stop one that runs. */
    private void openPanel() {
        show(null);
        final ServiceUiState state = shown;
        if (state == null) return;
        final Context context = pill.getContext();
        final WaveWindow window = WaveWindow.sheet(context).title(label(state)).message(detail(state));
        if (state.offersRestart()) {
            window.action(state == ServiceUiState.STALLED ? R.string.state_action_retry : R.string.state_action_restart,
                    WaveWindow.Kind.MAIN, dialog -> {
                dialog.dismiss();
                restart();
            });
        } else if (state == ServiceUiState.CONNECTED) {
            window.action(R.string.state_action_stop, WaveWindow.Kind.NEUTRAL, dialog -> {
                dialog.dismiss();
                Log.i(TAG, "arrêt demandé depuis la pastille");
                webSocketHiF.disconnect();
                show(null);
            });
        }
        window.action(R.string.close, WaveWindow.Kind.NEUTRAL, null);
        window.show("état du service");
    }

    /**
     * Starts the service of the stream; when it already runs (a connection stuck on a weak network, or a failure the
     * service outlived), T7 opens the stream again at once instead of nothing happening. The end kept and the wait are
     * forgotten: the pill says « Connexion… » until the stream opens, fails again, stops or stalls again.
     */
    private void restart() {
        restartService("la pastille");
        show(null);
    }

    /**
     * Starts the service of the stream, or has T7 open the stream again when it runs; the end kept and the wait are
     * forgotten. The pill and the buttons of the permanent notification (part 10) do the same.
     *
     * @param from who asked, for the journal
     */
    public static void restartService(@NonNull String from) {
        ServiceEnds.forget();
        ServiceWait.restart();
        final Context app = T8Context.getAppContext();
        if (!fonctionProtectedUser.isMyServiceRunning(serviceStartWebSocket.class, app)) {
            Log.i(TAG, "relance demandée depuis " + from + " : démarrage du service");
            app.startService(new Intent(app, serviceStartWebSocket.class));
        } else {
            Log.i(TAG, "relance demandée depuis " + from + " : le service tourne déjà, T7 rouvre le flux");
            webSocketHiF.restart();
        }
        com.project_t48.t8.notify.PresenceNotice.refresh(app);
    }

    private static boolean serviceRunning() {
        return fonctionProtectedUser.isMyServiceRunning(serviceStartWebSocket.class, T8Context.getAppContext());
    }
}
