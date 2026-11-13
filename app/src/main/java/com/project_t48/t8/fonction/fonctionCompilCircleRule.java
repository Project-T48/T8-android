package com.project_t48.t8.fonction;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.enumClass.enumParamCircle;
import com.project_t48.t8.session.ChatSession;
import com.project_t48.t8.session.UserDirectory;
import com.projectt48.T6.model.modelCircle;
import com.projectt48.T6.model.modelCircleRights;
import com.projectt48.T6.model.modelUserWs;

import java.util.ArrayList;
import java.util.List;

/**
 * Les droits de cercle d'un utilisateur, <b>tels que HiF les a calculés</b> (décision du propriétaire, 2026-11-09 :
 * HiF est la seule source de vérité). L'application ne les déduit plus des cercles et des achats.
 *
 * <ul>
 *   <li>pour l'utilisateur connecté : ses droits complets ({@code modelCircleRights}), relus au démarrage, après un
 *       achat et quand le flux annonce un changement ({@link CircleRightsSync}) ;</li>
 *   <li>pour un autre utilisateur : ce que son profil public porte, le cercle tenu et la durée d'affichage de ses
 *       messages.</li>
 * </ul>
 *
 * <p>Tant que HiF n'a rien dit, la règle n'est pas résolue ({@link #isResolved()}) et rend des valeurs nulles : aucun
 * droit n'est inventé par l'application. Le serveur applique de toute façon les siens.
 */
public class fonctionCompilCircleRule {

    /** Le profil public, ou {@code null} tant que le serveur ne l'a pas rendu. */
    @Nullable
    private final modelUserWs userWs;
    /** Les droits complets, connus pour l'utilisateur connecté seulement. */
    @Nullable
    private final modelCircleRights rights;
    @NonNull
    private final List<modelCircle> listOfCircle;

    /**
     * @param session le profil de l'utilisateur se lit dans la session de chat
     */
    public fonctionCompilCircleRule(@NonNull ChatSession session, @Nullable String idUser) {
        this(session.users(), idUser, fonctionUserPreferences.getCircleAll(),
                idUser != null && idUser.equals(fonctionUserPreferences.getIdUserCurrent())
                        ? fonctionUserPreferences.getCircleRights() : null);
    }

    /**
     * La règle d'un utilisateur d'après ce qu'on lui donne. Les tests la construisent ainsi, sans préférences ni flux.
     *
     * @param circles le catalogue des cercles, ou {@code null} tant qu'il n'est pas reçu
     * @param rights  les droits calculés par HiF, pour l'utilisateur connecté ; {@code null} sinon
     */
    fonctionCompilCircleRule(@NonNull UserDirectory users, @Nullable String idUser, @Nullable List<modelCircle> circles,
                             @Nullable modelCircleRights rights) {
        this.userWs = users.await(idUser);
        this.listOfCircle = circles != null ? circles : new ArrayList<>();
        this.rights = rights;
    }

    /**
     * La durée d'affichage des messages d'un auteur, comme {@link #getTimeDisplayMessageRule()}, sans lire le
     * catalogue des cercles, qu'elle n'utilise pas : la durée d'affichage de chaque ligne du chat se demande ici,
     * et la règle entière relisait le catalogue depuis le disque à chaque demande.
     */
    public static long timeDisplayOf(@NonNull ChatSession session, @Nullable String idUser) {
        if (idUser != null && idUser.equals(fonctionUserPreferences.getIdUserCurrent())) {
            final modelCircleRights rights = fonctionUserPreferences.getCircleRights();
            if (rights != null) return rights.timeDisplay();
        }
        final modelUserWs user = session.users().await(idUser);
        return user != null ? user.getTimeDisplay() : 0;
    }

    /** Le cercle tenu selon HiF, ou {@code null} s'il ne l'a pas encore dit. */
    @Nullable
    private String idCircleHeld() {
        if (rights != null && notEmpty(rights.idCircle())) return rights.idCircle();
        if (userWs != null && notEmpty(userWs.getIdCircle())) return userWs.getIdCircle();
        return null;
    }

    private static boolean notEmpty(@Nullable String value) {
        return value != null && !value.isEmpty();
    }

    /**
     * Vrai quand HiF a dit le cercle tenu et que le catalogue le connaît. Sinon les valeurs rendues sont nulles, et un
     * appelant qui garde le résultat ne doit pas le figer.
     */
    public boolean isResolved() {
        return getActualCircle() != null;
    }

