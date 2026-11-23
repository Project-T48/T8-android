package com.project_t48.t8.client;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T7.interfaces.httpCall;

import java.util.Map;
import java.util.concurrent.TimeUnit;

import okhttp3.FormBody;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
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

        return execute(request.build());
    }

    /**
     * Une requête dont le corps est du JSON : les appels de T10-rest (connexion, session, déconnexion). Sans
     * {@code @Override} tant que T8 peut être construit contre un T7 qui n'a pas encore cette méthode ; contre
     * le T7 qui l'a, c'est elle qui est appelée.
     */
    public httpResponse request(String method, String url, Map<String, String> headers, @Nullable String jsonBody) {
        final Request.Builder request = new Request.Builder().url(url)
                .header("Accept", "application/json, application/problem+json");
        for (Map.Entry<String, String> header : headers.entrySet()) {
            request.addHeader(header.getKey(), header.getValue());
        }

        final RequestBody body;
        if (jsonBody != null) {
            body = RequestBody.create(jsonBody, JSON);
        } else if ("GET".equals(method)) {
            body = null;
        } else {
            // OkHttp refuse un POST sans corps
            body = RequestBody.create(new byte[0]);
        }
        try {
            return execute(request.method(method, body).build());
        } catch (IllegalArgumentException refused) {
            // une adresse ou une méthode que OkHttp refuse : pas de réponse, comme un réseau coupé
            trace(method + " " + cut(url), refused);
            return httpResponse.networkError();
        }
    }

    private httpResponse execute(@NonNull Request request) {
        try (Response response = client.newCall(request).execute()) {
            final ResponseBody responseBody = response.body();
            // le corps est lu ici, dans le try : hors du bloc, la connexion est déjà rendue au pool
            return new httpResponse(response.code(), responseBody != null ? responseBody.string() : null);
        } catch (Exception e) {
            // un réseau coupé est un cas ordinaire, pas un incident : T7 attend une réponse, pas
            // une exception. The exception itself goes to Logcat: T7 only says « network »
            trace(request.method() + " " + request.url().host() + request.url().encodedPath(), e);
            return httpResponse.networkError();
        }
    }

    /** Tag of the network failures in Logcat (HiF JOURNAL-CONNEXION.md, B). */
    static final String TAG = "T7-http";

    /** The failure in Logcat: the call and the exception with its causes, never a header nor a body. */
    private static void trace(@NonNull String call, @NonNull Exception error) {
        try {
            android.util.Log.w(TAG, call + " : " + describe(error));
        } catch (RuntimeException noAndroid) {
            // a test on the JVM has no Android journal: the answer stays a cut network
        }
    }

    /** The exception and its causes in one line: « SSLHandshakeException: … ← CertPathValidatorException: … ». */
    @NonNull
    static String describe(@NonNull Throwable error) {
        final StringBuilder text = new StringBuilder();
        Throwable current = error;
        for (int depth = 0; current != null && depth < 4; depth++, current = current.getCause()) {
            if (depth > 0) text.append(" ← ");
            text.append(current.getClass().getSimpleName());
            if (current.getMessage() != null) text.append(": ").append(current.getMessage());
            if (current.getCause() == current) break;
        }
        return cut(text.toString());
    }

    @NonNull
    private static String cut(@Nullable String text) {
        if (text == null) return "-";
        return text.length() > 300 ? text.substring(0, 300) + "…" : text;
    }

    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
}
