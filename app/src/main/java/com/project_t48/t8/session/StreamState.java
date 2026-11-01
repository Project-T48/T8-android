package com.project_t48.t8.session;

/**
 * Vrai tant que le flux temps réel est ouvert.
 *
 * <p>C'était auparavant la référence au WebSocket d'OkHttp : l'état de connexion n'a pas besoin du
 * transport pour être connu, et le garder imposait cette bibliothèque à tout ce qui consultait
 * {@code isReady()}.
 *
 * <p>Écrit par le flux ({@code webSocketHiF}), lu par tous les fils : {@code volatile} suffit, une
 * écriture ne se compose avec aucune autre.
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
