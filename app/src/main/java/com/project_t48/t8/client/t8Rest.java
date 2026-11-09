package com.project_t48.t8.client;

import android.content.Context;

import androidx.annotation.NonNull;

import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.api.restAccounts;

/**
 * La connexion par T10-rest, montée sur le même serveur et le même stockage que {@link t8Client}.
 *
 * <p>Branche aussi la rouverture des sessions de T10 dans le transport de T7 ({@code clientT7.restRenewal}) : un
 * appel de HiF refusé avec un jeton {@code t10r_} rangé se rouvre par {@code session/renew}, jamais par
 * {@code renewSession} de HiF. Sans jeton {@code t10r_} rangé, rien ne change.
 */
public final class t8Rest {

    /** Le realm des comptes T8 dans T10. */
    public static final String REALM = "HiF";

    /** Le client REST et le client de HiF qui l'a vu naître, publiés ensemble. */
    private record Holder(clientT7 client, restAccounts rest) {
    }

    private static volatile Holder holder;

    private t8Rest() {
    }

    /** Le client REST partagé ; reconstruit avec {@link t8Client} quand l'adresse du serveur change. */
    @NonNull
    public static restAccounts get(@NonNull Context context) {
        final clientT7 client = t8Client.get(context);
        Holder current = holder;
        if (current == null || current.client() != client) {
            synchronized (t8Rest.class) {
                current = holder;
                if (current == null || current.client() != client) {
                    final restAccounts rest = new restAccounts(fonctionUserPreferences.getBaseUrl(), REALM,
                            new sessionStorageAndroid(context), new httpCallOkHttp());
                    client.restRenewal(rest);
                    current = new Holder(client, rest);
                    holder = current;
                }
            }
        }
        return current.rest();
    }
}
