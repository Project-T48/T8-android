package com.project_t48.t8.fonction;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T7.records.messagePage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads the last messages of one or several groups, filed by group: one page per group (owner,
 * 2026-12-06: « une vraie pagination »; HiF 2.0.0-beta-97, T7 1.15.0). The older ones come when the list is scrolled to
 * its top ({@link com.project_t48.t8.chat.ChatHistoryLoader}).
 *
 * <p>Replaces {@code javaCallSelectInfoMessageGroup}, whose bounds of pagination HiF never read: the page size is now
 * read by HiF.
 */
public final class fonctionLoadMessages {

    private final Context context;
    private final List<String> idGroups;
    /** The size of each group's page: « Taille d'importation », or more to bring a shown group back. */
    private final int limit;
    private final listener finishedListener;

    @Nullable
    private final errorListener errorListener;

    /**
     * @param limit the size of each group's page ({@link fonctionUserPreferences#getSizeImport()} for an opening)
     */
    public fonctionLoadMessages(Context context, List<String> idGroups, int limit, listener finishedListener,
                                @Nullable errorListener errorListener) {
        this.context = context;
        this.idGroups = idGroups;
        this.limit = limit;
        this.finishedListener = finishedListener;
        this.errorListener = errorListener;
    }

    /**
     * What the screen does with the messages received.
     */
    public interface listener {
        void FinishedSelectMessage(@NonNull HashMap<String, ArrayList<modelMessageGroup>> messagesByGroup);
    }

    /**
     * What the screen does with a failure.
     */
    public interface errorListener {
        void show(@Nullable String reason);
    }

    /**
     * Starts the loading. Returns immediately.
     */
    public void send() {
        t8Call.run(() -> t8Client.get(context).messages().latestOfGroups(idGroups, limit),
                new t8Call.onResult<Map<String, messagePage>>() {

                    @Override
                    public void onSuccess(Map<String, messagePage> pages) {
                        finishedListener.FinishedSelectMessage(byGroup(pages));
                    }

                    @Override
                    public void onFailure(@Nullable String raison) {
                        if (errorListener != null) errorListener.show(raison);
                    }
                });
    }

    /**
     * Files the messages by group, each requested group receiving an entry even if empty — the screen reads these
     * entries without testing them.
     */
    @NonNull
    private HashMap<String, ArrayList<modelMessageGroup>> byGroup(@Nullable Map<String, messagePage> pages) {
        final HashMap<String, ArrayList<modelMessageGroup>> byGroup = new HashMap<>();
        for (String idGroup : idGroups) byGroup.put(idGroup, new ArrayList<>());
        if (pages == null) return byGroup;

        for (Map.Entry<String, messagePage> page : pages.entrySet()) {
            final ArrayList<modelMessageGroup> messages = byGroup.computeIfAbsent(page.getKey(), key -> new ArrayList<>());
            for (modelMessageGroup message : page.getValue().messages()) if (message != null) messages.add(message);
        }
        return byGroup;
    }
}
