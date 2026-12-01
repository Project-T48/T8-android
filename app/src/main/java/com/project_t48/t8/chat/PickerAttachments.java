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
 * Les entrées du sélecteur de médias déjà jointes au message en cours de rédaction.
 *
 * <p>Le sélecteur rend sa table entière à chaque changement de sélection, entrées décochées comprises :
 * seules celles qu'on ne connaissait pas deviennent des pièces jointes. Cette classe ne fait que ce
 * tri ; elle ne touche ni la table du sélecteur ni la liste affichée, que l'appelant met à jour d'après
 * ce qu'elle rend. Elle n'est lue que sur le fil d'affichage.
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
     * @param ids fournit l'identifiant d'envoi d'une pièce jointe
     */
    public PickerAttachments(@NonNull Supplier<String> ids) {
        this(ids, System::currentTimeMillis);
    }

    PickerAttachments(@NonNull Supplier<String> ids, @NonNull LongSupplier clock) {
        this.ids = ids;
        this.clock = clock;
    }

    /**
     * Les pièces jointes que cette table ajoute, dans l'ordre de la table : une pour chaque clé qu'on ne
     * connaissait pas, qui reste connue ensuite. Rien pour une table absente ou vide, ni pour une clé
     * déjà jointe — même décochée depuis.
     *
     * @param table la table du sélecteur : l'identifiant de l'entrée, et le média qu'elle porte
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
     * Oublie toutes les entrées : la liste des pièces jointes est vidée (envoi, autre groupe).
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
     * Le nombre d'entrées jointes.
     */
    public int size() {
        return attached.size();
    }
}
