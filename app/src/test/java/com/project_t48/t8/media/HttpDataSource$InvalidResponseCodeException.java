package com.project_t48.t8.media;

import java.io.IOException;

/**
 * Stands in for Media3's {@code HttpDataSource.InvalidResponseCodeException} (its constructor wants an Android
 * {@code Uri}): {@link MediaFailure} recognises that exception by its name and reads its public
 * {@code responseCode}, so a class with the same ending and field is read the same way.
 */
public class HttpDataSource$InvalidResponseCodeException extends IOException {

    public final int responseCode;

    public HttpDataSource$InvalidResponseCodeException(int responseCode) {
        super("Response code: " + responseCode);
        this.responseCode = responseCode;
    }
}
