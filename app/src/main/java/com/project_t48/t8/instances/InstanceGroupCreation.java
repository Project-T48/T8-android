package com.project_t48.t8.instances;

import com.projectt48.T7.temple.GroupActions;
import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.fonction.UiExecutors;
import com.project_t48.t8.fonction.fonctionUser;
import com.project_t48.t8.fonction.fonctionUserPreferences;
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
    public static final String NAME_TAKEN = GroupActions.NAME_TAKEN;
    /** The background could not be sent: the group is not created without it. */
    public static final String BACKGROUND_FAILED = "background";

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
        final result<Boolean> free = AppInstances.callNow(server, (client, idUser) -> {
            final String refused = GroupActions.nameRefusal(client, group.getName());
            return refused == null ? result.success(true) : result.failure(refused);
        });
        if (!free.successful()) return result.failure(free.reason());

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
        return AppInstances.callNow(server, (client, idUser) -> {
            // the creator is the account THERE, and follows the group as on the main server (T7, phase 6)
            final GroupActions.Creation created = GroupActions.record(client, group, idUser, false, true);
            if (!created.created()) return result.failure(created.refusal());
            group.setBackground(created.background());
            return result.success(group);
        });
    }
}
