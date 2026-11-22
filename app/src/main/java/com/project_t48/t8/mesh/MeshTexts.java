package com.project_t48.t8.mesh;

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

    /** What a reason means for the user. */
    static String problem(@NonNull Context context, @Nullable String reason) {
        if (reason == null) return context.getString(R.string.mesh_problem_other, "?");
        switch (reason) {
            case "complex":
                return context.getString(R.string.mesh_problem_complex);
            case "points":
                return context.getString(R.string.mesh_problem_points);
            case "status":
                return context.getString(R.string.mesh_problem_status);
            case "circle13":
                return context.getString(R.string.mesh_problem_circle13);
            case "stale":
                return context.getString(R.string.mesh_problem_stale);
            case "removed":
                return context.getString(R.string.mesh_problem_removed);
            case "closed":
            case "deleted":
                return context.getString(R.string.mesh_problem_closed);
            case "exists":
                return context.getString(R.string.mesh_problem_exists);
            case "one":
                return context.getString(R.string.mesh_problem_one);
            case "revoked":
                return context.getString(R.string.mesh_problem_revoked);
            case "limit":
                return context.getString(R.string.mesh_problem_limit);
            case "level":
                return context.getString(R.string.mesh_problem_level);
            case "relay":
                return context.getString(R.string.mesh_problem_relay);
            case MeshEngines.NO_ENGINE:
                return context.getString(R.string.mesh_problem_webrtc);
            case "stream":
            case "network":
                return context.getString(R.string.mesh_problem_network);
            default:
                return context.getString(R.string.mesh_problem_other, reason);
        }
    }

    /** The server the group lives on: {@code ""} for the main server. */
    @NonNull
    static String server() {
        final MeshHost host = MeshHost.get();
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
