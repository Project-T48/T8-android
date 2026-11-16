package com.project_t48.t8.outbox;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;

/**
 * The texts waiting, oldest first, as the file holds them. A group's texts leave in the order they were written:
 * the first one of a group is always the next one sent.
 */
final class OutboxQueue {

    private final ArrayList<PendingText> texts = new ArrayList<>();

    /** @param stored the file's list ({@code null} without a file); incomplete entries are left out */
    OutboxQueue(@Nullable List<PendingText> stored) {
        if (stored == null) return;
        for (PendingText text : stored) if (text != null && text.complete()) texts.add(text);
    }

    @NonNull
    List<PendingText> entries() {
        return new ArrayList<>(texts);
    }

    /** Adds at the end; a text already kept (same message id) is not kept twice. */
    void add(@NonNull PendingText text) {
        for (PendingText kept : texts) if (kept.idMessage().equals(text.idMessage())) return;
        texts.add(text);
    }

    /** The next text of the group for this account, or {@code null}. */
    @Nullable
    PendingText next(@NonNull String idGroup, @NonNull String idUser) {
        for (PendingText text : texts) if (text.idGroup().equals(idGroup) && text.idUser().equals(idUser)) return text;
        return null;
    }

    boolean remove(@NonNull String idMessage) {
        return texts.removeIf(text -> text.idMessage().equals(idMessage));
    }

    /**
     * Drops the texts of another account: they cannot be sent with this session. The logout erases the file, so
     * only a file left by a crash during a logout can hold some.
     */
    boolean keepOnly(@NonNull String idUser) {
        return texts.removeIf(text -> !text.idUser().equals(idUser));
    }

    /** The groups with a text of this account, in the order of their oldest text. */
    @NonNull
    List<String> groups(@NonNull String idUser) {
        final LinkedHashSet<String> groups = new LinkedHashSet<>();
        for (PendingText text : texts) if (text.idUser().equals(idUser)) groups.add(text.idGroup());
        return new ArrayList<>(groups);
    }

    /** Gives up the group's texts of this account; returns how many. */
    int removeGroup(@NonNull String idGroup, @NonNull String idUser) {
        final int before = texts.size();
        texts.removeIf(text -> text.idGroup().equals(idGroup) && text.idUser().equals(idUser));
        return before - texts.size();
    }

    /** How many texts of this account wait in the group. */
    static int count(@NonNull List<PendingText> texts, @Nullable String idGroup, @Nullable String idUser) {
        int count = 0;
        for (PendingText text : texts) {
            if (Objects.equals(text.idGroup(), idGroup) && Objects.equals(text.idUser(), idUser)) count++;
        }
        return count;
    }

    /** The words of the texts of this account waiting in the group, oldest first. */
    @NonNull
    static List<String> words(@NonNull List<PendingText> texts, @Nullable String idGroup, @Nullable String idUser) {
        final List<String> words = new ArrayList<>();
        for (PendingText text : texts) {
            if (Objects.equals(text.idGroup(), idGroup) && Objects.equals(text.idUser(), idUser)) words.add(text.text());
        }
        return words;
    }
}
