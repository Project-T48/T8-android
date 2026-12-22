package com.project_t48.t8.client;

import android.content.Context;

import androidx.annotation.NonNull;

import com.projectt48.T7.api.restAccounts;

/**
 * The login through T10-rest, assembled with {@link t8Client} on the same server and the same storage. It is {@link
 * t8Client} that plugs the reopening of T10's sessions into T7's transport ({@code clientT7.rest}): a HiF call
 * refused with a stored {@code t10r_} token is reopened through {@code session/renew}, never through HiF's {@code
 * renewSession}.
 */
public final class t8Rest {

    /** The realm of T8 accounts in T10. */
    public static final String REALM = t8Client.REALM;

    private t8Rest() {
    }

    /** The shared REST client; rebuilt with {@link t8Client} when the server's address changes. */
    @NonNull
    public static restAccounts get(@NonNull Context context) {
        return t8Client.rest(context);
    }
}
