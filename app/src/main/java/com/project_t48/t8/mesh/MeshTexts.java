package com.project_t48.t8.mesh;

import com.projectt48.T7.vigil.VigilProblem;
import com.projectt48.T7.vigil.Vigil;
import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.projectt48.T6.model.modelUserWs;

/** The words of the serverless groups: reasons given by HiF or T7, and the names of accounts. */
final class MeshTexts {

    private MeshTexts() {
    }

    /** What a reason means for the user: T7 gives its code (phase 9 of HiF T8-VERS-T7.md), T8 its words. */
    static String problem(@NonNull Context context, @Nullable String reason) {
        return switch (VigilProblem.of(reason)) {
            case COMPLEX -> context.getString(R.string.mesh_problem_complex);
            case POINTS -> context.getString(R.string.mesh_problem_points);
            case STATUS -> context.getString(R.string.mesh_problem_status);
            case CIRCLE13 -> context.getString(R.string.mesh_problem_circle13);
            case STALE -> context.getString(R.string.mesh_problem_stale);
            case REMOVED -> context.getString(R.string.mesh_problem_removed);
            case CLOSED -> context.getString(R.string.mesh_problem_closed);
            case EXISTS -> context.getString(R.string.mesh_problem_exists);
            case ONE -> context.getString(R.string.mesh_problem_one);
            case REVOKED -> context.getString(R.string.mesh_problem_revoked);
            case LIMIT -> context.getString(R.string.mesh_problem_limit);
            case LEVEL -> context.getString(R.string.mesh_problem_level);
            case RELAY -> context.getString(R.string.mesh_problem_relay);
            case DISABLED -> context.getString(R.string.mesh_problem_disabled);
            case PORT -> context.getString(R.string.mesh_problem_port);
            case LINK -> context.getString(R.string.mesh_problem_link);
            case WEBRTC -> context.getString(R.string.mesh_problem_webrtc);
            case NETWORK -> context.getString(R.string.mesh_problem_network);
            case OTHER -> context.getString(R.string.mesh_problem_other, reason == null ? "?" : reason);
        };
    }

    /** The server the group lives on: {@code ""} for the main server. */
    @NonNull
    static String server() {
        final Vigil host = MeshHost.get();
        return host == null ? "" : host.server();
    }

    /** The session of that server: the names of its members. */
    @NonNull
    static com.project_t48.t8.session.ChatSession session() {
        final String server = server();
        return server.isEmpty() ? T8Context.session()
                : com.project_t48.t8.chat.ChatServers.session(com.project_t48.t8.chat.ChatServers.of(server));
    }

    /** The name of an account when the application knows it, else its identifier. */
    static String user(@Nullable String idUser) {
        if (idUser == null) return "?";
        try {
            final modelUserWs user = session().users().peek(idUser);
            if (user != null && user.getName() != null && !user.getName().isBlank()) return user.getName();
        } catch (RuntimeException ignored) {
            // the session is being cleared: the identifier will do
        }
        final String server = server();
        if (!server.isEmpty()) {
            // a member of a favourite read by its directory
            final String name = com.project_t48.t8.instances.AppInstances.name(server, idUser);
            if (!name.isEmpty()) return name;
        }
        return idUser;
    }
}
