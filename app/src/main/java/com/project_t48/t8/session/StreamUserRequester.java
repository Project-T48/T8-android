package com.project_t48.t8.session;

import androidx.annotation.NonNull;

import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.webSocket.webSocketHiF;
import com.projectt48.T6.model.modelUserRegistered;

import java.util.ArrayList;
import java.util.List;
import com.projectt48.T7.chat.UserDirectory;

/**
 * Les demandes de profils de l'application : elles partent par le flux, signées de la clé de session
 * que le serveur a donnée pour cet usage.
 *
 * <p>La clé est relue à l'envoi plutôt que portée de {@link #canRequest()} à {@link #send} : si elle
 * a disparu entre-temps (déconnexion), {@code webSocketHiF} ne l'envoie pas.
 */
public final class StreamUserRequester implements UserDirectory.Requester {

    @NonNull
    private final StreamState stream;

    public StreamUserRequester(@NonNull StreamState stream) {
        this.stream = stream;
    }

    @Override
    public boolean canRequest() {
        return stream.isOpen() && fonctionUserPreferences.getPrivateKeyUser().getKeyRegisteredUser() != null;
    }

    @Override
    public void send(@NonNull List<String> idUsers) {
        final modelUserRegistered userRegistered = new modelUserRegistered();
        userRegistered.setIdUserRegistered(fonctionUserPreferences.getIdUserCurrent());
        userRegistered.setKeyUserRegistered(fonctionUserPreferences.getPrivateKeyUser().getKeyRegisteredUser());
        userRegistered.setIdUsersRequest(new ArrayList<>(idUsers));
        webSocketHiF.sendMsgRequestRegisteredUser(userRegistered);
    }
}
