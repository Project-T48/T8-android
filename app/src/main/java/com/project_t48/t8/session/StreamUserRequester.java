package com.project_t48.t8.session;

import androidx.annotation.NonNull;

import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.webSocket.webSocketHiF;
import com.projectt48.T6.model.modelUserRegistered;

import java.util.ArrayList;
import java.util.List;
import com.projectt48.T7.chat.UserDirectory;

/**
 * The application's profile requests: they go out through the stream, signed with the session key that the server
 * gave for this use.
 *
 * <p>The key is read again on sending rather than carried from {@link #canRequest()} to {@link #send}: if it
 * disappeared in the meantime (sign-out), {@code webSocketHiF} does not send it.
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
