package com.project_t48.t8.mesh;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T7.interfaces.rtcEngine;
import com.projectt48.T7.records.iceServers;

import java.util.function.Consumer;

/**
 * The WebRTC engine of the serverless groups. libwebrtc is not in the application yet (its download waits for the
 * owner's approval, SANS-SERVEUR.md §8): until then every link fails at once with « webrtc », and the groups,
 * invitations and charters work without messages going through.
 */
final class MeshEngines {

    /** What a link reports when there is no engine. */
    static final String NO_ENGINE = "webrtc";

    private MeshEngines() {
    }

    static rtcEngine engine(@NonNull Context context) {
        return new absent();
    }

    /** No WebRTC: each link fails. */
    private static final class absent implements rtcEngine {

        @Override
        public peer create(@Nullable iceServers ice, boolean relayOnly, events events) {
            return new peer() {
                @Override
                public void offer(Consumer<String> done, Consumer<String> failed) {
                    failed.accept(NO_ENGINE);
                }

                @Override
                public void answer(String offer, Consumer<String> done, Consumer<String> failed) {
                    failed.accept(NO_ENGINE);
                }

                @Override
                public void accept(String answer) {
                    // nothing was offered
                }

                @Override
                public boolean send(String text) {
                    return false;
                }

                @Override
                public void close() {
                    events.onClosed();
                }
            };
        }
    }
}
