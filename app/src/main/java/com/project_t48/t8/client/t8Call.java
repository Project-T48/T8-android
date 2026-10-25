package com.project_t48.t8.client;


import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.T8Context;

import com.projectt48.T7.records.result;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

/**
 * Fait passer un appel T7 du réseau à l'écran.
 *
 * <p>T7 bloque volontairement : il ne connaît pas la notion de thread d'affichage, qui n'existe ni
 * de la même façon ni sous le même nom selon l'hôte. C'est donc ici, et seulement ici, que T8
 * décide où l'appel s'exécute et où la réponse est rendue.
 *
 * <pre>{@code
 * t8Call.run(() -> t8Client.get(context).accounts().login(email, password), new t8Call.onResult<>() {
 *     public void onSuccess(modelUserExtra user) { afficher(user); }
 *     public void onFailure(String reason) { afficherErreur(reason); }
 * });
 * }</pre>
 *
 * <p>La réponse est rendue par un simple {@code post} sur le fil principal. L'ancien
 * {@code fonctionCallHandlerSecure} faisait l'inverse : il postait puis <em>attendait</em> le fil
 * d'interface avec un {@code wait} de sept secondes — un appel réseau pouvait donc bloquer le fil
 * appelant, et une réentrance pouvait le figer. Rien n'attend plus personne ici.
 */
public final class t8Call {

    /**
     * Les appels partent sur des threads démons : une réponse en vol n'empêche pas l'application
     * de se fermer.
     */
    private static final ExecutorService POOL = Executors.newCachedThreadPool(runnable -> {
        Thread thread = new Thread(runnable, "t8Call");
        thread.setDaemon(true);
        return thread;
    });

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private t8Call() {
    }

    /**
     * Ce que l'écran veut savoir du résultat.
     *
     * <p>{@link #onFailure} a un corps vide : un écran qui n'affiche pas d'erreur n'a pas à écrire
     * une méthode pour l'ignorer. Le motif vient du serveur ou de T7 — {@code refused},
     * {@code session}, {@code network}, {@code invalid}…
     */
    public interface onResult<T> {

        void onSuccess(T value);

        default void onFailure(@Nullable String reason) {
        }
    }

    /**
     * Exécute un appel T7 en arrière-plan et rend la réponse sur le fil principal.
     */
    public static <T> void run(@NonNull Supplier<result<T>> call, @NonNull onResult<T> callback) {
        POOL.execute(() -> {
            final result<T> outcome;
            try {
                outcome = call.get();
            } catch (Exception e) {
                // T7 ne lève pas, mais un appelant peut passer un lambda qui lève : l'écran doit
                // l'apprendre plutôt que de rester à attendre une réponse qui ne viendra pas
                MAIN.post(() -> callback.onFailure(e.getMessage() != null ? e.getMessage() : "exception"));
                return;
            }

            MAIN.post(() -> {
                final T value = outcome.value();
                if (outcome.successful() && value != null) {
                    callback.onSuccess(value);
                    return;
                }
                // une session perdue concerne toute l'application, pas seulement l'écran appelant :
                // sans ce retour à la connexion, chaque appel suivant échouait jusqu'au relancement
                if (sessionExpiry.isSessionLost(outcome.reason())) {
                    sessionExpiry.handle(T8Context.getAppContext());
                }
                callback.onFailure(outcome.reason());
            });
        });
    }

    /**
     * Exécute une action en arrière-plan, sans réponse attendue — une déconnexion, un envoi dont le
     * résultat n'intéresse pas l'écran.
     */
    public static void run(@NonNull Runnable action) {
        POOL.execute(() -> {
            try {
                action.run();
            } catch (Exception e) {
                // une exception qui s'échappe d'un fil du pool arrête toute l'application : l'action
                // est sans réponse attendue, il n'y a personne à qui la rendre
                Log.e("t8Call", "action en arrière-plan : " + e, e);
            }
        });
    }
}
