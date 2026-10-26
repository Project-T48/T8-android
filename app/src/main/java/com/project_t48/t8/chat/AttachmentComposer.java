package com.project_t48.t8.chat;

import android.content.Context;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.adapter.adapterPicker;
import com.project_t48.t8.adapter.adapterSendMediaContent;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionIdUtil;
import com.project_t48.t8.fonction.fonctionPickerSelect;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.enums.enumLength;
import com.projectt48.T6.model.modelMedia;
import com.projectt48.T6.model.modelMediaSend;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Les pièces jointes du message en cours de rédaction : la bande de vignettes au-dessus de la saisie,
 * et ce qui l'alimente — le sélecteur de médias et la caméra.
 *
 * <p>La liste des vignettes appartient à cette classe, jamais à une autre conversation ; elle ne bouge
 * que sur le fil d'affichage. Les pièces jointes ne suivent pas l'utilisateur d'un groupe à l'autre.
 */
public final class AttachmentComposer implements fonctionPickerSelect.FonctionPickerResult {

    private final RecyclerView strip;
    private final adapterSendMediaContent tiles;
    /**
     * Les entrées du sélecteur déjà jointes.
     */
    private final PickerAttachments fromPicker =
            new PickerAttachments(() -> fonctionIdUtil.generate(enumLength.idMedium));

    /**
     * @param strip la bande de vignettes
     */
    public AttachmentComposer(@NonNull Context context, @NonNull RecyclerView strip) {
        this.strip = strip;
        this.tiles = new adapterSendMediaContent(context);
        strip.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false));
        strip.setAdapter(tiles);
    }

    /**
     * Un groupe s'ouvre : les pièces jointes de l'ancien ne le suivent pas, et la bande se cache.
     */
    public void onGroupOpened() {
        clear();
        fonctionUserPreferences.ApplyThemeForView(strip, -1);
    }

    /**
     * Vrai quand au moins une pièce est jointe.
     */
    public boolean hasAttachments() {
        return tiles.getItemCount() != 0;
    }

    /**
     * Une copie des pièces jointes, dans l'ordre : celles du sélecteur comme celles de la caméra.
     */
    @NonNull
    public ArrayList<modelMediaSend> snapshot() {
        return tiles.snapshot();
    }

    /**
     * Joint un média pris par la caméra. À appeler sur le fil d'affichage.
     */
    public void addFromCamera(@NonNull modelMediaSend media) {
        strip.setVisibility(View.VISIBLE);
        media.setPosition(tiles.getItemCount());
        tiles.add(media);
    }

    /**
     * Retire toutes les pièces jointes et cache la bande.
     */
    public void clear() {
        fromPicker.clear();
        tiles.clear();
        strip.setVisibility(View.GONE);
    }

    /**
     * Le sélecteur rend sa table entière à chaque changement de sélection. Les entrées qu'on ne connaît
     * pas deviennent des pièces jointes ; une entrée décochée depuis reste jointe.
     *
     * <p>La table appartient au sélecteur : elle n'est pas modifiée ici.
     *
     * @param multipleSelect la table du sélecteur
     * @param remove         inutilisé : le sélecteur le laisse à {@code null}
     */
    @Override
    public void PickerResult(@Nullable ConcurrentHashMap<String, adapterPicker.selected> multipleSelect, Boolean remove) {
        // la liste des pièces jointes ne bouge que sur le fil d'affichage : le sélecteur répond depuis ses fils
        fonctionCallHandlerSecure.runOnUiThread(() -> applyPickerResult(multipleSelect));
    }

    private void applyPickerResult(@Nullable ConcurrentHashMap<String, adapterPicker.selected> multipleSelect) {
        if (multipleSelect == null || multipleSelect.isEmpty()) return;

        final Map<String, modelMedia> table = new LinkedHashMap<>();
        for (Map.Entry<String, adapterPicker.selected> entry : multipleSelect.entrySet()) {
            table.put(entry.getKey(), entry.getValue().getMediaSelectedBrut());
        }
        for (modelMediaSend added : fromPicker.added(table)) {
            tiles.add(added);
        }
        strip.setVisibility(View.VISIBLE);
    }
}
