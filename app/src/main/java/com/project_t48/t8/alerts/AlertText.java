package com.project_t48.t8.alerts;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.project_t48.t8.R;
import com.project_t48.t8.client.MaintenanceNotice;
import com.project_t48.t8.fonction.StringSource;
import com.projectt48.T6.enums.enumAlertType;
import com.projectt48.T6.enums.enumEventRegistration;
import com.projectt48.T6.model.modelEventReminder;
import com.projectt48.T6.model.modelEventRequest;
import com.projectt48.T6.model.modelGroupDeleted;
import com.projectt48.T6.model.modelMaintenance;

import java.text.DateFormat;
import java.util.Date;
import java.util.function.Function;
import com.projectt48.T7.herald.HeraldAlert;
import com.projectt48.T7.herald.HeraldCatalogue;

/**
 * The words of the Alerts section: the name of each page, and the two lines of each alert, the same sentences as the
 * notification the alert raised (events, maintenance). Pure: the texts come from a {@link StringSource}.
 */
public final class AlertText {

    private static final Gson GSON = new Gson();

    /** The two lines of an alert: what happened, and its detail (may be empty). */
    public record Line(@NonNull String title, @NonNull String detail) {
    }

    /** The event an alert speaks of, and its group (where HiF lists it). */
    public record EventRef(@NonNull String idEvent, @NonNull String idGroup) {
    }

    private AlertText() {
    }

    /** The name of the page of a kind. */
    @NonNull
    public static String page(@NonNull StringSource texts, @NonNull enumAlertType type) {
        return switch (type) {
            case eventRequest -> texts.string(R.string.alerts_page_event_request);
            case eventDecision -> texts.string(R.string.alerts_page_event_decision);
            case eventReminder -> texts.string(R.string.alerts_page_event_reminder);
            case maintenance -> texts.string(R.string.alerts_page_maintenance);
            case groupDeleted -> texts.string(R.string.alerts_page_group_deleted);
            case followedGroup -> texts.string(R.string.alerts_page_followed_group);
            default -> type.name();
        };
    }

    /** The name of a page with what it holds unread, « Rappels (2) ». */
    @NonNull
    public static String tab(@NonNull StringSource texts, @NonNull enumAlertType type, int unread) {
        final String name = page(texts, type);
        return unread > 0 ? texts.string(R.string.alerts_page_unread, name, unread) : name;
    }

    /**
     * The lines of a filed alert.
     *
     * @param now   the reader's time: the times of a maintenance are written for it
     * @param names the name of a member the application knows, {@code ""} otherwise
     */
    @NonNull
    public static Line line(@NonNull StringSource texts, @NonNull HeraldAlert alert, long now,
                            @NonNull Function<String, String> names) {
        final enumAlertType type = HeraldCatalogue.kind(alert.type());
        if (type == null) return new Line(alert.type(), "");
        switch (type) {
            case eventReminder: {
                final modelEventReminder reminder = body(alert, modelEventReminder.class);
                if (reminder == null) break;
                return new Line(texts.string(R.string.event_reminder_notification_title, text(reminder.title())),
                        texts.string(R.string.event_reminder_notification_text, date(reminder.startsAt())));
            }
            case eventRequest: {
                final modelEventRequest request = body(alert, modelEventRequest.class);
                if (request == null) break;
                final String name = request.idUser() == null ? "" : text(names.apply(request.idUser()));
                return new Line(texts.string(R.string.event_request_notification_title, text(request.title())),
                        name.isEmpty() ? texts.string(R.string.event_request_notification_someone)
                                : texts.string(R.string.event_request_notification_text, name));
            }
            case eventDecision: {
                final modelEventRequest decision = body(alert, modelEventRequest.class);
                if (decision == null || decision.state() == null) break;
                final boolean accepted = decision.state() == enumEventRegistration.accepted;
                return new Line(texts.string(accepted ? R.string.event_accepted_notification_title
                                : R.string.event_refused_notification_title, text(decision.title())),
                        texts.string(R.string.event_reminder_notification_text, date(decision.startsAt())));
            }
            case maintenance: {
                final modelMaintenance notice = body(alert, modelMaintenance.class);
                if (notice == null) break;
                return new Line(texts.string(R.string.server_maintenance_notice_title),
                        MaintenanceNotice.text(texts, notice, alert.at(), now));
            }
            case groupDeleted: {
                // the group is gone: its name as it was, and who deleted it when the application knows them
                final modelGroupDeleted deleted = body(alert, modelGroupDeleted.class);
                if (deleted == null) break;
                final String group = text(deleted.name());
                final String creator = deleted.idCreator() == null ? "" : text(names.apply(deleted.idCreator()));
                return new Line(group.isEmpty() ? texts.string(R.string.alerts_group_deleted_unnamed)
                        : texts.string(R.string.alerts_group_deleted_title, group),
                        creator.isEmpty() ? texts.string(R.string.alerts_group_deleted_by_creator)
                                : texts.string(R.string.alerts_group_deleted_by, creator));
            }
            case followedGroup: {
                // a new group of an account followed (HiF SUIVIS-ESPACES.md S4): its name and its creator
                final com.projectt48.T6.model.modelFollowedGroup created =
                        body(alert, com.projectt48.T6.model.modelFollowedGroup.class);
                if (created == null) break;
                final String group = text(created.name());
                final String creator = created.idCreator() == null ? "" : text(names.apply(created.idCreator()));
                return new Line(group.isEmpty() ? texts.string(R.string.alerts_followed_group_unnamed)
                        : texts.string(R.string.alerts_followed_group_title, group),
                        creator.isEmpty() ? texts.string(R.string.alerts_followed_group_by_someone)
                                : texts.string(R.string.alerts_followed_group_by, creator));
            }
            default:
                break;
        }
        // a body this version cannot read: the page still says what kind of alert came
        return new Line(page(texts, type), "");
    }

    /** The event of an event alert (request, decision, reminder); {@code null} for another kind or a body without it. */
    @Nullable
    public static EventRef event(@NonNull HeraldAlert alert) {
        final enumAlertType type = HeraldCatalogue.kind(alert.type());
        if (type == null) return null;
        final String idEvent;
        final String idGroup;
        switch (type) {
            case eventReminder: {
                final modelEventReminder reminder = body(alert, modelEventReminder.class);
                idEvent = reminder == null ? null : reminder.idEvent();
                idGroup = reminder == null ? null : reminder.idGroup();
                break;
            }
            case eventRequest:
            case eventDecision: {
                final modelEventRequest request = body(alert, modelEventRequest.class);
                idEvent = request == null ? null : request.idEvent();
                idGroup = request == null ? null : request.idGroup();
                break;
            }
            default:
                return null;
        }
        if (idEvent == null || idEvent.isEmpty() || idGroup == null || idGroup.isEmpty()) return null;
        return new EventRef(idEvent, idGroup);
    }

    /** When the alert came, « Reçue le 16 nov. 2026 14:30 ». */
    @NonNull
    public static String received(@NonNull StringSource texts, @NonNull HeraldAlert alert) {
        return texts.string(R.string.alerts_received_at, date(alert.at()));
    }

    @Nullable
    private static <T> T body(@NonNull HeraldAlert alert, @NonNull Class<T> kind) {
        try {
            return GSON.fromJson(alert.body(), kind);
        } catch (JsonParseException | IllegalStateException unreadable) {
            return null;
        }
    }

    @NonNull
    private static String text(@Nullable String value) {
        return value == null ? "" : value;
    }

    @NonNull
    static String date(long millis) {
        return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(millis));
    }
}
