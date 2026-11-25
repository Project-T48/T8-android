package com.project_t48.t8.chat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.model.modelMessageGroup;

import java.util.function.Supplier;

/**
 * Ce que la saisie annonce aux autres membres du groupe : « il écrit » puis « il a fini ».
 *
 * <p>The announcement carries the id of its group, one static id per group (defect D15 of the tests of 2026-11-25,
 * owner's decision in HiF IL-ECRIT.md §6): the members show one line per group, naming everyone typing there
 * ({@link TypingBoard}); it used to carry the id of the message to come, which gave a line per message and per device.
 * The draft rides along for the account's other devices ({@link TypingFrames}). Cette classe décide de l'annonce et
 * garde l'identifiant du message à venir ; l'envoi lui-même appartient à l'appelant.
 */
public final class TypingPresence {

    /**
     * L'annonce que la saisie doit faire.
     */
    public enum Signal {
        /**
         * Rien à annoncer.
         */
        NONE,
        /**
         * Annoncer que l'utilisateur écrit.
         */
        TYPING,
        /**
         * Retirer l'indicateur de saisie.
         */
        STOPPED
    }

    /**
     * While the user keeps typing, the announcement is repeated this often, so that the line of the members, which goes
     * away after {@link TypingBoard#MAX_AGE_MS} without news, stays as long as the typing.
     */
    public static final long REFRESH_MS = 30_000;

    private final Supplier<String> ids;
    @Nullable
    private String idMessage;
    /** True once the typing of the message to come was announced, until its end or its message. */
    private boolean announced = false;
    private long announcedAt = 0;

    /**
     * @param ids fournit un identifiant de message neuf
     */
    public TypingPresence(@NonNull Supplier<String> ids) {
        this.ids = ids;
    }

    /**
     * What the field announces after a change of its text. It is decided from this field's own announcements (defect
     * D9 of the tests of 2026-11-24): it was decided from the lines the list showed for the account, so a device saw
     * the line of the other device of the same account and never announced its own typing, and it announced the end
     * only once its own announcement had come back from HiF.
     *
     * @param textLength la longueur du texte de la saisie après le changement
     * @param now        the time of the change
     * @return {@link Signal#TYPING} for a text that is not empty when nothing was announced, or when the last
     * announcement is {@link #REFRESH_MS} old; {@link Signal#STOPPED} for an empty text after an announcement. Effacer
     * un caractère d'un texte qui en garde d'autres ne retire pas l'indicateur.
     */
    @NonNull
    public Signal next(int textLength, long now) {
        if (textLength > 0) {
            if (announced && now - announcedAt < REFRESH_MS) return Signal.NONE;
            announced = true;
            announcedAt = now;
            return Signal.TYPING;
        }
        return announced ? Signal.STOPPED : Signal.NONE;
    }

    /** True when the typing of the message to come was announced and not ended. */
    public boolean announced() {
        return announced;
    }

    /** L'identifiant du message en cours de rédaction, créé au premier besoin. */
    @NonNull
    public String idMessage() {
        if (idMessage == null) idMessage = ids.get();
        return idMessage;
    }

    /**
     * Le message est parti, ou la saisie est retirée : le suivant aura un autre identifiant.
     */
    public void reset() {
        idMessage = null;
        announced = false;
        announcedAt = 0;
    }

    /**
     * L'annonce telle que le flux la relaie : un message sans texte, à l'identifiant du groupe, sous la clé de présence
     * (ou de fin de présence) du groupe.
     *
     * @param draft the text typed, for the account's other devices (HiF never gives it to the members); {@code null}
     *              when the drafts are not shared, {@code ""} to erase the draft everywhere
     */
    @NonNull
    public static modelMessageGroup announcement(@NonNull String idGroup, @NonNull String idUser, long date,
                                                 @NonNull String key, @Nullable String draft) {
        final modelMessageGroup message = new modelMessageGroup();
        message.setIdGroup(idGroup);
        message.setIdMessage(idGroup);
        message.setIdUser(idUser);
        message.setDate(date);
        message.setMessage(null);
        message.setKeyMessage(key);
        message.setUpdates(TypingFrames.carrying(draft, idUser, date));
        return message;
    }
}
