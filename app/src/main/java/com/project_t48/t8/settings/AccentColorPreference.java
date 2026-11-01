package com.project_t48.t8.settings;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.project_t48.t8.R;

/**
 * La ligne « couleur d'accentuation » des réglages : une pastille de la couleur d'accent, qui ouvre
 * le sélecteur de couleurs quand on la touche.
 *
 * <p>La préférence ne sait pas ouvrir le sélecteur (c'est une fenêtre de l'écran) : elle dit au
 * {@link Opener} sur quelle vue s'ancrer. Pendant que le sélecteur est ouvert, {@link #preview} montre la
 * couleur touchée sans rien enregistrer ; à sa fermeture, {@link #choose} enregistre la couleur choisie —
 * et seulement si elle a changé, ce que l'ancien écran ne contrôlait pas : fermer le sélecteur sans rien
 * toucher enregistrait la couleur zéro (FR-41).
 */
public final class AccentColorPreference extends Preference {

    /**
     * Ouvre le sélecteur de couleurs, ancré sous la pastille.
     */
    public interface Opener {
        void open(@NonNull View anchor);
    }

    @Nullable
    private Opener opener;
    @Nullable
    private CardView swatch;
    /**
     * La couleur montrée par le sélecteur ouvert, ou {@code null} : alors la pastille montre la couleur conservée.
     */
    @Nullable
    private Integer previewed;

    public AccentColorPreference(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setWidgetLayoutResource(R.layout.preference_accent_swatch);
    }

    public void setOpener(@Nullable Opener opener) {
        this.opener = opener;
    }

    @Override
    public void onBindViewHolder(@NonNull PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        swatch = (CardView) holder.findViewById(R.id.accent_swatch);
        showColor();
    }

    @Override
    protected void onClick() {
        if (opener != null && swatch != null) opener.open(swatch);
    }

    /**
     * Montre la couleur touchée dans le sélecteur, sans l'enregistrer.
     */
    public void preview(int color) {
        previewed = color;
        showColor();
    }

    /**
     * Le sélecteur est fermé : enregistre la couleur choisie, ou revient à la couleur conservée si
     * aucune n'a été choisie ou si c'est la même.
     *
     * <p>{@code callChangeListener} passe avant l'écriture : l'écran y demande de relancer l'application,
     * et peut refuser le changement.
     *
     * @param color la dernière couleur touchée, ou {@code null} si le sélecteur a été fermé sans choix
     */
    public void choose(@Nullable Integer color) {
        previewed = null;
        if (color != null && color != getPersistedInt(color) && callChangeListener(color)) {
            persistInt(color);
        }
        showColor();
    }

    private void showColor() {
        if (swatch == null) return;

        // la couleur conservée est celle de l'utilisateur, ou la première de la palette s'il n'en a pas choisi
        swatch.setCardBackgroundColor(previewed != null ? previewed : getPersistedInt(0));
    }
}
