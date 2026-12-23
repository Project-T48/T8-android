package com.project_t48.t8.identity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.StringSource;
import com.projectt48.T7.net.ServerAddress;
import com.projectt48.T7.api.identity;

import java.util.Locale;
import com.projectt48.T7.identity.CrossingFlow;

/** The sentences of a visit to another server: what each step does, why one failed, and what the visit saw. */
public final class EntryText {

    private EntryText() {
    }

    @NonNull
    public static String step(@NonNull StringSource texts, @NonNull CrossingFlow.Step step) {
        switch (step) {
            case CHECK:
                return texts.string(R.string.entry_step_check);
            case CARD:
                return texts.string(R.string.entry_step_card);
            case TICKET:
                return texts.string(R.string.entry_step_ticket);
            case ENTER:
                return texts.string(R.string.entry_step_enter);
            case READ:
                return texts.string(R.string.entry_step_read);
            default:
                return texts.string(R.string.entry_step_close);
        }
    }

    /** Why a step failed. */
    @NonNull
    public static String refusal(@NonNull StringSource texts, @NonNull CrossingFlow.Step step,
                                 @Nullable String reason) {
        if (reason == null) return texts.string(R.string.entry_refused_other, "?");
        if (reason.startsWith(identity.ENTRY_REFUSED)) {
            final String why = reason.substring(identity.ENTRY_REFUSED.length());
            switch (why) {
                case "EXPIRED":
                    return texts.string(R.string.entry_refused_expired);
                case "REPLAYED":
                    return texts.string(R.string.entry_refused_replayed);
                case "AUDIENCE":
                    return texts.string(R.string.entry_refused_audience);
                case "INCOMPATIBLE":
                    return texts.string(R.string.entry_refused_incompatible);
                default:
                    return texts.string(R.string.entry_refused_document, why);
            }
        }
        switch (reason) {
            case "network":
                return step == CrossingFlow.Step.CHECK ? texts.string(R.string.entry_refused_network_master)
                        : texts.string(R.string.entry_refused_network);
            case "maintenance":
                return texts.string(R.string.migration_refused_maintenance);
            case "obsolete":
                return texts.string(R.string.migration_refused_obsolete);
            case "session":
            case "renewalRefused":
                return texts.string(R.string.migration_refused_session);
            case "excluded":
                return texts.string(R.string.excluded_plain);
            case "unknown":
                return texts.string(R.string.entry_refused_not_master);
            case CrossingFlow.SELF:
                return texts.string(R.string.entry_refused_self);
            case identity.SELF_MASTER:
                return texts.string(R.string.entry_refused_self_master);
            case CrossingFlow.NO_KEY:
                return texts.string(R.string.entry_refused_no_key);
            case "aud":
                return texts.string(R.string.entry_refused_address);
            case "incompatible":
                return texts.string(R.string.entry_refused_incompatible);
            case "identity":
                return texts.string(R.string.entry_refused_identity);
            default:
                return texts.string(R.string.entry_refused_other, reason);
        }
    }

    /** What the visit saw, on several lines. */
    @NonNull
    public static String visit(@NonNull StringSource texts, @NonNull CrossingFlow.Visit visit) {
        final StringBuilder text = new StringBuilder(texts.string(R.string.entry_done,
                ServerAddress.authority(visit.server())));
        if (!visit.fingerprint().isEmpty()) text.append('\n').append(texts.string(R.string.entry_key, visit.fingerprint()));
        text.append('\n').append(visit.points() == null ? texts.string(R.string.entry_points_unknown)
                : texts.string(R.string.entry_points, String.format(Locale.getDefault(), "%.2f", visit.points())));
        final String circle = visit.entry().circle();
        if (circle != null && !circle.isEmpty()) text.append('\n').append(texts.string(R.string.entry_circle, circle));
        final String master = visit.entry().master();
        if (master != null && !master.isEmpty()) {
            text.append('\n').append(texts.string(R.string.entry_master, ServerAddress.authority(master)));
        }
        text.append('\n').append(texts.string(R.string.entry_version, visit.entry().version()));
        if (visit.entry().unverified()) text.append('\n').append(texts.string(R.string.entry_unverified));
        text.append('\n').append(texts.string(R.string.entry_closed));
        return text.toString();
    }
}