    /** Le cercle du catalogue qui porte cet identifiant, {@code null} s'il est inconnu. */
    @Nullable
    public modelCircle getModelForCircle(@Nullable String idCircle) {
        if (idCircle == null) return null;
        for (modelCircle circle : listOfCircle) {
            if (idCircle.equals(circle.getIdCircle())) return circle;
        }
        return null;
    }

    /** Le cercle tenu, calculé par HiF ; {@code null} tant qu'il ne l'a pas dit ou que le catalogue manque. */
    @Nullable
    public modelCircle getActualCircle() {
        return getModelForCircle(idCircleHeld());
    }

    /** Le niveau de loi du cercle tenu, 0 s'il n'est pas connu. */
    public int getLawnLevel() {
        if (rights != null) return rights.lawLevel();
        final modelCircle circle = getActualCircle();
        return circle != null ? circle.getLawLevel() : 0;
    }

    /** La durée d'affichage des messages, en millisecondes ; 0 tant que HiF ne l'a pas dite. */
    public long getTimeDisplayMessageRule() {
        if (rights != null) return rights.timeDisplay();
        return userWs != null ? userWs.getTimeDisplay() : 0;
    }

    /** La taille maximale d'un média, en Mo (utilisateur connecté). */
    public int getSizeRule() {
        return rights != null ? rights.sizeExtraUser() : 0;
    }

    /**
     * Le plafond d'une image en octets, pour le comparer à la longueur réelle d'un fichier : la règle
     * du cercle est en Mo, comme l'annonce « mb dans les messages ».
     */
    public long getSizeRuleBytes() {
        return getSizeRule() * 1024L * 1024L;
    }

    /**
     * Le plafond de durée d'une vidéo ou d'un son, en minutes : le nombre d'<em>heures</em> d'affichage des messages
     * du cercle (achats compris), lu en minutes — 2 h d'affichage donnent 2 min de média, 48 h en donnent 48
     * (décision du propriétaire, 2026-11-13). Il rendait la même durée que l'affichage : 120 min pour 2 h.
     */
    public long getMediaDurationRuleMinutes() {
        return mediaDurationLimitMinutes(getTimeDisplayMessageRule());
    }

    /** Le plafond de durée d'un média, en minutes, pour une durée d'affichage en millisecondes (heures → minutes). */
    public static long mediaDurationLimitMinutes(long displayMs) {
        return Math.max(0L, displayMs) / 3_600_000L;
    }

    /**
     * La durée d'une vidéo en minutes, arrondie vers le haut : une vidéo de 5 min 30 s compte pour
     * 6 min et dépasse donc un plafond de 5 min, au lieu de passer sous le plafond par l'arrondi.
     */
    public static long videoDurationMinutes(long durationMs) {
        return (Math.max(0L, durationMs) + 59_999L) / 60_000L;
    }

    /**
     * La taille d'une image en Mo, arrondie vers le haut comme la durée d'une vidéo : une photo de 5,9 Mo compte
     * pour 6 et dépasse un plafond de 5, au lieu de passer sous lui par l'arrondi puis d'être refusée au dépôt.
     */
    public static long imageSizeMegabytes(long bytes) {
        final long megabyte = 1024L * 1024L;
        return (Math.max(0L, bytes) + megabyte - 1) / megabyte;
    }

    /** Le nombre de médias d'un message (utilisateur connecté). */
    public int getNumberRule() {
        return rights != null ? rights.numberExtraUser() : 0;
    }

    /** Le nombre d'utilisateurs d'une conversation privée (utilisateur connecté). */
    public int getNumberUserConversRule() {
        return rights != null ? rights.numberUserConvers() : 0;
    }

    /**
     * Vrai si le cercle tenu permet d'envoyer ce type de média ({@code R.integer.IMAGE}, {@code VIDEO}, {@code SON}).
     *
     * @param defaultValue la réponse tant que HiF n'a pas rendu les droits
     */
    public boolean infoCircleWs(int valeurRecherche, boolean defaultValue) {
        if (rights == null) return defaultValue;
        // les identifiants de ressources ne sont plus des constantes de compilation depuis AGP 8 : pas de switch
        if (valeurRecherche == R.integer.IMAGE) return rights.grants(enumParamCircle.imageMedia.name());
        if (valeurRecherche == R.integer.VIDEO) return rights.grants(enumParamCircle.videoMedia.name());
        if (valeurRecherche == R.integer.SON) return rights.grants(enumParamCircle.sonMedia.name());
        return defaultValue;
    }
}
