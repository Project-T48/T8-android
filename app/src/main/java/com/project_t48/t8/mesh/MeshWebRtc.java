package com.project_t48.t8.mesh;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T7.interfaces.rtcEngine;
import com.projectt48.T7.records.iceServers;

import org.webrtc.DataChannel;
import org.webrtc.IceCandidate;
import org.webrtc.MediaConstraints;
import org.webrtc.MediaStream;
import org.webrtc.PeerConnection;
import org.webrtc.PeerConnectionFactory;
import org.webrtc.RtpReceiver;
import org.webrtc.SdpObserver;
import org.webrtc.SessionDescription;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * The WebRTC engine of the serverless groups (HiF SANS-SERVEUR.md §6), on libwebrtc (stream-webrtc-android): one data
 * channel per link, no audio, no video. By default only through HiF's relay ({@code iceTransportPolicy = relay}): the
 * other member never sees this phone's address. The descriptions are handed over once the candidates are gathered (no
 * trickle), at most {@link #GATHERING_SECONDS} after.
 *
 * <p>Threads: libwebrtc calls back on its signaling thread; what goes to T7 only queues work there, so this thread
 * never waits on T7.
 */
final class MeshWebRtc implements rtcEngine {

    private static final String TAG = "MeshWebRtc";
    static final int GATHERING_SECONDS = 10;
    /** When the path of a link is journaled again, after its opening (2026-12-08). */
    private static final int PATH_AGAIN_SECONDS = 15;
    private static final String CHANNEL = "mesh";
    /** Below this many bytes waiting, the data channel says it drained (T7 sends at most 256 KB ahead). */
    static final long DRAINED = 64 * 1024;

    private static volatile @Nullable PeerConnectionFactory factory;
    private static final ScheduledExecutorService TIMERS = Executors.newSingleThreadScheduledExecutor(task -> {
        final Thread thread = new Thread(task, "t8MeshRtc");
        thread.setDaemon(true);
        return thread;
    });

    private MeshWebRtc() {
    }

    /** The engine, or {@code null} when libwebrtc cannot start on this phone (its library missing for this ABI). */
    static @Nullable rtcEngine create(@NonNull Context context) {
        try {
            factory(context.getApplicationContext());
            return new MeshWebRtc();
        } catch (RuntimeException | UnsatisfiedLinkError failed) {
            Log.w(TAG, "libwebrtc unavailable : " + failed);
            return null;
        }
    }

    private static PeerConnectionFactory factory(Context app) {
        PeerConnectionFactory current = factory;
        if (current != null) return current;
        synchronized (MeshWebRtc.class) {
            current = factory;
            if (current == null) {
                PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(app)
                        .createInitializationOptions());
                current = PeerConnectionFactory.builder().createPeerConnectionFactory();
                factory = current;
            }
        }
        return current;
    }

    @Override
    public peer create(@Nullable iceServers ice, boolean relayOnly, events events) {
        final List<PeerConnection.IceServer> servers = new ArrayList<>();
        if (ice != null) {
            servers.add(PeerConnection.IceServer.builder(ice.urls()).setUsername(ice.username())
                    .setPassword(ice.credential()).createIceServer());
        }
        final PeerConnection.RTCConfiguration configuration = new PeerConnection.RTCConfiguration(servers);
        configuration.sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN;
        configuration.iceTransportsType = relayOnly
                ? PeerConnection.IceTransportsType.RELAY : PeerConnection.IceTransportsType.ALL;
        configuration.continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_ONCE;
        Log.i(TAG, "lien WebRTC créé : " + (ice == null ? "sans serveur ICE" : ice.urls().size() + " adresse(s) ICE")
                + (relayOnly ? ", relais seul" : ", direct permis"));
        return new link(configuration, events, relayOnly);
    }

    /**
     * Tests HiF's relay (owner, 2026-12-07): a peer connection through the relay only, a data channel to have something
     * to describe, an offer; a relay candidate within {@link #GATHERING_SECONDS} means the relay answered. Nothing is
     * sent to anyone; the connection is thrown away.
     */
    @Override
    public void probe(iceServers ice, Consumer<Boolean> reachable) {
        final PeerConnectionFactory current = factory;
        if (current == null || ice == null) {
            reachable.accept(null);
            return;
        }
        final PeerConnection.RTCConfiguration configuration = new PeerConnection.RTCConfiguration(List.of(
                PeerConnection.IceServer.builder(ice.urls()).setUsername(ice.username()).setPassword(ice.credential())
                        .createIceServer()));
        configuration.sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN;
        configuration.iceTransportsType = PeerConnection.IceTransportsType.RELAY;
        configuration.continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_ONCE;
        final AtomicBoolean answered = new AtomicBoolean();
        final java.util.concurrent.atomic.AtomicInteger relays = new java.util.concurrent.atomic.AtomicInteger();
        final java.util.concurrent.atomic.AtomicReference<PeerConnection> holder =
                new java.util.concurrent.atomic.AtomicReference<>();
        final java.util.concurrent.atomic.AtomicReference<DataChannel> channelHolder =
                new java.util.concurrent.atomic.AtomicReference<>();
        final Runnable finish = () -> {
            if (!answered.compareAndSet(false, true)) return;
            final boolean found = relays.get() > 0;
            if (found) {
                Log.i(TAG, "test du relais : " + relays.get() + " candidat(s) relais, relais atteint");
            } else {
                Log.w(TAG, "test du relais : aucun candidat relais en " + GATHERING_SECONDS
                        + " s, relais TURN injoignable depuis cet appareil");
            }
            // never disposed on libwebrtc's own thread
            TIMERS.execute(() -> {
                final PeerConnection pc = holder.getAndSet(null);
                final DataChannel probeChannel = channelHolder.getAndSet(null);
                if (pc != null) {
                    try {
                        if (probeChannel != null) probeChannel.dispose();
                        pc.dispose();
                    } catch (RuntimeException failed) {
                        Log.w(TAG, "test du relais, fermeture : " + failed);
                    }
                }
            });
            reachable.accept(found);
        };
        final PeerConnection pc = current.createPeerConnection(configuration, new PeerConnection.Observer() {
            @Override
            public void onIceCandidate(IceCandidate candidate) {
                if (candidate.sdp != null && candidate.sdp.contains(" typ relay")) {
                    relays.incrementAndGet();
                    finish.run();
                }
            }

            @Override
            public void onIceGatheringChange(PeerConnection.IceGatheringState state) {
                if (state == PeerConnection.IceGatheringState.COMPLETE) finish.run();
            }

            @Override
            public void onSignalingChange(PeerConnection.SignalingState state) {
            }

            @Override
            public void onIceConnectionChange(PeerConnection.IceConnectionState state) {
            }

            @Override
            public void onIceConnectionReceivingChange(boolean receiving) {
            }

            @Override
            public void onIceCandidatesRemoved(IceCandidate[] candidates) {
            }

            @Override
            public void onAddStream(MediaStream stream) {
            }

            @Override
            public void onRemoveStream(MediaStream stream) {
            }

            @Override
            public void onDataChannel(DataChannel channel) {
            }

            @Override
            public void onRenegotiationNeeded() {
            }

            @Override
            public void onAddTrack(RtpReceiver receiver, MediaStream[] streams) {
            }
        });
        if (pc == null) {
            reachable.accept(null);
            return;
        }
        holder.set(pc);
        channelHolder.set(pc.createDataChannel("probe", new DataChannel.Init()));
        TIMERS.schedule(finish, GATHERING_SECONDS, TimeUnit.SECONDS);
        pc.createOffer(new sdp(reason -> finish.run()) {
            @Override
            public void onCreateSuccess(SessionDescription description) {
                pc.setLocalDescription(new sdp(reason -> finish.run()) {
                }, description);
            }
        }, new MediaConstraints());
    }

    /** One link: a peer connection and its data channel. */
    private static final class link implements peer {

        private final events events;
        private final @Nullable PeerConnection connection;
        private volatile @Nullable DataChannel channel;
        private volatile @Nullable Consumer<String> onGathered;
        private final AtomicBoolean closed = new AtomicBoolean();
        private final AtomicBoolean opened = new AtomicBoolean();
        private final boolean relayOnly;
        /** Candidates gathered, by type: an empty relay count with « relais seul » means the TURN relay is unreachable. */
        private final java.util.concurrent.atomic.AtomicInteger relays = new java.util.concurrent.atomic.AtomicInteger();
        private final java.util.concurrent.atomic.AtomicInteger others = new java.util.concurrent.atomic.AtomicInteger();
        private final AtomicBoolean told = new AtomicBoolean();
        /** The path the pair chosen took, once the statistics said it (2026-12-08); {@code null} before. */
        private volatile @Nullable String route;

        link(PeerConnection.RTCConfiguration configuration, events events, boolean relayOnly) {
            this.events = events;
            this.relayOnly = relayOnly;
            final PeerConnectionFactory current = factory;
            this.connection = current == null ? null : current.createPeerConnection(configuration, new observer());
        }

        @Override
        public void offer(Consumer<String> done, Consumer<String> failed) {
            final PeerConnection pc = connection;
            if (pc == null) {
                failed.accept("webrtc");
                return;
            }
            final DataChannel created = pc.createDataChannel(CHANNEL, new DataChannel.Init());
            watch(created);
            pc.createOffer(new sdp(failed) {
                @Override
                public void onCreateSuccess(SessionDescription description) {
                    describe(pc, description, done, failed);
                }
            }, new MediaConstraints());
        }

        @Override
        public void answer(String offer, Consumer<String> done, Consumer<String> failed) {
            final PeerConnection pc = connection;
            if (pc == null) {
                failed.accept("webrtc");
                return;
            }
            Log.i(TAG, "offre reçue, candidats d'en face : " + candidateTypes(offer));
            pc.setRemoteDescription(new sdp(failed) {
                @Override
                public void onSetSuccess() {
                    pc.createAnswer(new sdp(failed) {
                        @Override
                        public void onCreateSuccess(SessionDescription description) {
                            describe(pc, description, done, failed);
                        }
                    }, new MediaConstraints());
                }
            }, new SessionDescription(SessionDescription.Type.OFFER, offer));
        }

        @Override
        public void accept(String answer) {
            final PeerConnection pc = connection;
            if (pc == null || closed.get()) return;
            Log.i(TAG, "réponse reçue, candidats d'en face : " + candidateTypes(answer));
            pc.setRemoteDescription(new sdp(reason -> close()) {
            }, new SessionDescription(SessionDescription.Type.ANSWER, answer));
        }

        @Override
        public @Nullable String route() {
            return route;
        }

        @Override
        public long buffered() {
            final DataChannel open = channel;
            return open == null ? 0 : open.bufferedAmount();
        }

        @Override
        public boolean send(String text) {
            final DataChannel open = channel;
            if (open == null || open.state() != DataChannel.State.OPEN) return false;
            return open.send(new DataChannel.Buffer(ByteBuffer.wrap(text.getBytes(StandardCharsets.UTF_8)), false));
        }

        @Override
        public void close() {
            if (!closed.compareAndSet(false, true)) return;
            final DataChannel open = channel;
            channel = null;
            try {
                if (open != null) {
                    open.unregisterObserver();
                    open.close();
                    open.dispose();
                }
                if (connection != null) connection.dispose();
            } catch (RuntimeException failed) {
                Log.w(TAG, "close : " + failed);
            }
            events.onClosed();
        }

        /** Sets the local description, then hands it over once gathered (or after the delay, as it is). */
        private void describe(PeerConnection pc, SessionDescription description, Consumer<String> done,
                              Consumer<String> failed) {
            final AtomicBoolean given = new AtomicBoolean();
            final Consumer<String> once = text -> {
                if (given.compareAndSet(false, true)) done.accept(text);
            };
            pc.setLocalDescription(new sdp(failed) {
                @Override
                public void onSetSuccess() {
                    onGathered = once;
                    if (pc.iceGatheringState() == PeerConnection.IceGatheringState.COMPLETE) gathered(pc);
                    TIMERS.schedule(() -> gathered(pc), GATHERING_SECONDS, TimeUnit.SECONDS);
                }
            }, description);
        }

        private void gathered(PeerConnection pc) {
            final Consumer<String> waiting = onGathered;
            if (waiting == null || closed.get()) return;
            if (told.compareAndSet(false, true)) {
                final int relay = relays.get();
                if (relayOnly && relay == 0) {
                    Log.w(TAG, "aucun candidat relais rassemblé (état " + pc.iceGatheringState()
                            + ") : le relais TURN de HiF est injoignable, le lien ne s'ouvrira pas");
                } else {
                    Log.i(TAG, "candidats rassemblés : " + relay + " relais, " + others.get() + " autre(s)");
                }
            }
            final SessionDescription local = pc.getLocalDescription();
            if (local != null) waiting.accept(local.description);
        }

        /**
         * Journals the path the link took (owner, 2026-12-08: « enfin vérifier le mode direct »): the types of the two
         * candidates of the pair chosen (host, srflx, prflx: direct; relay: HiF's TURN relay) and the protocol; never
         * the addresses.
         */
        private void tellPath(PeerConnection pc, String when) {
            pc.getStats(report -> {
                final java.util.Map<String, org.webrtc.RTCStats> stats = report.getStatsMap();
                String pairId = null;
                for (org.webrtc.RTCStats entry : stats.values()) {
                    if ("transport".equals(entry.getType())) {
                        final Object selected = entry.getMembers().get("selectedCandidatePairId");
                        if (selected != null) pairId = selected.toString();
                    }
                }
                org.webrtc.RTCStats pair = pairId == null ? null : stats.get(pairId);
                if (pair == null) {
                    for (org.webrtc.RTCStats entry : stats.values()) {
                        if ("candidate-pair".equals(entry.getType())
                                && Boolean.TRUE.equals(entry.getMembers().get("nominated"))
                                && "succeeded".equals(String.valueOf(entry.getMembers().get("state")))) {
                            pair = entry;
                        }
                    }
                }
                // every pair tried, by the types of its two candidates, and how far its checks went
                final java.util.Map<String, Integer> tried = new java.util.TreeMap<>();
                for (org.webrtc.RTCStats entry : stats.values()) {
                    if (!"candidate-pair".equals(entry.getType())) continue;
                    final String key = candidateType(stats, entry.getMembers().get("localCandidateId")) + "/"
                            + candidateType(stats, entry.getMembers().get("remoteCandidateId")) + " "
                            + entry.getMembers().get("state");
                    tried.merge(key, 1, Integer::sum);
                }
                Log.i(TAG, "paires essayées (" + when + ", ici/en face état) : " + tried);
                if (pair == null) {
                    Log.w(TAG, "chemin du lien (" + when + ") : aucune paire de candidats choisie dans les statistiques");
                    return;
                }
                final String local = candidateType(stats, pair.getMembers().get("localCandidateId"));
                final String remote = candidateType(stats, pair.getMembers().get("remoteCandidateId"));
                final org.webrtc.RTCStats localStats = stats.get(String.valueOf(pair.getMembers().get("localCandidateId")));
                final Object protocol = localStats == null ? null : localStats.getMembers().get("protocol");
                final boolean relayed = "relay".equals(local) || "relay".equals(remote);
                final boolean known = !"?".equals(local) && !"?".equals(remote);
                final String before = route;
                if (known) route = relayed ? rtcEngine.ROUTE_RELAY : rtcEngine.ROUTE_DIRECT;
                // the member's sheet reads it: shown again when it is first known or changes
                if (known && !route.equals(before)) MeshHost.changed();
                Log.i(TAG, "chemin du lien (" + when + ") : ici " + local + ", en face " + remote
                        + (protocol == null ? "" : " (" + protocol + ")")
                        + (relayed ? " : par le relais de HiF" : " : direct, de téléphone à téléphone"));
            });
        }

        @NonNull
        private static String candidateType(java.util.Map<String, org.webrtc.RTCStats> stats, @Nullable Object id) {
            final org.webrtc.RTCStats candidate = id == null ? null : stats.get(id.toString());
            final Object type = candidate == null ? null : candidate.getMembers().get("candidateType");
            return type == null ? "?" : type.toString();
        }

        /** The types of the candidates a description carries: what the other phone offers to be reached by. */
        @NonNull
        static String candidateTypes(@Nullable String description) {
            if (description == null) return "{}";
            final java.util.Map<String, Integer> types = new java.util.TreeMap<>();
            for (String line : description.split("\r?\n")) {
                final int at = line.indexOf(" typ ");
                if (!line.startsWith("a=candidate:") || at < 0) continue;
                final String rest = line.substring(at + 5);
                final int end = rest.indexOf(' ');
                types.merge(end < 0 ? rest : rest.substring(0, end), 1, Integer::sum);
            }
            return types.toString();
        }

        private void watch(DataChannel created) {
            channel = created;
            created.registerObserver(new DataChannel.Observer() {
                @Override
                public void onBufferedAmountChange(long previousAmount) {
                    // the pieces of a media wait for the channel to drain (2026-12-13): T7 sends more then
                    if (previousAmount >= DRAINED && created.bufferedAmount() < DRAINED) events.onDrained();
                }

                @Override
                public void onStateChange() {
                    final DataChannel.State state = created.state();
                    Log.i(TAG, "canal de données : " + state);
                    if (state == DataChannel.State.OPEN && opened.compareAndSet(false, true)) {
                        events.onOpen();
                    } else if (state == DataChannel.State.CLOSED) {
                        close();
                    }
                }

                @Override
                public void onMessage(DataChannel.Buffer buffer) {
                    if (buffer.binary) return;
                    final ByteBuffer data = buffer.data;
                    final byte[] bytes = new byte[data.remaining()];
                    data.get(bytes);
                    events.onText(new String(bytes, StandardCharsets.UTF_8));
                }
            });
        }

        /** What the peer connection reports. */
        private final class observer implements PeerConnection.Observer {

            @Override
            public void onIceGatheringChange(PeerConnection.IceGatheringState state) {
                final PeerConnection pc = connection;
                if (state == PeerConnection.IceGatheringState.COMPLETE && pc != null) gathered(pc);
            }

            @Override
            public void onConnectionChange(PeerConnection.PeerConnectionState state) {
                Log.i(TAG, "connexion : " + state);
                final PeerConnection pc = connection;
                if (state == PeerConnection.PeerConnectionState.CONNECTED && pc != null) {
                    tellPath(pc, "à l'ouverture");
                    // libwebrtc may open on the relay, then move to a better pair once its checks succeed
                    TIMERS.schedule(() -> {
                        if (!closed.get()) tellPath(pc, PATH_AGAIN_SECONDS + " s après");
                    }, PATH_AGAIN_SECONDS, TimeUnit.SECONDS);
                }
                if (state == PeerConnection.PeerConnectionState.FAILED
                        || state == PeerConnection.PeerConnectionState.CLOSED) {
                    close();
                }
            }

            @Override
            public void onDataChannel(DataChannel received) {
                // the answering side: the channel the offer made
                if (CHANNEL.equals(received.label()) && channel == null) watch(received);
            }

            @Override
            public void onSignalingChange(PeerConnection.SignalingState state) {
            }

            @Override
            public void onIceConnectionChange(PeerConnection.IceConnectionState state) {
                Log.i(TAG, "ICE : " + state);
            }

            @Override
            public void onIceConnectionReceivingChange(boolean receiving) {
            }

            @Override
            public void onIceCandidate(IceCandidate candidate) {
                // no trickle: the candidates travel in the description; only counted, never their addresses
                if (candidate.sdp != null && candidate.sdp.contains(" typ relay")) {
                    relays.incrementAndGet();
                } else {
                    others.incrementAndGet();
                }
            }

            @Override
            public void onIceCandidatesRemoved(IceCandidate[] candidates) {
            }

            @Override
            public void onAddStream(MediaStream stream) {
            }

            @Override
            public void onRemoveStream(MediaStream stream) {
            }

            @Override
            public void onRenegotiationNeeded() {
            }

            @Override
            public void onAddTrack(RtpReceiver receiver, MediaStream[] streams) {
            }
        }
    }

    /** An SDP observer that reports a failure; each use overrides what it waits for. */
    private abstract static class sdp implements SdpObserver {

        private final Consumer<String> failed;

        sdp(Consumer<String> failed) {
            this.failed = failed;
        }

        @Override
        public void onCreateSuccess(SessionDescription description) {
        }

        @Override
        public void onSetSuccess() {
        }

        @Override
        public void onCreateFailure(String error) {
            Log.w(TAG, "description non créée : " + error);
            failed.accept("sdp");
        }

        @Override
        public void onSetFailure(String error) {
            Log.w(TAG, "description refusée : " + error);
            failed.accept("sdp");
        }
    }
}
