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
 * Takes a T7 call from the network to the screen.
 *
 * <p>T7 blocks on purpose: it does not know the notion of a display thread, which exists neither in the same way nor
 * under the same name from one host to another. So it is here, and only here, that T8 decides where the call runs and
 * where the answer is given.
 *
 * <pre>{@code
 * t8Call.run(() -> t8Client.get(context).accounts().login(email, password), new t8Call.onResult<>() {
 *     public void onSuccess(modelUserExtra user) { show(user); }
 *     public void onFailure(String reason) { showError(reason); }
 * });
 * }</pre>
 *
 * <p>The answer is given by a simple {@code post} on the main thread. The old {@code fonctionCallHandlerSecure} did
 * the opposite: it posted then <em>waited</em> for the interface thread with a seven-second {@code wait} — a network
 * call could therefore block the calling thread, and a reentrance could freeze it. Nothing waits for anyone here any
 * more.
 */
public final class t8Call {

    /**
     * Calls run on daemon threads: an answer in flight does not prevent the application from closing.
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
     * What the screen wants to know of the result.
     *
     * <p>{@link #onFailure} has an empty body: a screen that displays no error does not have to write a method to
     * ignore it. The reason comes from the server or from T7 — {@code refused}, {@code session}, {@code network},
     * {@code invalid}…
     */
    public interface onResult<T> {

        void onSuccess(T value);

        default void onFailure(@Nullable String reason) {
        }
    }

    /**
     * Runs a T7 call in the background and gives the answer on the main thread.
     */
    public static <T> void run(@NonNull Supplier<result<T>> call, @NonNull onResult<T> callback) {
        POOL.execute(() -> {
            final result<T> outcome;
            try {
                outcome = call.get();
            } catch (Exception e) {
                // T7 does not throw, but a caller may pass a lambda that throws: the screen must learn of it rather
                // than keep waiting for an answer that will not come
                MAIN.post(() -> callback.onFailure(e.getMessage() != null ? e.getMessage() : "exception"));
                return;
            }

            MAIN.post(() -> {
                final T value = outcome.value();
                if (outcome.successful() && value != null) {
                    callback.onSuccess(value);
                    return;
                }
                // a lost session concerns the whole application, not only the calling screen: without this return to
                // the login, each following call failed until the restart
                if (sessionExpiry.isSessionLost(outcome.reason())) {
                    sessionExpiry.handle(T8Context.getAppContext());
                }
                callback.onFailure(outcome.reason());
            });
        });
    }

    /**
     * Runs an action in the background, with no answer expected — a sign-out, a sending whose result does not
     * interest the screen.
     */
    public static void run(@NonNull Runnable action) {
        POOL.execute(() -> {
            try {
                action.run();
            } catch (Exception e) {
                // an exception escaping from a thread of the pool stops the whole application: the action expects no
                // answer, there is no one to give it to
                Log.e("t8Call", "action en arrière-plan : " + e, e);
            }
        });
    }
}
