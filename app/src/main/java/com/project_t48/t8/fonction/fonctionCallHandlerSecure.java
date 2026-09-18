package com.project_t48.t8.fonction;

import android.os.Looper;

import androidx.annotation.NonNull;

import com.project_t48.t8.T8Context;

/**
 * Fait exécuter une tâche sur le fil d'affichage.
 *
 * <h2>Ce qui a changé</h2>
 * Cette classe attendait que la tâche soit terminée avant de rendre la main. Un nom en
 * {@code runOnUiThread} ne promet pas cela, et personne ne peut le tenir sans risque : le fil
 * appelant restait bloqué le temps que le fil d'affichage se libère, ce qui, depuis un rappel
 * réseau ou un service, faisait passer toute l'application par un goulet d'étranglement.
 *
 * <p>Quatre défauts découlaient de cette attente :
 *
 * <ul>
 *   <li>la tâche était déposée par {@code postAtFrontOfQueue}, qui la faisait passer devant le
 *       dessin et les événements tactiles déjà en file — la documentation d'Android le décrit comme
 *       « très dangereux », précisément parce qu'il affame la file ;</li>
 *   <li>la boucle d'attente retirait la tâche de la file à <em>chaque</em> tour, dans un
 *       {@code finally} : réveillée avant que la tâche ait pu s'exécuter, elle la supprimait, et
 *       l'attente ne se terminait alors jamais ;</li>
 *   <li>passé sept secondes, elle remettait son compteur à zéro sans jamais sortir — une boucle
 *       infinie, qui plus est en tenant le moniteur du {@code Handler}, donc bloquant du même coup
 *       tous les autres appelants ;</li>
 *   <li>rien ne garantissait que la tâche s'exécute une seule fois.</li>
 * </ul>
 *
 * <p>Déposer la tâche suffit. Un appelant qui a besoin du résultat le récupère par un rappel — ce
 * que fait {@code t8Call} pour le réseau.
 */
public final class fonctionCallHandlerSecure {

    private fonctionCallHandlerSecure() {
    }

    /**
     * Exécute la tâche sur le fil d'affichage, et rend la main sans l'attendre.
     *
     * <p>Appelée depuis ce fil, elle exécute directement : passer par la file retarderait au tour
     * suivant une tâche qui peut se faire tout de suite.
     */
    public static void runOnUiThread(@NonNull Runnable task) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            task.run();
            return;
        }
        T8Context.getHandler().post(task);
    }
}
