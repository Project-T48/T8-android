package com.project_t48.t8.fonction;

import android.os.Handler;

import androidx.annotation.NonNull;

import com.project_t48.t8.chat.MessageExpiry;

import java.lang.ref.WeakReference;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Surveille un message jusqu'à ce que sa durée d'affichage soit écoulée, puis le déclare obsolète.
 *
 * <p>La vérification n'était reprogrammée que lorsqu'il n'y avait plus d'adaptateur à prévenir :
 * pour un message encore valable elle ne se refaisait jamais, et il ne devenait jamais obsolète.
 * Elle se reprogramme maintenant tant qu'il est valable. En contrepartie, l'adaptateur appelle ce
 * constructeur à chaque affichage de la ligne : sans garde, chaque défilement ajoutait une
 * surveillance de plus pour le même message. Une seule est donc gardée par adaptateur et message, et
 * elle s'arrête d'elle-même quand l'adaptateur a disparu.
 */
public class fonctionTimeDisplay implements Runnable {
    /**
     * Le minuteur se règle sur le temps qui reste au message, dans ces bornes : au plus tôt un quart de seconde,
     * au plus tard une minute (une durée qui change, un achat de cercle, est ainsi relue). Il vérifiait chaque
     * seconde chaque message affiché, illimité ou non, pour toute la vie de la bulle.
     */
    static final long MIN_CHECK_MS = 250, MAX_CHECK_MS = 60_000;

    /**
     * Les surveillances en cours, pour n'en garder qu'une par adaptateur et par message.
     */
    private static final Set<String> scheduled = ConcurrentHashMap.newKeySet();

    /**
     * L'adaptateur est retenu faiblement : la surveillance d'un message qui dure des heures ne doit pas
     * garder en vie un écran fermé.
     */
    private final WeakReference<com.project_t48.t8.adapter.MessageListAdapter> messageList;
    /**
     * La durée d'affichage des messages, celle que l'adaptateur partage avec ses lignes.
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
     * @param messageList         la liste des messages dont le message est surveillé
     * @param expiry              la durée d'affichage des messages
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

        // sans adaptateur il n'y a personne à prévenir ; et si ce message est déjà surveillé, inutile d'en ajouter une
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
     * Le délai avant la vérification suivante, d'après le temps qui reste au message.
     */
    static long nextCheckDelay(long remainingMs) {
        if (remainingMs >= MAX_CHECK_MS) return MAX_CHECK_MS;
        return Math.max(MIN_CHECK_MS, remainingMs + 1);
    }

    private void finish() {
        if (key != null) scheduled.remove(key);
    }
}
