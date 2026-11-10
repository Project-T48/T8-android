package com.project_t48.t8.adapterFragment;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.PointsText;
import com.project_t48.t8.fonction.TimeFormat;
import com.project_t48.t8.fonction.Views;
import com.project_t48.t8.fonction.fonctionDate;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.fonction.Motion;
import com.project_t48.t8.fonction.ReadableText;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelUserWs;

/**
 * Ce que les lignes de message du fil de discussion ont en commun : le séparateur de jour, l'avatar
 * masqué quand l'auteur du message précédent est le même, le compteur de points, la bulle teintée aux
 * couleurs de l'utilisateur, l'animation d'arrivée. Les lignes de texte, de présence d'appel et
 * d'historique en avaient chacune leur copie, écrite de quatre façons (AF-02).
 *
 * <p>La ligne a deux layouts, {@code item_message_out} (à droite, l'utilisateur courant) et
 * {@code item_message_in} (à gauche, un autre membre), qui portent les mêmes ids : le côté ne change
 * que les couleurs, le sens de l'animation et la mention d'auteur, tout le reste se lie pareil.
 */
public abstract class MessageRowHolder extends RecyclerView.ViewHolder {

    protected final Context context;
    /**
     * La session de chat : les profils des auteurs et le cache de leurs avatars.
     */
    protected final ChatSession session;
    /**
     * Vrai pour la ligne de l'utilisateur courant (à droite), faux pour celle d'un autre membre.
     */
    protected final boolean mine;
    private final fonctionDate dates;

    protected final TextView dayView;
    /**
     * La ligne entière, que l'on touche pour les informations du message et qui s'anime à l'arrivée.
     * Depuis l'aplatissement des layouts c'est la racine de la ligne : le conteneur qui regroupait
     * avatar, bulle, points et heure sous le séparateur de jour n'existe plus.
     */
    protected final View lineView;
    protected final TextView infoView;
    protected final ImageView avatarView;
    protected final View bubbleView;
    protected final TextView textView;
    protected final TextView pointsView;

    /**
     * Une ligne de layout item_message_out ou item_message_in.
     */
    protected MessageRowHolder(@NonNull View itemView, @NonNull Context context, @NonNull ChatSession session,
                               boolean mine) {
        this(itemView, context, session, mine,
                itemView.findViewById(R.id.message_day), itemView,
                itemView.findViewById(R.id.message_info), itemView.findViewById(R.id.message_avatar),
                itemView.findViewById(R.id.message_bubble), itemView.findViewById(R.id.message_text),
                itemView.findViewById(R.id.message_points));
    }

    /**
     * Une ligne dont le layout a d'autres ids (le message avec média), qui donne ici les vues du côté
     * de {@code mine}.
     */
    protected MessageRowHolder(@NonNull View itemView, @NonNull Context context, @NonNull ChatSession session,
                               boolean mine, @NonNull TextView dayView, @NonNull View lineView, @NonNull TextView infoView,
                               @NonNull ImageView avatarView, @NonNull View bubbleView,
                               @NonNull TextView textView, @NonNull TextView pointsView) {
        super(itemView);
        this.context = context;
        this.session = session;
        this.mine = mine;
        this.dates = new fonctionDate(context);
        this.dayView = dayView;
        this.lineView = lineView;
        this.infoView = infoView;
        this.avatarView = avatarView;
        this.bubbleView = bubbleView;
        this.textView = textView;
        this.pointsView = pointsView;
    }

    /**
     * Ce que devient l'avatar masqué : {@code INVISIBLE} garde sa place, {@code GONE} la rend.
     */
    protected int hiddenAvatarVisibility() {
        return View.INVISIBLE;
    }

    /**
     * Le texte du séparateur pour un jour.
     */
    @NonNull
    protected String dayLabel(@NonNull String day) {
        return day;
    }

    /**
     * Le libellé du jour d'un message : deux messages de même libellé se suivent sous le même séparateur.
     */
    @NonNull
    protected final String dayOf(long date) {
        return dates.displayTimeString(date);
    }

    /**
     * Montre le séparateur de jour quand le message ouvre un nouveau jour, et le masque sinon : la ligne
     * recyclée ne garde pas celui du message précédent.
     */
    protected final void bindDay(@NonNull String day, @Nullable String previousDay, int position) {
        final boolean newDay = MessageRowRules.startsNewDay(position, day, previousDay);
        if (newDay) dayView.setText(dayLabel(day));
        Views.setVisible(dayView, newDay);
    }

