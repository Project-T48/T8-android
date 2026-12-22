package com.project_t48.t8.chat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.model.modelMedia;
import com.projectt48.T6.model.modelMediaSend;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * The media picker entries already attached to the message being written.
 *
 * <p>The picker returns its whole table at each selection change, unchecked entries included: only those not known
 * before become attachments. This class only does that sorting; it touches neither the picker's table nor the
 * displayed list, which the caller updates from what it returns. It is only read on the display thread.
 */
public final class PickerAttachments {

    private final Set<String> attached = new HashSet<>();
    /** The entry behind each attachment it made, by the attachment's sending id: a ✕ forgets that entry. */
    private final java.util.Map<String, String> entryOfSend = new java.util.HashMap<>();
    /**
     * The entries withdrawn by their ✕ while the picker still holds them: its next table names them again, and they
     * must not come back. One the picker no longer holds (a new opening of the gallery) may be chosen again.
     */
    private final Set<String> withdrawn = new HashSet<>();
    private final Supplier<String> ids;
    private final LongSupplier clock;

    /**
     * @param ids provides the sending identifier of an attachment
     */
    public PickerAttachments(@NonNull Supplier<String> ids) {
        this(ids, System::currentTimeMillis);
    }

    PickerAttachments(@NonNull Supplier<String> ids, @NonNull LongSupplier clock) {
        this.ids = ids;
        this.clock = clock;
    }

    /**
     * The attachments this table adds, in the table's order: one for each key not known before, which stays known
     * afterwards. Nothing for a missing or empty table, nor for a key already attached — even unchecked since then.
     *
     * @param table the picker's table: the entry's identifier, and the media it carries
     */
    @NonNull
    public List<modelMediaSend> added(@Nullable Map<String, modelMedia> table) {
        final List<modelMediaSend> added = new ArrayList<>();
        if (table == null) return added;

        withdrawn.retainAll(table.keySet());
        for (Map.Entry<String, modelMedia> entry : table.entrySet()) {
            if (withdrawn.contains(entry.getKey())) continue;
            if (!attached.add(entry.getKey())) continue;

            final modelMediaSend media = new modelMediaSend();
            media.setMediaSelectedBrut(entry.getValue());
            media.setDate(clock.getAsLong());
            media.setIdSend(ids.get());
            entryOfSend.put(media.getIdSend(), entry.getKey());
            added.add(media);
        }
        return added;
    }

    /**
     * Forgets all entries: the list of attachments is emptied (sending, another group).
     */
    public void clear() {
        attached.clear();
        entryOfSend.clear();
        withdrawn.clear();
    }

    /**
     * The attachment {@code idSend} is withdrawn by its ✕ (UI v2 part 5): its entry is no longer attached, and the
     * tables of the same opening of the gallery, which still name it, do not attach it again. Nothing for an
     * attachment that did not come from the picker (the camera).
     */
    public void forget(@Nullable String idSend) {
        final String entry = idSend != null ? entryOfSend.remove(idSend) : null;
        if (entry == null) return;
        attached.remove(entry);
        withdrawn.add(entry);
    }

    /**
     * The number of attached entries.
     */
    public int size() {
        return attached.size();
    }
}
