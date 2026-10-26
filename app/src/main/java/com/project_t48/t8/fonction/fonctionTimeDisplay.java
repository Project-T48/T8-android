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
    private static final long CHECK_EVERY_MS = 1000;

    /**
     * Les surveillances en cours, pour n'en garder qu'une par adaptateur et par message.
     */
    private static final Set<String> scheduled = ConcurrentHashMap.newKeySet();

    /**
     * L'adaptateur est retenu faiblement : la surveillance d'un message qui dure des heures ne doit pas
     * garder en vie un écran fermé.
     */
    private final WeakReference<com.project_t48.t8.adapter.adapterMessageGroup> adapterMessageGroup;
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
     * @param adapterMessageGroup the adapter message group
     * @param expiry              la durée d'affichage des messages
     * @param idMessage           the id message
     * @param idUser              the id user
     * @param date                the date
     * @param handler             the handler
     */
    public fonctionTimeDisplay(com.project_t48.t8.adapter.adapterMessageGroup adapterMessageGroup, @NonNull MessageExpiry expiry, String idMessage, String idUser, long date, @NonNull Handler handler) {
        this.adapterMessageGroup = new WeakReference<>(adapterMessageGroup);
        this.expiry = expiry;
        this.idMessage = idMessage;
        this.idUser = idUser;
        this.date = date;
        this.handler = handler;
        this.key = adapterMessageGroup != null && idMessage != null
                ? System.identityHashCode(adapterMessageGroup) + ":" + idMessage : null;

        // sans adaptateur il n'y a personne à prévenir ; et si ce message est déjà surveillé, inutile d'en ajouter une
        if (adapterMessageGroup == null) return;
        if (key != null && !scheduled.add(key)) return;
        handler.post(this);
    }

    /**
     * Run.
     */
    @Override
    public void run() {
        final com.project_t48.t8.adapter.adapterMessageGroup adapter = adapterMessageGroup.get();
        if (adapter == null) {
            finish();
            return;
        }

        if (expiry.isObsolete(date, idUser)) {
            handler.removeCallbacks(this);
            finish();
            adapter.obsoleteById(idMessage);
        } else {
            handler.postDelayed(this, CHECK_EVERY_MS);
        }
    }

    private void finish() {
        if (key != null) scheduled.remove(key);
    }
}
