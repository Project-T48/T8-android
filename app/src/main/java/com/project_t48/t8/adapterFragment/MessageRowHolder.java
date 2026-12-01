package com.project_t48.t8.adapterFragment;

import android.content.Context;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.fonction.PointsText;
import com.project_t48.t8.fonction.TimeFormat;
import com.project_t48.t8.fonction.Views;
import com.project_t48.t8.fonction.fonctionDate;
import com.project_t48.t8.fonction.Motion;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelUserWs;

/**
 * Ce que les lignes de message du fil de discussion ont en commun : le séparateur de jour, l'avatar
 * masqué quand l'auteur du message précédent est le même, le compteur de points, la bulle de verre,
 * l'animation d'arrivée. Les lignes de texte, de présence d'appel et
 * d'historique en avaient chacune leur copie, écrite de quatre façons (AF-02).
 *
 * <p>La ligne a deux layouts, {@code item_message_out} (à droite, l'utilisateur courant) et
 * {@code item_message_in} (à gauche, un autre membre), qui portent les mêmes ids : le côté ne change
 * que les couleurs, le sens de l'animation et la mention d'auteur, tout le reste se lie pareil.
 *
 * <p>UI v2, part 5 (owner, 2026-12-01: « Bulle de verre + pastilles »): one's own message has no avatar and
 * its bubble is touched by the ambiance; a received one has the round avatar on the first message of a
 * series and the neutral glass; the author, the hour and the points are small pills inside the bubble.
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
    /** The author's pill of a received message; {@code null} on a line that has none (the media line). */
    @Nullable
    protected final TextView authorView;

    /**
     * Une ligne de layout item_message_out ou item_message_in.
     */
    protected MessageRowHolder(@NonNull View itemView, @NonNull Context context, @NonNull ChatSession session,
                               boolean mine) {
        this(itemView, context, session, mine,
                itemView.findViewById(R.id.message_day), itemView,
                itemView.findViewById(R.id.message_info), itemView.findViewById(R.id.message_avatar),
                itemView.findViewById(R.id.message_bubble), itemView.findViewById(R.id.message_text),
                itemView.findViewById(R.id.message_points), itemView.findViewById(R.id.message_author));
        dress();
    }

    /**
     * Une ligne dont le layout a d'autres ids (le message avec média), qui donne ici les vues du côté
     * de {@code mine}.
     */
    protected MessageRowHolder(@NonNull View itemView, @NonNull Context context, @NonNull ChatSession session,
                               boolean mine, @NonNull TextView dayView, @NonNull View lineView, @NonNull TextView infoView,
                               @NonNull ImageView avatarView, @NonNull View bubbleView,
                               @NonNull TextView textView, @NonNull TextView pointsView) {
        this(itemView, context, session, mine, dayView, lineView, infoView, avatarView, bubbleView, textView,
                pointsView, null);
    }

    private MessageRowHolder(@NonNull View itemView, @NonNull Context context, @NonNull ChatSession session,
                             boolean mine, @NonNull TextView dayView, @NonNull View lineView,
                             @NonNull TextView infoView, @NonNull ImageView avatarView, @NonNull View bubbleView,
                             @NonNull TextView textView, @NonNull TextView pointsView,
                             @Nullable TextView authorView) {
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
        this.authorView = authorView;
    }

    /**
     * Lays the v2 glass on a text line: the bubble ({@link Look#bubble}), the day and the small pills as round
     * micro-cards, the avatar round. Once, when the line is made: its side never changes, and the next lines
     * read the ambiance again.
     */
    private void dress() {
        final Look look = Look.of(context);
        bubbleView.setBackground(look.bubble(mine));
        dayView.setBackground(look.micro(true));
        infoView.setBackground(look.micro(true));
        pointsView.setBackground(look.micro(true));
        if (authorView != null) authorView.setBackground(look.micro(true));
        Look.round(avatarView);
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
     * le même jour. One's own message never shows it (part 5): its place goes to the bubble.
     */
    protected final void bindAvatar(@Nullable String idUser, boolean hide) {
        if (mine) MessageRowRules.showAvatar(session, avatarView, idUser, true, View.GONE);
        else MessageRowRules.showAvatar(session, avatarView, idUser, hide, hiddenAvatarVisibility());
    }

    /**
     * L'avatar de l'auteur du message, masqué quand le message précédent est du même auteur le même jour.
     */
    protected final void bindAvatar(@NonNull modelMessageGroup item, @Nullable modelMessageGroup previous,
                                    @NonNull String day, @Nullable String previousDay) {
        // a line of the feed before (a member left) is nobody's message: the avatar shows again after it
        bindAvatar(item.getIdUser(), MessageRowRules.sameAuthorSameDay(item.getIdUser(),
                previous != null && !com.project_t48.t8.chat.FeedLines.isLine(previous) ? previous.getIdUser() : null,
                day, previousDay));
    }

    /**
     * L'heure d'envoi, dans sa pastille. Un message d'un autre membre montre aussi le nom de son auteur
     * dans la sienne (non celui de l'utilisateur courant), ou une mention d'inconnu tant que son profil
     * n'est pas arrivé.
     */
    protected final void bindSent(@NonNull modelMessageGroup item, @Nullable modelUserWs author) {
        infoView.setText(TimeFormat.clock(context, item.getDate()));
        if (authorView == null) return;
        Views.setVisible(authorView, !mine);
        if (!mine) authorView.setText(TimeFormat.author(author != null ? author.getName() : null));
    }

    /**
     * Écrit le compteur de points, dans sa pastille. Les points d'un message ont deux décimales au plus (« 0,95 »).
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
