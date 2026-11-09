package com.project_t48.t8.client;

import android.content.Context;

import androidx.annotation.NonNull;

import com.projectt48.T7.api.restAccounts;

/**
 * La connexion par T10-rest, montée avec {@link t8Client} sur le même serveur et le même stockage. C'est
 * {@link t8Client} qui branche la rouverture des sessions de T10 dans le transport de T7 ({@code clientT7.restRenewal}) :
 * un appel de HiF refusé avec un jeton {@code t10r_} rangé se rouvre par {@code session/renew}, jamais par
 * {@code renewSession} de HiF.
 */
public final class t8Rest {

    /** Le realm des comptes T8 dans T10. */
    public static final String REALM = t8Client.REALM;

    private t8Rest() {
    }

    /** Le client REST partagé ; reconstruit avec {@link t8Client} quand l'adresse du serveur change. */
    @NonNull
    public static restAccounts get(@NonNull Context context) {
        return t8Client.rest(context);
    }
}
