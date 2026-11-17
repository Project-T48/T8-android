package com.project_t48.t8.client;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T7.interfaces.wsConnection;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;
import okhttp3.internal.ws.RealWebSocket;

/**
 * Le transport WebSocket de T7, sur OkHttp.
 *
 * <p>OkHttp livre les messages texte déjà rassemblés — contrairement au client du JDK, qui les
 * fragmente —, il n'y a donc rien à recoller ici.
 *
 * <p>Le serveur envoie ses propres pings toutes les trente secondes et coupe au bout de cinquante
 * sans réponse ; OkHttp y répond tout seul. Cela ne dit rien au client : après un changement de
 * réseau (Wi-Fi vers 4G, mode avion sans fermeture propre), la connexion reste « ouverte » à ses yeux
 * jusqu'au délai TCP, des minutes plus tard. Le {@code pingInterval} de 40 s fait échouer la
 * connexion quand le serveur ne répond plus à un ping du client — un échec que la reconnexion de
 * {@code webSocketHiF} prend en charge. Deux octets de trafic, toutes les quarante secondes.
 *
 * <p>The streams of the favourite instances ({@link #followingServerBeat()}; owner, 2026-11-17) send no ping of their
 * own: they follow the beat of HiF, so that the radio wakes only when HiF pings (T8's answer leaves in the same burst).
 * A half dead connection is found by the silence instead: one check for all of them ({@link ServerBeat}) cuts a stream
 * that heard neither a ping nor a message for 75 s.
 */
public final class wsConnectionOkHttp implements wsConnection {

    /** How often the streams that follow HiF's beat are checked, all at once. */
    private static final long BEAT_CHECK_SECONDS = 25;

    /** One client for every stream that follows HiF's beat: no ping of its own, no read timeout. */
    private static volatile @Nullable OkHttpClient followingClient;
    private static final Map<WebSocket, Watched> WATCHED = new ConcurrentHashMap<>();
    private static volatile @Nullable ScheduledExecutorService beatCheck;

    private final OkHttpClient client;
    private final boolean followsServerBeat;

    public wsConnectionOkHttp() {
        this(new OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                // pas de readTimeout sur un WebSocket : le silence est normal entre deux messages
                .readTimeout(0, TimeUnit.MILLISECONDS)
                // détecte la connexion à moitié morte : une absence de réponse à un ping client est un échec
                .pingInterval(40, TimeUnit.SECONDS)
                .build());
    }

    public wsConnectionOkHttp(@NonNull OkHttpClient client) {
        this(client, false);
    }

    private wsConnectionOkHttp(@NonNull OkHttpClient client, boolean followsServerBeat) {
        this.client = client;
        this.followsServerBeat = followsServerBeat;
    }

    /** The transport of a stream that sends no ping and follows the beat of HiF (the favourite instances). */
    @NonNull
    public static wsConnectionOkHttp followingServerBeat() {
        OkHttpClient shared = followingClient;
        if (shared == null) {
            synchronized (wsConnectionOkHttp.class) {
                shared = followingClient;
                if (shared == null) {
                    shared = new OkHttpClient.Builder()
                            .connectTimeout(20, TimeUnit.SECONDS)
                            .readTimeout(0, TimeUnit.MILLISECONDS)
                            .pingInterval(0, TimeUnit.MILLISECONDS)
                            .build();
                    followingClient = shared;
                }
            }
        }
        return new wsConnectionOkHttp(shared, true);
    }

    @Override
    public session open(String url, Map<String, String> headers, listener listener) {
        final Request.Builder request = new Request.Builder().url(url);
        for (Map.Entry<String, String> header : headers.entrySet()) {
            request.addHeader(header.getKey(), header.getValue());
        }

        final AtomicBoolean open = new AtomicBoolean(true);
        final AtomicLong messages = new AtomicLong();
        final WebSocket socket = client.newWebSocket(request.build(), new WebSocketListener() {

            @Override
            public void onOpen(@NonNull WebSocket webSocket, @NonNull Response response) {
                if (followsServerBeat) watch(webSocket, messages);
                listener.onOpen();
            }

            @Override
            public void onMessage(@NonNull WebSocket webSocket, @NonNull String text) {
                messages.incrementAndGet();
                listener.onMessage(text);
            }

            @Override
            public void onClosing(@NonNull WebSocket webSocket, int code, @NonNull String reason) {
                // le serveur demande la fermeture : on la confirme, sans quoi la connexion reste
                // à demi ouverte jusqu'au délai réseau
                open.set(false);
                WATCHED.remove(webSocket);
                webSocket.close(code, reason);
            }

            @Override
            public void onClosed(@NonNull WebSocket webSocket, int code, @NonNull String reason) {
                open.set(false);
                WATCHED.remove(webSocket);
                listener.onClose(code, reason);
            }

            @Override
            public void onFailure(@NonNull WebSocket webSocket, @NonNull Throwable cause,
                                  @Nullable Response response) {
                open.set(false);
                WATCHED.remove(webSocket);
                // le serveur a répondu au handshake par un code au lieu d'ouvrir (401 : session inconnue après un
                // redémarrage) : T7 doit le savoir pour rouvrir la session avant la tentative suivante
                if (response != null && response.code() != 101) {
                    listener.onError(new wsConnection.refused(response.code()));
                    return;
                }
                listener.onError(cause);
            }
        });

        return new session() {

            @Override
            public boolean send(String message) {
                return open.get() && socket.send(message);
            }

            @Override
            public void close(int code, String reason) {
                if (open.compareAndSet(true, false)) {
                    WATCHED.remove(socket);
                    socket.close(code, reason);
                }
            }

            @Override
            public boolean isOpen() {
                return open.get();
            }
        };
    }

    // ------------------------------------------------------------------ following HiF's beat

    /** A stream that follows HiF's beat, and what it heard. */
    private record Watched(@NonNull AtomicLong messages, @NonNull ServerBeat beat) {
    }

    private static void watch(@NonNull WebSocket socket, @NonNull AtomicLong messages) {
        // only OkHttp's own socket says how many pings it received; another one keeps no watch rather than a wrong one
        if (!(socket instanceof RealWebSocket)) return;
        WATCHED.put(socket, new Watched(messages, new ServerBeat()));
        startBeatCheck();
    }

    private static void startBeatCheck() {
        if (beatCheck != null) return;
        synchronized (wsConnectionOkHttp.class) {
            if (beatCheck != null) return;
            final ScheduledExecutorService check = Executors.newSingleThreadScheduledExecutor(runnable -> {
                final Thread thread = new Thread(runnable, "t8-server-beat");
                thread.setDaemon(true);
                return thread;
            });
            check.scheduleWithFixedDelay(wsConnectionOkHttp::checkBeats, BEAT_CHECK_SECONDS, BEAT_CHECK_SECONDS,
                    TimeUnit.SECONDS);
            beatCheck = check;
        }
    }

    /** One check for every stream: a silent one is cut, its failure brings its reconnection. */
    private static void checkBeats() {
        final long now = System.currentTimeMillis();
        for (Map.Entry<WebSocket, Watched> entry : WATCHED.entrySet()) {
            try {
                final RealWebSocket socket = (RealWebSocket) entry.getKey();
                final long heard = socket.receivedPingCount() + entry.getValue().messages().get();
                if (entry.getValue().beat().silent(heard, now)) {
                    WATCHED.remove(socket);
                    socket.cancel();
                }
            } catch (RuntimeException ignored) {
                // a socket that cannot be read is left to its own failure
            }
        }
    }
}
