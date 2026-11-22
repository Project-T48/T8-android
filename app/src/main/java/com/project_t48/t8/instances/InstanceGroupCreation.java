package com.project_t48.t8.instances;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.fonction.UiExecutors;
import com.project_t48.t8.fonction.fonctionUser;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T7.api.resources;
import com.projectt48.T7.records.result;

import java.io.File;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Creates a group on another instance (owner, 2026-11-22: « création de groupe » on every server of the « Serveurs »
 * screen): the same three steps as on the main server — the name is free, the group is recorded, its creator follows
 * it — with the account's id and session THERE. The background picked goes to that instance's resource server first,
 * so the group carries an address its members can read. A favourite connects the group on its stream; any other
 * instance shows it in its HTTP view, where the account follows it.
 */
public final class InstanceGroupCreation {

    /** The name (or the id) of the group is taken there. */
    public static final String NAME_TAKEN = "exist";
    /** The background could not be sent: the group is not created without it. */
    public static final String BACKGROUND_FAILED = "background";

    /** The background of a group that has none, as on the main server. */
    private static final String DEFAULT_BACKGROUND = "/RessourceDefaultT8/default_group_img.jpg";

    private InstanceGroupCreation() {
    }

    /**
     * Creates {@code group} on {@code server}; {@code answer} on the main thread with the group as recorded (its
     * creator and background set). Off the main thread; never blocks the caller.
     */
    public static void create(@NonNull Context context, @NonNull String server, @NonNull modelGroup group,
                              @Nullable String localBackground, int backgroundMaxKb,
                              @NonNull Consumer<result<modelGroup>> answer) {
        final Context app = context.getApplicationContext();
        UiExecutors.io().execute(() -> {
            result<modelGroup> outcome;
            try {
                outcome = createNow(app, server, group, localBackground, backgroundMaxKb);
            } catch (RuntimeException failed) {
                outcome = result.failure("error");
            }
            final result<modelGroup> done = outcome;
            T8Context.getHandler().post(() -> answer.accept(done));
        });
    }

    @WorkerThread
    @NonNull
    private static result<modelGroup> createNow(@NonNull Context app, @NonNull String server,
                                                @NonNull modelGroup group, @Nullable String localBackground,
                                                int backgroundMaxKb) {
        final result<Boolean> taken = AppInstances.callNow(server,
                (client, idUser) -> client.groups().nameTaken(group.getName()));
        if (!taken.successful()) return result.failure(taken.reason());
        if (Boolean.TRUE.equals(taken.value())) return result.failure(NAME_TAKEN);

        if (localBackground != null) {
            // shrunk as on the main server, then sent there with the account's session on that instance
            final File shrunk = new fonctionUser().ResizeImage(app, localBackground,
                    fonctionUserPreferences.RESIZE_DIR + File.separator + UUID.randomUUID() + ".jpg", backgroundMaxKb);
            final result<String> path = InstanceUpload.file(server, resources.groupBackgroundDir(group.getIdGroup()),
                    resources.GROUP_BACKGROUND_NAME, shrunk);
            //noinspection ResultOfMethodCallIgnored
            shrunk.delete();
            if (!path.successful() || path.value() == null) return result.failure(BACKGROUND_FAILED);
            group.setBackground(path.value());
        }
        final String background = group.getBackground() != null && !group.getBackground().isEmpty()
                ? group.getBackground() : DEFAULT_BACKGROUND;
        final String tags = group.getTags() == null ? "" : String.join(",", group.getTags());

        return AppInstances.callNow(server, (client, idUser) -> {
            // the creator is the account THERE: the main server's id means nothing on that instance
            group.setIdUser(idUser);
            final result<String> created = client.groups().create(group.getIdGroup(), idUser, group.getName(),
                    group.getDescriptif(), group.getTypeGroup(), background, tags, group.getDate(),
                    group.getForbiddenContent(), false);
            if (!created.successful()) return result.failure(created.reason());
            // the creator follows the group, as on the main server: without it the group is not in its lists there;
            // a refusal leaves the group standing, followed later from its card (as on the main server)
            client.groups().membershipAction(group.getIdGroup(), idUser, idUser, enumRefActionGroupSuivi.suivi,
                    group.getDate());
            group.setBackground(background);
            return result.success(group);
        });
    }
}
