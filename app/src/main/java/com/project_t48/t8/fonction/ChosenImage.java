package com.project_t48.t8.fonction;

import android.graphics.Bitmap;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.project_t48.t8.model.PickerItem;
import com.projectt48.T6.enums.enumRefMedia;

import java.io.File;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * L'image qu'un écran fait choisir à l'utilisateur dans la galerie ou à la caméra : le fond d'un nouveau groupe,
 * la photo de profil à l'inscription. Elle retient le chemin du fichier choisi et en donne un aperçu réduit.
 *
 * <p>Le décodage se fait sur le groupe de fils d'entrées-sorties ({@link UiExecutors#io()}), jamais sur le fil
 * d'affichage : une photo de 12 Mpx décodée en pleine taille y gelait l'écran et pouvait épuiser la mémoire. Seul
 * le résultat est rendu à l'écran, sur le fil d'affichage, et seulement s'il est encore celui du dernier choix
 * (deux choix rapprochés ne se dépassent pas) et si le fragment est toujours attaché.
 */
public final class ChosenImage implements fonctionPickerSelect.FonctionPickerResult, fonctionT8Dialog.ActionCamera {

    /**
     * Le côté, en pixels, de l'aperçu décodé.
     */
    private static final int PREVIEW_PX = 200;

    @NonNull
    private final Fragment host;
    @NonNull
    private final Consumer<Bitmap> onPreview;
    @Nullable
    private volatile String path;
    /**
     * Le numéro du dernier choix : un aperçu qui arrive après un choix plus récent est ignoré.
     */
    private final AtomicInteger latest = new AtomicInteger();

    /**
     * @param host      le fragment de l'écran : l'aperçu n'est rendu que tant qu'il est attaché
     * @param onPreview reçoit, sur le fil d'affichage, l'aperçu de l'image choisie, ou {@code null} quand
     *                  il n'y en a plus (rien n'est choisi, ou le fichier ne se lit pas)
     */
    public ChosenImage(@NonNull Fragment host, @NonNull Consumer<Bitmap> onPreview) {
        this.host = host;
        this.onPreview = onPreview;
    }

    /**
     * Le chemin du fichier choisi, ou {@code null} quand rien n'est choisi.
     */
    @Nullable
    public String path() {
        return path;
    }

    /**
     * Reprend un choix déjà fait (après une rotation de l'écran), sans en donner l'aperçu : la vue n'existe pas
     * encore. {@link #showPreview()} le donne une fois la vue créée.
     */
    public void restore(@Nullable String saved) {
        path = normalized(saved);
    }

    /**
     * Redonne l'aperçu du choix courant, par exemple à la création de la vue de l'écran ; sans choix, rien
     * n'est touché.
     */
    public void showPreview() {
        final String current = path;
        if (current != null) render(current);
    }

    @Nullable
    private static String normalized(@Nullable String candidate) {
        return candidate != null && !candidate.isEmpty() ? candidate : null;
    }

    private void choose(@Nullable String newPath) {
        path = normalized(newPath);
        final String current = path;
        if (current == null) deliver(latest.incrementAndGet(), null);
        else render(current);
    }

    private void render(@NonNull String current) {
        final int mine = latest.incrementAndGet();
        UiExecutors.io().execute(() ->
                deliver(mine, fonctionDecodeBitmap.decodeSampledBitmapFromResource(current, PREVIEW_PX, PREVIEW_PX)));
    }

    private void deliver(int mine, @Nullable Bitmap bitmap) {
        UiExecutors.runOnUiThread(() -> {
            if (mine == latest.get() && host.isAdded()) onPreview.accept(bitmap);
        });
    }

    /**
     * Le sélecteur de la galerie rend sa table à chaque changement : le premier élément choisi devient l'image,
     * et rien n'est choisi quand tous sont décochés.
     */
    @Override
    public void PickerResult(@NonNull ConcurrentHashMap<String, PickerItem> list, Boolean remove) {
        String chosen = null;
        for (Map.Entry<String, PickerItem> entry : list.entrySet()) {
            if (entry.getValue().isSelected()) {
                chosen = entry.getValue().getMedia().getPath();
                break;
            }
        }
        choose(chosen);
    }

    /**
     * La photo prise devient l'image, comme un choix dans la galerie.
     */
    @Override
    public void CameraAction(boolean sendImmediately, enumRefMedia type, File media) {
        if (type != enumRefMedia.simpleImage || media == null) return;
        choose(media.getAbsolutePath());
    }
}
