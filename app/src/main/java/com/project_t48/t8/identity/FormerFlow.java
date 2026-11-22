package com.project_t48.t8.identity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.projectt48.T7.records.formerState;
import com.projectt48.T7.records.result;

import java.util.List;
import java.util.function.Function;

/**
 * The old master an emergency replaced, once it answers again (HiF IDENTITY.md §5.7): T8 signs in there with its
 * password, gives it the chain of the new master (it is then frozen), and does what the user chose. A phone without
 * that chain (it signed in on the old master, which said it is frozen) gives an empty file: the old master, already
 * frozen, needs nothing more.
 *
 * <ul>
 *   <li>{@link Choice#RETURN}: the old master signs the return and is the master again (the new one erases its master
 *       data when it learns it);</li>
 *   <li>{@link Choice#FINAL}: the old master gives the final copy of the account, the new master completes the profile
 *       and gives a receipt, the old master erases its master data;</li>
 *   <li>{@link Choice#DELETE}: the old master erases everything it has of the identity.</li>
 * </ul>
 */
public final class FormerFlow {

    public enum Choice {RETURN, FINAL, DELETE}

    public enum Step {LOGIN, STATE, RETURN, COPY, RECEIPT, DELETE}

    /** The old master, through a session of its own (in memory, closed at the end). */
    public interface Former {
        result<Boolean> login(String email, String password);

        result<formerState> freeze(List<String> identityFileOfTheNewMaster);

        result<List<String>> returnHere(String password, @Nullable String otp);

        result<List<String>> finalCopy();

        result<Boolean> finalReceipt(List<String> receipt);

        result<Boolean> deleteHere(String password, @Nullable String otp);

        void close();
    }

    /** The new master, through this phone's session. */
    public interface Current {
        /** What the new master gave at the last login by password, {@code null} if nothing. */
        @Nullable
        KeptIdentity kept();

        result<List<String>> takeCopy(List<String> copy);
    }

    public interface Progress {
        void step(@NonNull Step step);

        void failed(@NonNull Step step, @Nullable String reason);

        void done(@NonNull Choice choice, @NonNull String former);
    }

    /**
     * The old master is no more than a secondary (a return to the master it had replaced left it): it erased its master
     * data, nothing is left to choose there. Given as the reason of a failure at {@link Step#STATE}.
     */
    public static final String SECONDARY = "secondary";

    private final Current current;
    private final Function<String, Former> formers;

    public FormerFlow(@NonNull Current current, @NonNull Function<String, Former> formers) {
        this.current = current;
        this.formers = formers;
    }

    /** Runs the choice on the old master {@code former}; blocks. */
    @WorkerThread
    public void run(@NonNull String former, @NonNull Choice choice, @NonNull String email, @NonNull String password,
                    @Nullable String otp, @NonNull Progress progress) {
        final KeptIdentity kept = current.kept();
        final List<String> file = kept != null && kept.complete() ? kept.file() : List.of();
        final Former old = formers.apply(former);
        try {
            progress.step(Step.LOGIN);
            final result<Boolean> login = old.login(email, password);
            if (!succeeded(login)) {
                progress.failed(Step.LOGIN, login.reason());
                return;
            }
            progress.step(Step.STATE);
            final result<formerState> state = old.freeze(file);
            if (!succeeded(state)) {
                progress.failed(Step.STATE, state.reason());
                return;
            }
            if (SECONDARY.equals(state.value().state())) {
                progress.failed(Step.STATE, SECONDARY);
                return;
            }
            switch (choice) {
                case RETURN -> {
                    progress.step(Step.RETURN);
                    if (!state.value().canReturn()) {
                        progress.failed(Step.RETURN, "returnClosed");
                        return;
                    }
                    final result<List<String>> back = old.returnHere(password, otp);
                    if (!succeeded(back)) {
                        progress.failed(Step.RETURN, back.reason());
                        return;
                    }
                }
                case FINAL -> {
                    progress.step(Step.COPY);
                    final result<List<String>> copy = old.finalCopy();
                    if (!succeeded(copy)) {
                        progress.failed(Step.COPY, copy.reason());
                        return;
                    }
                    final result<List<String>> receipt = current.takeCopy(copy.value());
                    if (!succeeded(receipt)) {
                        progress.failed(Step.COPY, receipt.reason());
                        return;
                    }
                    progress.step(Step.RECEIPT);
                    final result<Boolean> erased = old.finalReceipt(receipt.value());
                    if (!succeeded(erased)) {
                        progress.failed(Step.RECEIPT, erased.reason());
                        return;
                    }
                }
                case DELETE -> {
                    progress.step(Step.DELETE);
                    final result<Boolean> deleted = old.deleteHere(password, otp);
                    if (!succeeded(deleted)) {
                        progress.failed(Step.DELETE, deleted.reason());
                        return;
                    }
                }
            }
            progress.done(choice, former);
        } finally {
            old.close();
        }
    }

    private static boolean succeeded(@Nullable result<?> answer) {
        return answer != null && answer.successful() && answer.value() != null;
    }
}
