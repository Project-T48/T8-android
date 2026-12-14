package com.project_t48.t8.fonction;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.client.AppAccount;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelCircle;
import com.projectt48.T6.model.modelCircleRights;
import com.projectt48.T7.account.CircleRule;
import com.projectt48.T7.account.MediaKind;
import com.projectt48.T7.chat.UserDirectory;

import java.util.List;

/**
 * Les droits de cercle d'un utilisateur, <b>tels que HiF les a calculés</b> (décision du propriétaire, 2026-11-09 :
 * HiF est la seule source de vérité). Depuis la phase 5 de HiF T8-VERS-T7.md, la règle est celle de T7
 * ({@link CircleRule}, lue par {@code AppAccount.state()}) ; cette classe ne garde que le passage par la session de chat
 * et les identifiants de ressources d'Android ({@code R.integer.IMAGE}…).
 *
 * <p>Tant que HiF n'a rien dit, la règle n'est pas résolue ({@link #isResolved()}) et rend des valeurs nulles : aucun
 * droit n'est inventé par l'application. Le serveur applique de toute façon les siens.
 */
public class fonctionCompilCircleRule {

    @NonNull
    private final CircleRule rule;

    /**
     * @param session le profil de l'utilisateur se lit dans la session de chat
     */
    public fonctionCompilCircleRule(@NonNull ChatSession session, @Nullable String idUser) {
        this.rule = AppAccount.state().rule(session.users(), idUser);
    }

    /**
     * La règle d'un utilisateur d'après ce qu'on lui donne. Les tests la construisent ainsi, sans préférences ni flux.
     *
     * @param circles le catalogue des cercles, ou {@code null} tant qu'il n'est pas reçu
     * @param rights  les droits calculés par HiF, pour l'utilisateur connecté ; {@code null} sinon
     */
    fonctionCompilCircleRule(@NonNull UserDirectory users, @Nullable String idUser, @Nullable List<modelCircle> circles,
                             @Nullable modelCircleRights rights) {
        this.rule = CircleRule.of(users.await(idUser), circles, rights);
    }

    /** La durée d'affichage des messages d'un auteur, sans lire le catalogue des cercles : chaque ligne du chat la demande. */
    public static long timeDisplayOf(@NonNull ChatSession session, @Nullable String idUser) {
        return AppAccount.state().timeDisplayOf(session.users(), idUser);
    }

    /** Vrai quand HiF a dit le cercle tenu et que le catalogue le connaît. */
    public boolean isResolved() {
        return rule.isResolved();
    }

    /** Le cercle du catalogue qui porte cet identifiant, {@code null} s'il est inconnu. */
    @Nullable
    public modelCircle getModelForCircle(@Nullable String idCircle) {
        return rule.circle(idCircle);
    }

    /** Le cercle tenu, calculé par HiF ; {@code null} tant qu'il ne l'a pas dit ou que le catalogue manque. */
    @Nullable
    public modelCircle getActualCircle() {
        return rule.actualCircle();
    }

    /** Le niveau de loi du cercle tenu, 0 s'il n'est pas connu. */
    public int getLawnLevel() {
        return rule.lawLevel();
    }

    /** La durée d'affichage des messages, en millisecondes ; 0 tant que HiF ne l'a pas dite. */
    public long getTimeDisplayMessageRule() {
        return rule.timeDisplay();
    }

    /** La taille maximale d'un média, en Mo (utilisateur connecté). */
    public int getSizeRule() {
        return rule.sizeMegabytes();
    }

    /** Le plafond d'une image en octets, pour le comparer à la longueur réelle d'un fichier. */
    public long getSizeRuleBytes() {
        return rule.sizeBytes();
    }

    /** Le plafond de durée d'une vidéo ou d'un son, en minutes : les heures d'affichage lues en minutes. */
    public long getMediaDurationRuleMinutes() {
        return rule.mediaDurationMinutes();
    }

    /** The forms of a message this circle opens (HiF FORMATS.md): the classic one and the text card always. */
    @NonNull
    public List<com.projectt48.T6.model.format.enumMessageFormat> openFormats() {
        return com.projectt48.T7.chat.MessageFormats.open(rule);
    }

    /** Le plafond de durée d'un média, en minutes, pour une durée d'affichage en millisecondes (heures → minutes). */
    public static long mediaDurationLimitMinutes(long displayMs) {
        return CircleRule.mediaDurationLimitMinutes(displayMs);
    }

    /** La durée d'une vidéo en minutes, arrondie vers le haut. */
    public static long videoDurationMinutes(long durationMs) {
        return CircleRule.videoDurationMinutes(durationMs);
    }

    /** La taille d'une image en Mo, arrondie vers le haut. */
    public static long imageSizeMegabytes(long bytes) {
        return CircleRule.imageSizeMegabytes(bytes);
    }

    /** Le nombre de médias d'un message (utilisateur connecté). */
    public int getNumberRule() {
        return rule.mediaCount();
    }

    /** Le nombre d'utilisateurs d'une conversation privée (utilisateur connecté). */
    public int getNumberUserConversRule() {
        return rule.conversationMembers();
    }

    /**
     * Vrai si le cercle tenu permet d'envoyer ce type de média ({@code R.integer.IMAGE}, {@code VIDEO}, {@code SON}).
     *
     * @param defaultValue la réponse tant que HiF n'a pas rendu les droits
     */
    public boolean infoCircleWs(int valeurRecherche, boolean defaultValue) {
        // les identifiants de ressources ne sont plus des constantes de compilation depuis AGP 8 : pas de switch
        if (valeurRecherche == R.integer.IMAGE) return rule.grants(MediaKind.IMAGE, defaultValue);
        if (valeurRecherche == R.integer.VIDEO) return rule.grants(MediaKind.VIDEO, defaultValue);
        if (valeurRecherche == R.integer.SON) return rule.grants(MediaKind.SOUND, defaultValue);
        return defaultValue;
    }
}
