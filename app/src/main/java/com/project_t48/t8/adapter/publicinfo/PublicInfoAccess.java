package com.project_t48.t8.adapter.publicinfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumTypeGroup;

/**
 * What a group's public sheet offers the visitor: the status it announces, the follow star, the requests and
 * invitations, the report.
 *
 * <p>The decision consisted of conditions copied into the sheet's binding (public, protected or private, followed or
 * not, same lawn level or not), with at each test a {@code fonctionCompilCircleRule} rebuilt and one more read of the
 * user's groups. It is taken here once, from values the caller reads: nothing touches Android, the profile or the
 * preferences, and the decision table can be checked on the JVM. A button is removed or active; the star may also be
 * shown but inert (a protected group of another level is seen without being followable).
 */
public final class PublicInfoAccess {

    /**
     * What the status of a group the visitor has not joined yet says.
     */
    public enum Condition {
        /** The visitor may join it. */
        OPEN,
        /** Protected: it is of another lawn level than the visitor. */
        PROTECTED,
        /** Private: access goes through an accepted request. */
        PRIVATE
    }

    /**
     * The state of a sheet's « signaler » button.
     */
    public enum Report {
        /** Nothing to report: the sheet has no known author. */
        NONE,
        /** The content is the visitor's: one does not report oneself. */
        OWN,
        /** The visitor has already reported it. */
        ALREADY,
        /** The button is active. */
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
     * The decision for a group's sheet.
     *
     * @param type      the group's type; without a known type nothing is offered
     * @param own       the sheet is the visitor's own: they have neither to follow nor to invite
     * @param known     the group is already among the visitor's, in whatever capacity (followed, request pending,
     *         banned…)
     * @param followed  the visitor follows the group: their request is accepted
     * @param sameLevel the visitor and the author have the same lawn level; only counts for a protected group, the
     *         caller need not read it for the others
     * @param hasAuthor the group has an author, hence something to report
     * @param reported  the visitor has already reported the group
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
                    // the star only shows once the group is joined; before that, one asks to enter it
                    showsFavorite = known;
                    marked = known;
                    canRequest = !known;
                    break;
                case Protected:
                    // following is only open at the same level; otherwise the star is seen without doing anything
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
     * The state of a content's « signaler » button, for the user's and the message's sheets.
     *
     * @param own      the content is the visitor's
     * @param reported the visitor has already reported it
     */
    @NonNull
    public static Report report(boolean own, boolean reported) {
        if (own) return Report.OWN;
        return reported ? Report.ALREADY : Report.AVAILABLE;
    }

    /** The status the sheet announces, or {@code null} when the group's type is not known. */
    @Nullable
    public Condition condition() {
        return condition;
    }

    /** The group is already the visitor's: the sheet then shows its member count rather than its status. */
    public boolean isKnown() {
        return known;
    }

    /** The favourites star is shown. */
    public boolean showsFavorite() {
        return showsFavorite;
    }

    /** The star is lit: the group is followed (or, for a private group, already requested). */
    public boolean isMarked() {
        return marked;
    }

    /** The star follows the group when touched. */
    public boolean canFollow() {
        return canFollow;
    }

    /** The « inviter » button is shown and active. */
    public boolean canInvite() {
        return canInvite;
    }

    /** The « demander l'accès » button is shown and active. */
    public boolean canRequest() {
        return canRequest;
    }

    /** The state of the « signaler » button. */
    @NonNull
    public Report report() {
        return report;
    }

    /** The « signaler » button is active. */
    public boolean canReport() {
        return report == Report.AVAILABLE;
    }
}
