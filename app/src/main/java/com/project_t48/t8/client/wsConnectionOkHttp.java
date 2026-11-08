package com.project_t48.t8.client;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T7.interfaces.wsConnection;

import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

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
 */
public final class wsConnectionOkHttp implements wsConnection {

    private final OkHttpClient client;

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
        this.client = client;
    }

    @Override
    public session open(String url, Map<String, String> headers, listener listener) {
        final Request.Builder request = new Request.Builder().url(url);
        for (Map.Entry<String, String> header : headers.entrySet()) {
            request.addHeader(header.getKey(), header.getValue());
        }

        final AtomicBoolean open = new AtomicBoolean(true);
        final WebSocket socket = client.newWebSocket(request.build(), new WebSocketListener() {

            @Override
            public void onOpen(@NonNull WebSocket webSocket, @NonNull Response response) {
                listener.onOpen();
            }

            @Override
            public void onMessage(@NonNull WebSocket webSocket, @NonNull String text) {
                listener.onMessage(text);
            }

            @Override
            public void onClosing(@NonNull WebSocket webSocket, int code, @NonNull String reason) {
                // le serveur demande la fermeture : on la confirme, sans quoi la connexion reste
                // à demi ouverte jusqu'au délai réseau
                open.set(false);
                webSocket.close(code, reason);
            }

            @Override
            public void onClosed(@NonNull WebSocket webSocket, int code, @NonNull String reason) {
                open.set(false);
                listener.onClose(code, reason);
            }

            @Override
            public void onFailure(@NonNull WebSocket webSocket, @NonNull Throwable cause,
                                  @Nullable Response response) {
                open.set(false);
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
                    socket.close(code, reason);
                }
            }

            @Override
            public boolean isOpen() {
                return open.get();
            }
        };
    }
}