    /**
     * L'avatar de l'auteur, masqué (la place est gardée) quand le message précédent est du même auteur
     * le même jour.
     */
    protected final void bindAvatar(@Nullable String idUser, boolean hide) {
        MessageRowRules.showAvatar(session, avatarView, idUser, hide, hiddenAvatarVisibility());
    }

    /**
     * L'avatar de l'auteur du message, masqué quand le message précédent est du même auteur le même jour.
     */
    protected final void bindAvatar(@NonNull modelMessageGroup item, @Nullable modelMessageGroup previous,
                                    @NonNull String day, @Nullable String previousDay) {
        bindAvatar(item.getIdUser(), MessageRowRules.sameAuthorSameDay(item.getIdUser(),
                previous != null ? previous.getIdUser() : null, day, previousDay));
    }

    /**
     * L'heure d'envoi sous la bulle. Celle d'un autre membre porte aussi le nom de l'auteur du message
     * (non celui de l'utilisateur courant), ou une mention d'inconnu tant que son profil n'est pas arrivé.
     */
    protected final void bindSent(@NonNull modelMessageGroup item, @Nullable modelUserWs author) {
        infoView.setText(mine ? TimeFormat.sentAt(context, item.getDate())
                : TimeFormat.sentAtBy(context, item.getDate(), author != null ? author.getName() : null));
    }

    /**
     * La bulle de l'utilisateur courant prend la couleur qu'il a choisie ; celle d'un autre membre garde
     * la sienne, fixée par le layout. À appeler une fois, à la création de la ligne, et non à chaque
     * liaison : le côté d'une ligne ne change pas, et la couleur choisie ne change qu'avec un redémarrage
     * (AF-12). La ligne des médias ne l'appelle pas : son bandeau de texte garde la couleur du layout.
     */
    protected final void tintBubble() {
        if (!mine) return;
        final int accent = fonctionUserPreferences.getColorTheme();
        final Drawable background = bubbleView.getBackground();
        // la teinte ne touche que le remplissage : sur toute la bulle, elle effacerait le liseré
        final Drawable fill = background instanceof LayerDrawable
                ? ((LayerDrawable) background.mutate()).findDrawableByLayerId(R.id.bubble_fill) : null;
        if (fill != null) fill.setTint(accent);
        else fonctionUserPreferences.tintAccent(bubbleView);

        // le texte noir du layout ne se lit pas sur toutes les couleurs d'accent (37 sur 48 font moins de 4,5:1) :
        // noir ou blanc, selon la couleur que la bulle montre vraiment (l'accent, translucide, sur le fond du thème)
        final int shown = ReadableText.over(accent, Color.alpha(ContextCompat.getColor(context, R.color.t8_bubble_own)),
                ContextCompat.getColor(context, R.color.t8_background));
        textView.setTextColor(ReadableText.on(shown));
    }

    /**
     * Écrit le compteur de points. Sa teinte (blanche ou bleu-gris selon le thème) est dans les layouts :
     * elle était posée ici à chaque liaison. Les points d'un message ont deux décimales au plus (« 0,95 »).
     */
    protected final void bindPoints(double points) {
        pointsView.setText(PointsText.number(pointsView.getResources(), points));
    }

    /**
     * Le texte que la ligne montre : celui de la dernière modification, ou celui d'origine.
     */
    @Nullable
    protected static String currentText(@NonNull modelMessageGroup item) {
        final java.util.List<com.projectt48.T6.model.modelUpdateMessage> updates = item.getUpdates();
        if (updates == null || updates.isEmpty()) return item.getMessage();
        final com.projectt48.T6.model.modelUpdateMessage latest = updates.get(updates.size() - 1);
        return latest != null ? latest.getNewMessage() : item.getMessage();
    }

    /**
     * Réécrit seulement le texte : une modification reçue ne relie pas toute la ligne.
     */
    public void showText(@NonNull modelMessageGroup item) {
        textView.setText(currentText(item));
    }

    /**
     * Réécrit seulement le compteur de points : un vote reçu ne relie pas toute la ligne.
     */
    public final void showPoints(double points) {
        bindPoints(points);
    }

    /**
     * Joue l'arrivée du message, une seule fois : la ligne glisse depuis son côté et l'avatar apparaît.
     */
    protected final void playEnter(@NonNull modelMessageGroup item) {
        if (!item.isPlayAnimation()) return;
        item.setPlayAnimation(false);
        lineView.setAnimation(Motion.load(context, mine ? R.anim.enter_by_right : R.anim.enter_by_left));
        avatarView.setAnimation(Motion.load(context, R.anim.appearance));
    }
}
