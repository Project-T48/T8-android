package com.project_t48.t8.adapterFragment;

import android.content.Context;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterInternalItemMessage;
import com.project_t48.t8.design.Look;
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
 *
 * <p>UI v2 part 5: one bubble of glass holds the text, the media and the pills of the hour and the points, as
 * the text lines (one's own touched by the ambiance and without avatar); the page marks of the media are the
 * ambiance.
 */
public final class MediaMessageHolder extends MessageRowHolder {

    private final RecyclerView mediaList;
    /** The cover of a veil or of a single view (HiF FORMATS.md). */
    private final android.widget.TextView coverView;
    /** Where a survey, an event or a survey's results laid by HiF shows, in place of the media (CONTENUS-CHAT.md). */
    private final android.widget.FrameLayout cardHost;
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

        final Look look = Look.of(context);
        itemView.findViewById(R.id.media_message_bubble).setBackground(look.bubble(mine));
        dayView.setBackground(look.micro(true));
        infoView.setBackground(look.micro(true));
        pointsView.setBackground(look.micro(true));
        Look.round(avatarView);

        // le gestionnaire et le repère de page ne dépendent pas du message : ils sont posés une fois,
        // sans quoi chaque liaison ajoutait un repère de plus
        mediaList = itemView.findViewById(R.id.recyclerView_creator_for_media_content);
        cardHost = itemView.findViewById(R.id.media_message_card);
        coverView = itemView.findViewById(R.id.media_message_cover);
        coverView.setBackground(look.veil());
        final fonctionPreCachingLayoutManager layoutManager = new fonctionPreCachingLayoutManager(context);
        layoutManager.setOrientation(LinearLayoutManager.HORIZONTAL);
        layoutManager.setReverseLayout(false);
        layoutManager.setExtraLayoutSpace(context.getResources().getDisplayMetrics().widthPixels);
        mediaList.setLayoutManager(layoutManager);
        // the marks of the other pages in the secondary text, the shown one in the ambiance
        mediaList.addItemDecoration(new fonctionPagerIndicator(look.color(R.color.v2_text_secondary),
                look.ambiance().accent()));
    }

    @NonNull
    @Override
    protected String dayLabel(@NonNull String day) {
        return context.getString(R.string.message_day_on, day);
    }

    /**
     * Le bandeau de texte n'existe que pour un message écrit, modifications comprises.
     */
    @Override
    public void showText(@NonNull modelMessageGroup item) {
        final String text = currentText(item);
        Views.setVisible(bubbleView, text != null && !text.isEmpty());
        textView.setText(text);
    }

    public void bind(@NonNull modelMessageGroup item, @Nullable modelMessageGroup previous, int position) {
        // l'auteur peut être encore inconnu : la ligne s'affiche sans son avatar, le profil est demandé au passage
        session.users().await(item.getIdUser());
        final String day = dayOf(item.getDate());
        final String previousDay = previous != null ? dayOf(previous.getDate()) : null;

        showText(item);
        lineView.setOnClickListener(view -> MessageRowRules.openInfo(session, context, itemView,
                listenerActionButtonChat, currentGroup.get(), item));

        playEnter(item);
        bindPoints(item.getPoints());
        bindAvatar(item, previous, day, previousDay);
        bindDay(day, previousDay, position);

        // a card of the chat (owner, 2026-12-07: « une carte où l'on répond »): no media list, the card itself
        final com.project_t48.t8.chat.cards.ChatCard card = com.project_t48.t8.chat.cards.ChatCard.of(item);
        Views.setVisible(cardHost, card != null);
        if (card != null) com.project_t48.t8.chat.cards.ChatCards.show(context, cardHost, card);
        else cardHost.removeAllViews();

        final adapterInternalItemMessage medias = new adapterInternalItemMessage(context, item, inflaterContentMedia);
        bindMedia(item, medias);

        infoView.setText(TimeFormat.clock(context, item.getDate()));
    }

    /**
     * The media of the row, under the cover of their form (HiF FORMATS.md): blurred under a veil until touched; for a
     * single view, nothing is asked of HiF before the touch, which HiF notes as the opening.
     */
    private void bindMedia(@NonNull modelMessageGroup item, @NonNull adapterInternalItemMessage medias) {
        final com.project_t48.t8.chat.FormatViews.Cover cover =
                com.project_t48.t8.chat.FormatViews.cover(context, item, mine);
        com.project_t48.t8.chat.FormatViews.blur(mediaList, false);
        coverView.setOnClickListener(null);
        coverView.setClickable(false);
        Views.setVisible(coverView, cover != com.project_t48.t8.chat.FormatViews.Cover.NONE);
        coverView.setText(com.project_t48.t8.chat.FormatViews.coverText(context, item, cover));
        switch (cover) {
            case ONCE_SPENT -> {
                mediaList.setAdapter(null);
                Views.setVisible(mediaList, false);
                coverView.setLayoutParams(coverHeight(false));
            }
            case ONCE_CLOSED -> {
                mediaList.setAdapter(null);
                Views.setVisible(mediaList, false);
                coverView.setLayoutParams(coverHeight(false));
                coverView.setOnClickListener(view -> {
                    com.project_t48.t8.chat.FormatViews.markSeen(context, item.getIdMessage());
                    Views.setVisible(coverView, false);
                    showMedia(medias);
                });
            }
            case VEIL -> {
                showMedia(medias);
                coverView.setLayoutParams(coverHeight(true));
                com.project_t48.t8.chat.FormatViews.blur(mediaList, true);
                coverView.setOnClickListener(view -> {
                    com.project_t48.t8.chat.FormatViews.lift(item.getIdMessage());
                    com.project_t48.t8.chat.FormatViews.blur(mediaList, false);
                    Views.setVisible(coverView, false);
                });
            }
            case NONE -> showMedia(medias);
        }
    }

    private void showMedia(@NonNull adapterInternalItemMessage medias) {
        // une ligne recyclée repart du premier média, et sans média la zone n'est pas réservée
        Views.setVisible(mediaList, medias.getItemCount() != 0);
        mediaList.setAdapter(medias);
        mediaList.scrollToPosition(0);
    }

    /** Over the media, the cover takes their height; alone (nothing to show), a short line. */
    @NonNull
    private android.widget.FrameLayout.LayoutParams coverHeight(boolean overMedia) {
        final int height = overMedia ? mediaList.getLayoutParams().height
                : Math.round(72 * context.getResources().getDisplayMetrics().density);
        return new android.widget.FrameLayout.LayoutParams(android.widget.FrameLayout.LayoutParams.MATCH_PARENT, height);
    }
}
