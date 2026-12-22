package com.project_t48.t8.session;

/**
 * True as long as the real-time stream is open.
 *
 * <p>It used to be the reference to OkHttp's WebSocket: the connection state does not need the transport to be known,
 * and keeping it imposed that library on everything that consulted {@code isReady()}.
 *
 * <p>Written by the stream ({@code webSocketHiF}), read by all threads: {@code volatile} is enough, a write is not
 * combined with any other.
 */
public final class StreamState {

    private volatile boolean open = false;

    public boolean isOpen() {
        return open;
    }

    public void setOpen(boolean open) {
        this.open = open;
    }
}
