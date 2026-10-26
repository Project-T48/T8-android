package com.project_t48.t8.adapter.publicinfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumTypeGroup;

/**
 * Ce que la fiche publique d'un groupe offre au visiteur : le statut qu'elle annonce, l'étoile de suivi,
 * les demandes et invitations, le signalement.
 *
 * <p>La décision tenait en conditions recopiées dans la liaison de la fiche (public, protégé ou privé,
 * suivi ou non, même niveau de pelouse ou non), avec à chaque test un {@code fonctionCompilCircleRule}
 * reconstruit et une lecture de plus des groupes de l'utilisateur. Elle se prend ici une fois, d'après
 * des valeurs que l'appelant lit : rien ne touche Android, le profil ou les préférences, et la table de
 * décision se vérifie sur la JVM. Un bouton est retiré ou actif ; l'étoile peut aussi être montrée mais
 * inerte (un groupe protégé d'un autre niveau se voit sans pouvoir être suivi).
 */
public final class PublicInfoAccess {

    /**
     * Ce que dit le statut d'un groupe que le visiteur n'a pas encore rejoint.
     */
    public enum Condition {
        /** Le visiteur peut le rejoindre. */
        OPEN,
        /** Protégé : il est d'un autre niveau de pelouse que le visiteur. */
        PROTECTED,
        /** Privé : l'accès passe par une demande acceptée. */
        PRIVATE
    }

    /**
     * L'état du bouton « signaler » d'une fiche.
     */
    public enum Report {
        /** Rien à signaler : la fiche n'a pas d'auteur connu. */
        NONE,
        /** Le contenu est celui du visiteur : on ne se signale pas soi-même. */
        OWN,
        /** Le visiteur l'a déjà signalé. */
        ALREADY,
        /** Le bouton est actif. */
        AVAILABLE
    }

    @Nullable
    private final Condition condition;
    private final boolean known;
    private final boolean showsFavorite;
    private final boolean marked;
    private final boolean canFollow;
    private final boolean canInvite;
    private final boolean canRequest;
    @NonNull
    private final Report report;

    private PublicInfoAccess(@Nullable Condition condition, boolean known, boolean showsFavorite, boolean marked,
                             boolean canFollow, boolean canInvite, boolean canRequest, @NonNull Report report) {
        this.condition = condition;
        this.known = known;
        this.showsFavorite = showsFavorite;
        this.marked = marked;
        this.canFollow = canFollow;
        this.canInvite = canInvite;
        this.canRequest = canRequest;
        this.report = report;
    }

    /**
     * La décision pour la fiche d'un groupe.
     *
     * @param type      le type du groupe ; sans type connu rien n'est proposé
     * @param own       la fiche est celle du visiteur lui-même : il n'a ni à suivre ni à inviter
     * @param known     le groupe figure déjà parmi ceux du visiteur, à quelque titre que ce soit (suivi,
     *                  demande en attente, banni…)
     * @param followed  le visiteur suit le groupe : sa demande est acceptée
     * @param sameLevel le visiteur et l'auteur ont le même niveau de pelouse ; ne compte que pour un groupe
     *                  protégé, l'appelant n'a pas à le lire pour les autres
     * @param hasAuthor le groupe a un auteur, donc quelque chose à signaler
     * @param reported  le visiteur a déjà signalé le groupe
     */
    @NonNull
    public static PublicInfoAccess ofGroup(@Nullable enumTypeGroup type, boolean own, boolean known,
                                           boolean followed, boolean sameLevel, boolean hasAuthor,
                                           boolean reported) {
        final Condition condition;
        if (type == enumTypeGroup.Public
                || (type == enumTypeGroup.Protected && sameLevel)
                || (type == enumTypeGroup.Private && followed)) {
            condition = Condition.OPEN;
        } else if (type == enumTypeGroup.Protected) {
            condition = Condition.PROTECTED;
        } else if (type == enumTypeGroup.Private) {
            condition = Condition.PRIVATE;
        } else {
            condition = null;
        }

        boolean showsFavorite = false, marked = false, canFollow = false, canInvite = false, canRequest = false;
        if (!own && type != null) {
            switch (type) {
                case Private:
                    // l'étoile ne se montre qu'une fois le groupe rejoint ; avant, on demande à y entrer
                    showsFavorite = known;
                    marked = known;
                    canRequest = !known;
                    break;
                case Protected:
                    // le suivi n'est ouvert qu'au même niveau ; sinon l'étoile se voit sans rien faire
                    showsFavorite = true;
                    marked = sameLevel && followed;
                    canFollow = sameLevel && !followed;
                    break;
                case Public:
                default:
                    showsFavorite = true;
                    marked = known;
                    canFollow = !known;
                    canInvite = !known;
                    break;
            }
        }

        return new PublicInfoAccess(condition, known, showsFavorite, marked, canFollow, canInvite, canRequest,
                hasAuthor ? report(own, reported) : Report.NONE);
    }

    /**
     * L'état du bouton « signaler » d'un contenu, pour les fiches de l'utilisateur et du message.
     *
     * @param own      le contenu est celui du visiteur
     * @param reported le visiteur l'a déjà signalé
     */
    @NonNull
    public static Report report(boolean own, boolean reported) {
        if (own) return Report.OWN;
        return reported ? Report.ALREADY : Report.AVAILABLE;
    }

    /** Le statut que la fiche annonce, ou {@code null} quand le type du groupe n'est pas connu. */
    @Nullable
    public Condition condition() {
        return condition;
    }

    /** Le groupe est déjà au visiteur : la fiche montre alors ses effectifs plutôt que son statut. */
    public boolean isKnown() {
        return known;
    }

    /** L'étoile des favoris est montrée. */
    public boolean showsFavorite() {
        return showsFavorite;
    }

    /** L'étoile est allumée : le groupe est suivi (ou, pour un groupe privé, déjà demandé). */
    public boolean isMarked() {
        return marked;
    }

    /** L'étoile suit le groupe au toucher. */
    public boolean canFollow() {
        return canFollow;
    }

    /** Le bouton « inviter » est montré et actif. */
    public boolean canInvite() {
        return canInvite;
    }

    /** Le bouton « demander l'accès » est montré et actif. */
    public boolean canRequest() {
        return canRequest;
    }

    /** L'état du bouton « signaler ». */
    @NonNull
    public Report report() {
        return report;
    }

    /** Le bouton « signaler » est actif. */
    public boolean canReport() {
        return report == Report.AVAILABLE;
    }
}
