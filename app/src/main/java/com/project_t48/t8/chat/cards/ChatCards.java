package com.project_t48.t8.chat.cards;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.google.android.material.snackbar.Snackbar;
import com.google.gson.Gson;
import com.project_t48.t8.R;
import com.project_t48.t8.bubble.BubbleLaunch;
import com.project_t48.t8.chat.ChatServer;
import com.project_t48.t8.chat.ChatServers;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.design.GlassViews;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.event.EventRules;
import com.project_t48.t8.event.EventTexts;
import com.project_t48.t8.event.activityEvent;
import com.project_t48.t8.fonction.CallFailureText;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.survey.SurveyPanel;
import com.project_t48.t8.survey.SurveyViews;
import com.project_t48.t8.survey.activitySurvey;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.model.modelGroupEvent;
import com.projectt48.T6.model.modelSurvey;
import com.projectt48.T7.records.result;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * The cards of the chat drawn in a message's row (HiF CONTENUS-CHAT.md; owner, 2026-12-07: « une carte où l'on
 * répond », « tout dans la carte »): a survey answered in the card, every kind of question included ({@link
 * SurveyPanel}, the panel of the survey's screen); an event one registers to or withdraws from in the card; the results
 * of a survey in their bars. « Ouvrir » leads to the full screen.
 *
 * <p>The card reads its content (T7 {@code surveys().one}, {@code events().one}) when its row first shows it, then again
 * each time HiF says it changed ({@link #refresh}: an answer, a closing, a registration; owner 2026-12-07: « un seul
 * message mis à jour au fur et à mesure »), and at the hours where it changes by itself (a survey's closing, an
 * event's start and end). A survey closed turns into its results in the same card. Its view is kept while the chat
 * scrolls ({@link #KEPT}, the last ones only): an answer being written survives a row recycled, and a change of the
 * content never wipes it. Logcat {@value #TAG}.
 */
public final class ChatCards {

    public static final String TAG = "T8Cards";
    /** Card views kept while the chat scrolls, the least recently shown leaving first. */
    static final int KEPT_VIEWS = 24;
    private static final Gson GSON = new Gson();
    /** A change by the hour is read again only when it comes within this time (the card is shown again later). */
    static final long TIMER_MAX_MILLIS = 12L * 3600 * 1000;

    private static final Map<String, View> KEPT = new LinkedHashMap<>(KEPT_VIEWS, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, View> eldest) {
            return size() > KEPT_VIEWS;
        }
    };

    private ChatCards() {
    }

    /**
     * Shows the card of a message in {@code host} (emptied first): the view kept for it, or a new one that reads its
     * content. On the main thread.
     */
    public static void show(@NonNull Context context, @NonNull ViewGroup host, @NonNull ChatCard card) {
        final ChatServer server = ChatServers.of(context);
        final String key = System.identityHashCode(context) + "|" + server.address() + "|" + card.idMessage();
        View view = KEPT.get(key);
        if (view == null) {
            view = build(context, server, card);
            KEPT.put(key, view);
        }
        final ViewParent parent = view.getParent();
        if (parent != host) {
            if (parent instanceof ViewGroup previous) previous.removeView(view);
            host.removeAllViews();
            host.addView(view, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    /** The views kept go (the theme changed, an account left). */
    public static void forget() {
        for (View view : KEPT.values()) {
            if (view.getTag() instanceof Shown shown) shown.stopTimer();
        }
        KEPT.clear();
    }

    /**
     * HiF says the content of the card carried by this message changed (the card given again,
     * {@code notificationUpdateMessageWs}): every view kept of it reads it again. Any thread.
     */
    public static void refresh(@Nullable String idMessage) {
        if (idMessage == null) return;
        new Handler(Looper.getMainLooper()).post(() -> {
            for (Map.Entry<String, View> kept : KEPT.entrySet()) {
                if (!kept.getKey().endsWith("|" + idMessage)) continue;
                if (kept.getValue().getTag() instanceof Shown shown) {
                    Log.i(TAG, "carte " + shown.card.type() + " " + shown.card.idContent() + " changée chez HiF");
                    reload(kept.getValue().getContext(), shown);
                }
            }
        });
    }

    /** What a card's view shows, in its tag: what reading it again needs. */
    private static final class Shown {
        final ChatServer server;
        final ChatCard card;
        final LinearLayout header;
        final LinearLayout body;
        /** The survey drawn, once read. */
        @Nullable modelSurvey survey;
        /** The reading planned at the next hour the content changes by itself. */
        @Nullable Runnable timer;

        Shown(ChatServer server, ChatCard card, LinearLayout header, LinearLayout body) {
            this.server = server;
            this.card = card;
            this.header = header;
            this.body = body;
        }

        void stopTimer() {
            if (timer != null) body.removeCallbacks(timer);
            timer = null;
        }
    }

    /**
     * Reads the card's content again. A survey whose questions are being answered keeps its form (what was chosen
     * stays) unless it closed meanwhile: then its results come.
     */
    private static void reload(@NonNull Context context, @NonNull Shown shown) {
        final modelSurvey drawn = shown.survey;
        final boolean answering = shown.card.survey() && drawn != null && !drawn.isAnswered()
                && !drawn.isClosed(System.currentTimeMillis()) && shown.card.type() != enumRefMedia.complexSurveyResult;
        if (!answering) {
            load(context, shown);
            return;
        }
        shown.server.callAs((client, me) -> client.surveys().one(me, shown.card.idContent()), new t8Call.onResult<>() {
            @Override
            public void onSuccess(modelSurvey survey) {
                if (survey.isClosed(System.currentTimeMillis()) || survey.isAnswered()) {
                    drawSurvey(context, shown, survey);
                } else {
                    Log.d(TAG, "carte " + shown.card.idContent() + " : réponse en cours, formulaire gardé");
                }
            }

            @Override
            public void onFailure(@Nullable String reason) {
                if (ChatCardRules.gone(reason)) failed(context, shown, reason);
            }
        });
    }

    /** Reads the card again at {@code at}, when it comes soon enough; replaces the reading planned before. */
    private static void readAt(@NonNull Context context, @NonNull Shown shown, long at) {
        shown.stopTimer();
        final long delay = ChatCardRules.delayUntil(at, System.currentTimeMillis(), TIMER_MAX_MILLIS);
        if (delay < 0) return;
        final Runnable timer = () -> {
            shown.timer = null;
            Log.i(TAG, "carte " + shown.card.type() + " " + shown.card.idContent() + " relue à son heure");
            reload(context, shown);
        };
        shown.timer = timer;
        shown.body.postDelayed(timer, delay);
    }

    // ------------------------------------------------------------------ building

    @NonNull
    private static View build(@NonNull Context context, @NonNull ChatServer server, @NonNull ChatCard card) {
        final LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);

        final LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        final TextView kind = GlassViews.heading(context, context.getString(kindOf(card.type())));
        header.addView(kind, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        column.addView(header);

        final LinearLayout body = new LinearLayout(context);
        body.setOrientation(LinearLayout.VERTICAL);
        column.addView(body, GlassViews.wide(context, R.dimen.v2_space_xs));
        final Shown shown = new Shown(server, card, header, body);
        column.setTag(shown);
        load(context, shown);
        return column;
    }

    @StringRes
    static int kindOf(@NonNull enumRefMedia type) {
        return switch (type) {
            case complexEvent -> R.string.chat_card_event;
            case complexSurveyResult -> R.string.chat_card_results;
            default -> R.string.chat_card_survey;
        };
    }

    private static void load(@NonNull Context context, @NonNull Shown shown) {
        final ChatCard card = shown.card;
        final LinearLayout body = shown.body;
        if (body.getChildCount() == 0) body.addView(note(context, context.getString(R.string.chat_card_loading)));
        if (card.survey()) {
            shown.server.callAs((client, me) -> client.surveys().one(me, card.idContent()), new t8Call.onResult<>() {
                @Override
                public void onSuccess(modelSurvey survey) {
                    Log.i(TAG, "carte " + card.type() + " " + card.idContent() + " lue");
                    drawSurvey(context, shown, survey);
                }

                @Override
                public void onFailure(@Nullable String reason) {
                    failed(context, shown, reason);
                }
            });
        } else {
            shown.server.callAs((client, me) -> client.events().one(me, card.idContent()), new t8Call.onResult<>() {
                @Override
                public void onSuccess(modelGroupEvent event) {
                    Log.i(TAG, "carte " + card.type() + " " + card.idContent() + " lue");
                    drawEvent(context, shown, event);
                }

                @Override
                public void onFailure(@Nullable String reason) {
                    failed(context, shown, reason);
                }
            });
        }
    }

    /** A content HiF refuses (gone, a group left, the thirteenth circle) says so; a failure of the network retries. */
    private static void failed(@NonNull Context context, @NonNull Shown shown, @Nullable String reason) {
        final ChatCard card = shown.card;
        final LinearLayout body = shown.body;
        Log.w(TAG, "carte " + card.type() + " " + card.idContent() + " non lue : " + reason);
        shown.stopTimer();
        body.removeAllViews();
        final boolean gone = ChatCardRules.gone(reason);
        body.addView(note(context, gone ? context.getString(R.string.chat_card_gone)
                : CallFailureText.of(context.getResources(), reason, null)));
        if (!gone) {
            final Button retry = GlassViews.action(context, R.string.chat_card_retry, WaveWindow.Kind.NEUTRAL);
            retry.setOnClickListener(v -> {
                body.removeAllViews();
                load(context, shown);
            });
            body.addView(retry, GlassViews.fitted(context, R.dimen.v2_space_s));
        } else if (shown.header.getChildCount() > 1) {
            shown.header.removeViewAt(1);
        }
    }

    // ------------------------------------------------------------------ a survey, or its results

    private static void drawSurvey(@NonNull Context context, @NonNull Shown shown, @NonNull modelSurvey survey) {
        final ChatServer server = shown.server;
        final ChatCard card = shown.card;
        final LinearLayout header = shown.header;
        final LinearLayout body = shown.body;
        shown.survey = survey;
        body.removeAllViews();
        final TextView title = GlassViews.text(context, R.style.TextAppearance_T8_V2_Title, survey.getTitle());
        title.setTextColor(Look.of(context).color(R.color.v2_text));
        body.addView(title);
        final LinearLayout panelColumn = new LinearLayout(context);
        panelColumn.setOrientation(LinearLayout.VERTICAL);
        body.addView(panelColumn, GlassViews.wide(context, R.dimen.v2_space_xs));
        new SurveyPanel(context, server, survey, panelColumn, new SurveyPanel.Host() {
            @Override
            public void top() {
                panelColumn.requestRectangleOnScreen(new android.graphics.Rect(0, 0, panelColumn.getWidth(), 1));
            }

            @Override
            public boolean gone() {
                return false;
            }

            @Override
            public void changed(@NonNull modelSurvey changed) {
                shown.survey = changed;
            }
        }, card.type() == enumRefMedia.complexSurveyResult).render();
        open(context, header, () -> activitySurvey.intent(context, GSON.toJson(shown.survey)),
                "sondage depuis sa carte");
        // closed at its hour, nobody tells: the card turns into its results by itself
        if (!survey.isClosed(System.currentTimeMillis())) readAt(context, shown, survey.getClosesAt());
        else shown.stopTimer();
    }

    // ------------------------------------------------------------------ an event

    private static void drawEvent(@NonNull Context context, @NonNull Shown shown, @NonNull modelGroupEvent event) {
        final ChatServer server = shown.server;
        final LinearLayout header = shown.header;
        final LinearLayout body = shown.body;
        body.removeAllViews();
        final long now = System.currentTimeMillis();
        // its phase changes at its start and at its end: read again then
        readAt(context, shown, ChatCardRules.nextHour(now, event.getStartsAt(), event.getEndsAt()));
        final Look look = Look.of(context);
        final TextView title = GlassViews.text(context, R.style.TextAppearance_T8_V2_Title, event.getTitle());
        title.setTextColor(look.color(R.color.v2_text));
        body.addView(title);
        final com.google.android.material.chip.ChipGroup phase = GlassViews.chips(context,
                List.of(context.getString(EventRules.phaseChip(EventRules.phase(event, now)))));
        if (phase != null) body.addView(phase, GlassViews.wide(context, R.dimen.v2_space_xs));
        body.addView(line(context, context.getString(R.string.event_when, SurveyViews.date(event.getStartsAt()),
                SurveyViews.date(event.getEndsAt())), false), GlassViews.wide(context, R.dimen.v2_space_xs));
        body.addView(line(context, EventTexts.place(context.getResources(), event), true),
                GlassViews.wide(context, R.dimen.v2_space_xs));
        body.addView(line(context, EventTexts.counts(context.getResources(), event), true),
                GlassViews.wide(context, R.dimen.v2_space_xs));

        final String idUser = server.idUser();
        final int state = EventRules.stateOf(event);
        if (state != 0 && !event.getIdAuthor().equals(idUser)) {
            body.addView(line(context, context.getString(state), true), GlassViews.wide(context, R.dimen.v2_space_xs));
        }
        final Runnable reload = () -> load(context, shown);
        if (EventRules.canRequest(event, idUser, now)) {
            final Button request = GlassViews.action(context, R.string.event_request, WaveWindow.Kind.MAIN);
            request.setOnClickListener(v -> {
                request.setEnabled(false);
                act(context, server, (client, me) -> client.events().request(me, event.getIdEvent()),
                        R.string.event_request_sent, reload, () -> request.setEnabled(true));
            });
            body.addView(request, GlassViews.wide(context, R.dimen.v2_space_s));
        } else if (!event.getIdAuthor().equals(idUser) && EventRules.canWithdraw(event, now)) {
            final Button withdraw = GlassViews.action(context, R.string.event_withdraw, WaveWindow.Kind.DESTRUCTIVE);
            // final, like leaving a group (owner, 2026-11-15): said before, as on the event's screen
            withdraw.setOnClickListener(v -> {
                final WaveWindow window = WaveWindow.create(context).message(R.string.event_withdraw_confirm);
                window.action(R.string.event_withdraw, WaveWindow.Kind.DESTRUCTIVE, dialog -> {
                    dialog.dismiss();
                    act(context, server, (client, me) -> client.events().withdraw(me, event.getIdEvent()),
                            R.string.event_withdrawn, reload, () -> { });
                });
                window.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
                window.show("événement : se retirer depuis sa carte");
            });
            body.addView(withdraw, GlassViews.wide(context, R.dimen.v2_space_s));
        }
        open(context, header, () -> activityEvent.intent(context, GSON.toJson(event), null), "événement depuis sa carte");
    }

    /** A call that changes the event; on success, the card reads it again. */
    private static void act(@NonNull Context context, @NonNull ChatServer server,
                            @NonNull BiFunction<com.projectt48.T7.api.clientT7, String, result<Boolean>> call,
                            @StringRes int done, @NonNull Runnable reload, @NonNull Runnable failed) {
        server.callAs(call, new t8Call.onResult<>() {
            @Override
            public void onSuccess(Boolean ok) {
                fonctionSnackBarService.make(context, context.getString(done), Snackbar.LENGTH_SHORT).show();
                reload.run();
            }

            @Override
            public void onFailure(@Nullable String reason) {
                failed.run();
                final int refusal = EventRules.refusalOf(reason);
                fonctionSnackBarService.make(context, refusal != 0 ? context.getString(refusal)
                        : CallFailureText.of(context.getResources(), reason, null), Snackbar.LENGTH_LONG).show();
            }
        });
    }

    // ------------------------------------------------------------------ helpers

    /** « Ouvrir » at the end of the header: the full screen of the content, folding the bubble first. */
    private static void open(@NonNull Context context, @NonNull LinearLayout header,
                             @NonNull java.util.function.Supplier<android.content.Intent> intent, @NonNull String what) {
        if (header.getChildCount() > 1) header.removeViewAt(1);
        final Button open = GlassViews.action(context, R.string.chat_card_open, WaveWindow.Kind.NEUTRAL);
        open.setOnClickListener(v -> BubbleLaunch.open(context, intent.get(), what));
        header.addView(open, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    @NonNull
    private static TextView line(@NonNull Context context, @NonNull CharSequence text, boolean secondary) {
        final TextView view = GlassViews.text(context, secondary ? R.style.TextAppearance_T8_V2_Small
                : R.style.TextAppearance_T8_V2_Body, text);
        view.setTextColor(Look.of(context).color(secondary ? R.color.v2_text_secondary : R.color.v2_text));
        return view;
    }

    @NonNull
    private static TextView note(@NonNull Context context, @NonNull String sentence) {
        final TextView view = line(context, sentence, true);
        final int padding = context.getResources().getDimensionPixelSize(R.dimen.v2_space_s);
        view.setPadding(padding, padding, padding, padding);
        view.setBackground(Look.of(context).micro(false));
        return view;
    }
}
