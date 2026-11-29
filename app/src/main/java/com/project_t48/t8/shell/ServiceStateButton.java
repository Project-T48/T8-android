package com.project_t48.t8.shell;

import android.content.Intent;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.fonction.fonctionProtectedUser;
import com.project_t48.t8.service.serviceStartWebSocket;
import com.project_t48.t8.session.ChatSession;
import com.project_t48.t8.webSocket.webSocketHiF;
import com.projectt48.T6.enums.enumWs;

/**
 * Le bouton d'état du service global, dans l'en-tête du tiroir : il dit si le flux de messagerie est
 * ouvert, et sert à le fermer ou à le relancer.
 *
 * <p>Ce qu'il annonce se décide dans {@link ServiceUiState} ; ici il n'y a que le câblage du bouton.
 * Tout se passe sur le fil d'affichage.
 */
public final class ServiceStateButton {

    private final Button button;
    /**
     * La session de chat : elle dit si le flux est ouvert.
     */
    @NonNull
    private final ChatSession session;

    public ServiceStateButton(@NonNull Button button, @NonNull ChatSession session) {
        this.button = button;
        this.session = session;
    }

    /**
     * Relit l'état du flux et met le bouton à jour.
     *
     * @param exit le motif de fin que le flux vient d'annoncer, ou {@code null} quand l'écran se
     *             contente de relire l'état
     */
    public void show(@Nullable enumWs exit) {
        final boolean ready = session.isStreamOpen();
        // fermer le flux est la suite d'une fin annoncée, pas un effet de l'affichage du bouton
        // a loss that T7 retries is not an end (defect D7): the retries reopen the stream
        if (ServiceUiState.mustCloseStream(ready, exit, webSocketHiF.isRetrying())) webSocketHiF.disconnect();
        bind(ServiceUiState.of(ready, exit, com.project_t48.t8.webSocket.webSocketHiF.keysRefused()));
    }

    /**
     * Écrit le texte du bouton et ce qu'un appui y fait.
     *
     * <p>Les états « arrêté » et « échec » proposaient trois écouteurs : deux démarraient le service
     * sans regarder s'il tournait, le troisième seulement s'il ne tournait pas. Les fins annoncées ont
     * déjà arrêté le service (voir {@code webSocketHiF.disconnect}) : la garde ne bloque rien après
     * elles, et évite un second démarrage quand l'écran vient de se construire pendant que le
     * service démarre.
     */
    private void bind(@NonNull ServiceUiState state) {
        switch (state) {
            case CONNECTED:
                button.setText(R.string.service_state_connected);
                button.setOnClickListener(v -> webSocketHiF.disconnect());
                break;
            case FAILED:
                button.setText(R.string.service_state_failed);
                button.setOnClickListener(v -> startService());
                break;
            case KEYS_UNAVAILABLE:
                button.setText(R.string.service_state_keys);
                button.setOnClickListener(v -> startService());
                break;
            default:
                button.setText(R.string.service_state_stopped);
                button.setOnClickListener(v -> startService());
                break;
        }
    }

    private static void startService() {
        if (fonctionProtectedUser.isMyServiceRunning(serviceStartWebSocket.class, T8Context.getAppContext())) return;
        T8Context.getAppContext().startService(new Intent(T8Context.getAppContext(), serviceStartWebSocket.class));
    }
}
