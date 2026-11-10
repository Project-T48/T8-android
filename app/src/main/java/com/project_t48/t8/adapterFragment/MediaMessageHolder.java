package com.project_t48.t8.adapterFragment;

import android.content.Context;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterInternalItemMessage;
import com.project_t48.t8.fonction.TimeFormat;
import com.project_t48.t8.fonction.Views;
import com.project_t48.t8.fonction.fonctionPagerIndicator;
import com.project_t48.t8.fonction.fonctionPreCachingLayoutManager;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelGroup;

import java.util.function.Supplier;
import com.projectt48.T6.model.modelMessageGroup;

/**
 * La ligne d'un message avec médias : le bandeau de texte quand le message en a un, la liste
 * horizontale des médias et son repère de page, le compteur de points, l'avatar et l'heure d'envoi.
 *
 * <p>Son layout porte les deux côtés (avatar et compteur de chacun) ; la ligne n'en garde qu'un, celui
 * de son type (à droite pour l'utilisateur courant), et referme l'autre une fois pour toutes.
 */
public final class MediaMessageHolder extends MessageRowHolder {

    private final RecyclerView mediaList;
    private final adapterInternalItemMessage.inflaterContentMedia inflaterContentMedia;
    private final fonctionT8Dialog.ListenerActionButtonChat listenerActionButtonChat;
    /**
     * Le groupe affiché, lu au toucher : une ligne recyclée d'un groupe à l'autre ne garde pas celui de sa création.
     */
    private final Supplier<modelGroup> currentGroup;

    public MediaMessageHolder(@NonNull View itemView, @NonNull Context context, @NonNull ChatSession session,
                              boolean mine,
                              fonctionT8Dialog.ListenerActionButtonChat listenerActionButtonChat,
                              adapterInternalItemMessage.inflaterContentMedia inflaterContentMedia,
                              Supplier<modelGroup> currentGroup) {
        super(itemView, context, session, mine,
                itemView.findViewById(R.id.layoutTime_for_media_content),
                itemView,
                itemView.findViewById(R.id.txtInfo_creator_for_media_content),
                itemView.findViewById(mine ? R.id.image_message_creator_for_media_content
                        : R.id.image_message_friend_for_media_content),
                itemView.findViewById(R.id.layout_text_media_content),
                itemView.findViewById(R.id.txtMessage_creator_for_media_content),
                itemView.findViewById(mine ? R.id.text_number_creator_for_media_content
                        : R.id.text_number_friend_for_media_content));
        this.listenerActionButtonChat = listenerActionButtonChat;
        this.inflaterContentMedia = inflaterContentMedia;
        this.currentGroup = currentGroup;

        // le côté de l'autre referme son avatar et son compteur ; celui de la ligne montre le compteur
        Views.setVisible(itemView.findViewById(mine ? R.id.image_message_friend_for_media_content
                : R.id.image_message_creator_for_media_content), false);
        Views.setVisible(itemView.findViewById(mine ? R.id.text_number_friend_for_media_content
                : R.id.text_number_creator_for_media_content), false);
        pointsView.setVisibility(View.VISIBLE);

        // le gestionnaire et le repère de page ne dépendent pas du message : ils sont posés une fois,
        // sans quoi chaque liaison ajoutait un repère de plus
        mediaList = itemView.findViewById(R.id.recyclerView_creator_for_media_content);
        final fonctionPreCachingLayoutManager layoutManager = new fonctionPreCachingLayoutManager(context);
        layoutManager.setOrientation(LinearLayoutManager.HORIZONTAL);
        layoutManager.setReverseLayout(false);
        layoutManager.setExtraLayoutSpace(context.getResources().getDisplayMetrics().widthPixels);
        mediaList.setLayoutManager(layoutManager);
        mediaList.addItemDecoration(new fonctionPagerIndicator(
                ContextCompat.getColor(context, R.color.color_Red_Dark), ContextCompat.getColor(context, R.color.color_Blue_Dark)));
    }

    @Override
    protected int hiddenAvatarVisibility() {
        // la place de l'avatar masqué est rendue au bandeau de texte, qui s'étend jusqu'au bord
        return View.GONE;
    }

    @NonNull
    @Override
    protected String dayLabel(@NonNull String day) {
        return context.getString(R.string.message_day_on, day);
    }

    public void bind(@NonNull modelMessageGroup item, @Nullable modelMessageGroup previous, int position) {
        // l'auteur peut être encore inconnu : la ligne s'affiche sans son avatar, le profil est demandé au passage
        session.users().await(item.getIdUser());
        final String day = dayOf(item.getDate());
        final String previousDay = previous != null ? dayOf(previous.getDate()) : null;

        // le bandeau de texte n'existe que pour un message écrit
        Views.setVisible(bubbleView, item.getMessage() != null && !item.getMessage().isEmpty());
        if (item.getUpdates().isEmpty()) {
            textView.setText(item.getMessage());
        } else {
            textView.setText(item.getUpdates().get(item.getUpdates().size() - 1).getNewMessage());
        }
        lineView.setOnClickListener(view -> MessageRowRules.openInfo(session, context, itemView,
                listenerActionButtonChat, currentGroup.get(), item));

        playEnter(item);
        bindPoints(item.getPoints());
        bindAvatar(item, previous, day, previousDay);
        bindDay(day, previousDay, position);

        final adapterInternalItemMessage medias = new adapterInternalItemMessage(context, item, inflaterContentMedia);
        // une ligne recyclée repart du premier média, et sans média la zone n'est pas réservée
        Views.setVisible(mediaList, medias.getItemCount() != 0);
        mediaList.setAdapter(medias);
        mediaList.scrollToPosition(0);

        infoView.setText(TimeFormat.sentAt(context, item.getDate()));
    }
}
