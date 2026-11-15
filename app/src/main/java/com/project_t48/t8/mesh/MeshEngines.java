package com.project_t48.t8.mesh;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T7.interfaces.rtcEngine;
import com.projectt48.T7.records.iceServers;

import java.util.function.Consumer;

/**
 * The WebRTC engine of the serverless groups: libwebrtc ({@link MeshWebRtc}), or, when it cannot start on this phone,
 * an engine whose links fail at once with « webrtc » (the groups, invitations and charters still work).
 */
final class MeshEngines {

    /** What a link reports when there is no engine. */
    static final String NO_ENGINE = "webrtc";

    private MeshEngines() {
    }

    static rtcEngine engine(@NonNull Context context) {
        final rtcEngine webrtc = MeshWebRtc.create(context);
        return webrtc != null ? webrtc : new absent();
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
