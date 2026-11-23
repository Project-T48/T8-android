package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;

import com.project_t48.t8.client.t8Call;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/** A refused login says where it was born and what T7 knew, in one line (HiF JOURNAL-CONNEXION.md). */
public class LoginTraceTest {

    @Test
    public void aRefusalNamesItsStageAndT7sDetail() {
        assertEquals("refus à l'étape « profil HiF (selectUserProfile) » : session — HTTP 401 de HiF (SESSION_EXPIRED)",
                LoginTrace.line(LoginTrace.STAGE_PROFILE, "session", "HTTP 401 de HiF (SESSION_EXPIRED)"));
        assertEquals("refus à l'étape « connexion T10-rest » : unknown", LoginTrace.line(LoginTrace.STAGE_REST, null, " "));
    }

    @Test
    public void theWrappedResultStillGetsItsAnswer() {
        final List<String> got = new ArrayList<>();
        final t8Call.onResult<String> then = new t8Call.onResult<String>() {
            @Override
            public void onSuccess(String value) {
                got.add("ok " + value);
            }

            @Override
            public void onFailure(String reason) {
                got.add("ko " + reason);
            }
        };
        final t8Call.onResult<String> traced = LoginTrace.failing(LoginTrace.STAGE_PROFILE, then);
        traced.onSuccess("ana");
        traced.onFailure("session");
        assertEquals(List.of("ok ana", "ko session"), got);
    }
}
