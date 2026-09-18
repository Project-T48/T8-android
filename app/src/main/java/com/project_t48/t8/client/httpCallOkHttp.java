package com.project_t48.t8.client;

import androidx.annotation.NonNull;

import com.projectt48.T7.interfaces.httpCall;

import java.util.Map;
import java.util.concurrent.TimeUnit;

import okhttp3.FormBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Le transport HTTP de T7, sur l'OkHttp qu'embarque déjà l'application.
 *
 * <p>C'est ici que T8 exerce le choix que T7 lui laisse : {@code java.net.http} n'existe pas sur
 * Android, et l'application a de toute façon son client, ses délais et — le jour venu — ses
 * intercepteurs et son épinglage de certificat.
 *
 * <p>Le client est construit une fois : son pool de connexions n'a d'intérêt que réutilisé.
 */
public final class httpCallOkHttp implements httpCall {

    private final OkHttpClient client;

    public httpCallOkHttp() {
        this(new OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(20, TimeUnit.SECONDS)
                .readTimeout(2, TimeUnit.MINUTES)
                .build());
    }

    /**
     * Pour une application qui a déjà son client configuré : le sien est réutilisé tel quel.
     */
    public httpCallOkHttp(@NonNull OkHttpClient client) {
        this.client = client;
    }

    @Override
    public httpResponse post(String url, Map<String, String> headers, Map<String, String> form) {
        final FormBody.Builder body = new FormBody.Builder();
        for (Map.Entry<String, String> field : form.entrySet()) {
            body.add(field.getKey(), field.getValue());
        }

        final Request.Builder request = new Request.Builder().url(url).post(body.build());
        for (Map.Entry<String, String> header : headers.entrySet()) {
            request.addHeader(header.getKey(), header.getValue());
        }

        try (Response response = client.newCall(request.build()).execute()) {
            final ResponseBody responseBody = response.body();
            // le corps est lu ici, dans le try : hors du bloc, la connexion est déjà rendue au pool
            return new httpResponse(response.code(), responseBody != null ? responseBody.string() : null);
        } catch (Exception e) {
            // un réseau coupé est un cas ordinaire, pas un incident : T7 attend une réponse, pas
            // une exception
            return httpResponse.networkError();
        }
    }
}
