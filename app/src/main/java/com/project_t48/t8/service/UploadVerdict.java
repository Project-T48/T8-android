package com.project_t48.t8.service;

import androidx.annotation.NonNull;

import com.projectt48.T7.records.uploadOutcome;
import com.projectt48.T7.records.uploadResult;

/**
 * What the upload worker does with the answer of HiF's resource server, and what it tells the user
 * when the file cannot be sent. The classification of the HTTP answer is T7's
 * ({@code resources.classifyUpload}); this adds the two decisions that belong to the application.
 *
 * <p>The contract: every 4xx and the 507 are permanent for the same request, so retrying them only
 * delays the failure notification and hammers the server; the 401 needs a new login first; the 429,
 * the 500, the other 5xx and a network failure are transient.
 *
 * @param step       what the worker does with this file
 * @param loginAgain true when the session is gone: the worker sends the user back to the login
 *                   screen, then tries again once the user is logged in
 * @param failure    why the file will never be sent, for {@link Step#FAIL}; {@link Failure#NONE} otherwise
 */
record UploadVerdict(@NonNull Step step, boolean loginAgain, @NonNull Failure failure) {

    /**
     * The worker's decision for one file.
     */
    enum Step {
        /** The file is stored. */
        OK,
        /** Try again later, with WorkManager's back-off. */
        RETRY,
        /** The same request will never succeed: stop and tell the user. */
        FAIL
    }

    /**
     * Why a file will not be sent, to choose the text the user reads.
     */
    enum Failure {
        /** No permanent failure (yet): a transient error that ran out of attempts says nothing more. */
        NONE,
        /** The file is above the limit the client knows, checked before sending. */
        TOO_LARGE,
        /** The server answered 413: the file is above ITS limit, which may be lower than ours. */
        TOO_LARGE_ON_SERVER,
        /** The server answered 415: that kind of file is not stored. */
        UNSUPPORTED_TYPE,
        /** The server answered 507: the storage space of the user is full. */
        QUOTA,
        /** Any other permanent refusal: bad name or folder, forbidden, file gone from the phone... */
        REFUSED
    }

    /**
     * The decision for an answer already classified by T7.
     */
    @NonNull
    static UploadVerdict of(@NonNull uploadResult result) {
        final uploadOutcome outcome = result.outcome();
        switch (outcome) {
            case OK:
                return new UploadVerdict(Step.OK, false, Failure.NONE);
            case LOGIN_AGAIN:
                return new UploadVerdict(Step.RETRY, true, Failure.NONE);
            case RETRY_LATER:
                return new UploadVerdict(Step.RETRY, false, Failure.NONE);
            default:
                return new UploadVerdict(Step.FAIL, false, failureOf(result.status()));
        }
    }

    /**
     * A permanent failure the client found out by itself, without asking the server.
     */
    @NonNull
    static UploadVerdict failed(@NonNull Failure failure) {
        return new UploadVerdict(Step.FAIL, false, failure);
    }

    @NonNull
    private static Failure failureOf(int status) {
        switch (status) {
            case 413:
                return Failure.TOO_LARGE_ON_SERVER;
            case 415:
                return Failure.UNSUPPORTED_TYPE;
            case 507:
                return Failure.QUOTA;
            default:
                return Failure.REFUSED;
        }
    }
}
