package com.project_t48.t8.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.projectt48.T7.api.resources;
import com.projectt48.T7.records.uploadResult;

import org.junit.Test;

/**
 * What the upload worker does with each answer of HiF's resource server: the contract of
 * {@code RESOURCES.md} section 3.1, through T7's classification, down to the decision of the worker and
 * the text told to the user. The old rule, "any non-2xx is retried", is gone: every 4xx and the 507
 * are permanent, so a refused file fails at once instead of three times.
 */
public class UploadVerdictTest {

    private static UploadVerdict verdictFor(int status) {
        return UploadVerdict.of(resources.classifyUpload(status, null, null));
    }

    @Test
    public void storedFileIsOk() {
        for (int status : new int[]{200, 201}) {
            final UploadVerdict verdict = verdictFor(status);
            assertEquals(UploadVerdict.Step.OK, verdict.step());
            assertFalse(verdict.loginAgain());
            assertEquals(UploadVerdict.Failure.NONE, verdict.failure());
        }
    }

    @Test
    public void everyFourHundredButTwoFailsAtOnce() {
        for (int status = 400; status < 500; status++) {
            if (status == 401 || status == 429) continue;
            final UploadVerdict verdict = verdictFor(status);
            assertEquals(String.valueOf(status), UploadVerdict.Step.FAIL, verdict.step());
            assertFalse(verdict.loginAgain());
        }
    }

    @Test
    public void quotaFailsAtOnce() {
        final UploadVerdict verdict = verdictFor(507);
        assertEquals(UploadVerdict.Step.FAIL, verdict.step());
        assertEquals(UploadVerdict.Failure.QUOTA, verdict.failure());
    }

    @Test
    public void theReasonTheUserReadsFollowsTheCode() {
        assertEquals(UploadVerdict.Failure.TOO_LARGE_ON_SERVER, verdictFor(413).failure());
        assertEquals(UploadVerdict.Failure.UNSUPPORTED_TYPE, verdictFor(415).failure());
        assertEquals(UploadVerdict.Failure.REFUSED, verdictFor(400).failure());
        assertEquals(UploadVerdict.Failure.REFUSED, verdictFor(403).failure());
        assertEquals(UploadVerdict.Failure.REFUSED, verdictFor(405).failure());
        assertEquals(UploadVerdict.Failure.REFUSED, verdictFor(404).failure());
    }

    @Test
    public void expiredSessionSendsTheUserToLoginThenRetries() {
        final UploadVerdict verdict = verdictFor(401);
        assertEquals(UploadVerdict.Step.RETRY, verdict.step());
        assertTrue(verdict.loginAgain());
        assertEquals(UploadVerdict.Failure.NONE, verdict.failure());
    }

    @Test
    public void tooManyRequestsIsRetriedWithoutLogin() {
        final UploadVerdict verdict = UploadVerdict.of(resources.classifyUpload(429, "30", null));
        assertEquals(UploadVerdict.Step.RETRY, verdict.step());
        assertFalse(verdict.loginAgain());
    }

    @Test
    public void serverErrorsAndNetworkFailuresAreRetried() {
        for (int status : new int[]{500, 502, 503, 504}) {
            final UploadVerdict verdict = verdictFor(status);
            assertEquals(String.valueOf(status), UploadVerdict.Step.RETRY, verdict.step());
            assertFalse(verdict.loginAgain());
        }
        final UploadVerdict network = UploadVerdict.of(uploadResult.networkError());
        assertEquals(UploadVerdict.Step.RETRY, network.step());
        assertFalse(network.loginAgain());
    }

    @Test
    public void aSizeFoundByTheClientIsAPermanentFailure() {
        final UploadVerdict verdict = UploadVerdict.failed(UploadVerdict.Failure.TOO_LARGE);
        assertEquals(UploadVerdict.Step.FAIL, verdict.step());
        assertEquals(UploadVerdict.Failure.TOO_LARGE, verdict.failure());
    }

    @Test
    public void theLimitToldToTheUserIsTheOneChecked() {
        // upload_error_too_large reads "(%1$d Mo au plus)" with this number
        assertEquals(50, resources.DEFAULT_MAX_FILE_BYTES / (1024 * 1024));
    }
}
