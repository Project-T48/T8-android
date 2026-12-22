package com.project_t48.t8.fonction;

import android.os.Handler;

import androidx.annotation.NonNull;

import com.projectt48.T7.chat.MessageExpiry;

import java.lang.ref.WeakReference;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Watches a message until its display time has elapsed, then declares it obsolete.
 *
 * <p>The check was only rescheduled when there was no adapter left to notify: for a message still valid it was never
 * done again, and it never became obsolete. It is now rescheduled as long as the message is valid. In return, the
 * adapter calls this constructor each time the row is displayed: without a guard, each scroll added one more watch
 * for the same message. Only one is therefore kept per adapter and message, and it stops by itself when the adapter
 * has disappeared.
 */
public class fonctionTimeDisplay implements Runnable {
    /**
     * The timer is set on the time the message has left, within these bounds: at the earliest a quarter of a second,
     * at the latest a minute (a time that changes, a circle purchase, is thus read again). It used to check each
     * displayed message every second, unlimited or not, for the whole life of the bubble.
     */
    static final long MIN_CHECK_MS = 250, MAX_CHECK_MS = 60_000;

    /**
     * The watches in progress, to keep only one per adapter and per message.
     */
    private static final Set<String> scheduled = ConcurrentHashMap.newKeySet();

    /**
     * The adapter is weakly retained: the watch of a message that lasts for hours must not keep a closed screen
     * alive.
     */
    private final WeakReference<com.project_t48.t8.adapter.MessageListAdapter> messageList;
    /**
     * The display time of messages, the one the adapter shares with its rows.
     */
    private final MessageExpiry expiry;
    /**
     * The Id message.
     */
    private final String idMessage;
    /**
     * The Id user.
     */
    private final String idUser;
    /**
     * The Date.
     */
    private final long date;
    /**
     * The Handler.
     */
    private final Handler handler;
    private final String key;

    /**
     * Instantiates a new Time display.
     *
     * @param messageList         the message list whose message is watched
     * @param expiry              the display time of messages
     * @param idMessage           the id message
     * @param idUser              the id user
     * @param date                the date
     * @param handler             the handler
     */
    public fonctionTimeDisplay(com.project_t48.t8.adapter.MessageListAdapter messageList, @NonNull MessageExpiry expiry, String idMessage, String idUser, long date, @NonNull Handler handler) {
        this.messageList = new WeakReference<>(messageList);
        this.expiry = expiry;
        this.idMessage = idMessage;
        this.idUser = idUser;
        this.date = date;
        this.handler = handler;
        this.key = messageList != null && idMessage != null
                ? System.identityHashCode(messageList) + ":" + idMessage : null;

        // without an adapter there is no one to notify; and if this message is already watched, no need to add
        // another
        if (messageList == null) return;
        if (key != null && !scheduled.add(key)) return;
        handler.post(this);
    }

    /**
     * Run.
     */
    @Override
    public void run() {
        final com.project_t48.t8.adapter.MessageListAdapter adapter = messageList.get();
        if (adapter == null) {
            finish();
            return;
        }

        final long remaining = expiry.remainingMs(date, idUser);
        if (remaining < 0) {
            handler.removeCallbacks(this);
            finish();
            adapter.obsoleteById(idMessage);
        } else {
            handler.postDelayed(this, nextCheckDelay(remaining));
        }
    }

    /**
     * The delay before the next check, from the time the message has left.
     */
    static long nextCheckDelay(long remainingMs) {
        if (remainingMs >= MAX_CHECK_MS) return MAX_CHECK_MS;
        return Math.max(MIN_CHECK_MS, remainingMs + 1);
    }

    private void finish() {
        if (key != null) scheduled.remove(key);
    }
}
