package com.project_t48.t8.media;

import static org.junit.Assert.assertEquals;

import com.bumptech.glide.load.HttpException;
import com.bumptech.glide.load.engine.GlideException;

import org.junit.Test;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.Collections;

/**
 * What a failed read of a media means: Glide and Media3 report it in their own words, and every screen used to
 * read all of them as "not found". These cases are the whole decision table.
 */
public class MediaFailureTest {

    // ---- the HTTP status ----

    @Test
    public void refusedSessionIsUnauthorized() {
        assertEquals(MediaFailure.UNAUTHORIZED, MediaFailure.ofStatus(401));
        assertEquals(MediaFailure.UNAUTHORIZED, MediaFailure.ofStatus(403));
    }

    @Test
    public void missingFileIsNotFound() {
        assertEquals(MediaFailure.NOT_FOUND, MediaFailure.ofStatus(404));
        assertEquals(MediaFailure.NOT_FOUND, MediaFailure.ofStatus(410));
        // any other refusal of the address is as final
        assertEquals(MediaFailure.NOT_FOUND, MediaFailure.ofStatus(400));
        assertEquals(MediaFailure.NOT_FOUND, MediaFailure.ofStatus(416));
    }

    @Test
    public void busyOrSlowServerIsTransient() {
        for (int status : new int[]{408, 425, 429, 500, 502, 503, 504, 599}) {
            assertEquals(String.valueOf(status), MediaFailure.TRANSIENT, MediaFailure.ofStatus(status));
        }
    }

    @Test
    public void noAnswerIsTransient() {
        assertEquals(MediaFailure.TRANSIENT, MediaFailure.ofStatus(0));
        assertEquals(MediaFailure.TRANSIENT, MediaFailure.ofStatus(-1));
    }

    @Test
    public void unsupportedMediaTypeIsUnreadable() {
        assertEquals(MediaFailure.UNREADABLE, MediaFailure.ofStatus(415));
    }

    // ---- what Glide reports ----

    @Test
    public void glideHttpStatusIsReadInTheCauses() {
        final GlideException failed = new GlideException("Failed to load resource",
                Collections.singletonList(new HttpException("Request failed", 404)));
        assertEquals(MediaFailure.NOT_FOUND, MediaFailure.of(failed));

        final GlideException refused = new GlideException("Failed to load resource",
                Collections.singletonList(new HttpException("Forbidden", 403)));
        assertEquals(MediaFailure.UNAUTHORIZED, MediaFailure.of(refused));

        final GlideException busy = new GlideException("Failed to load resource",
                Collections.singletonList(new HttpException("Unavailable", 503)));
        assertEquals(MediaFailure.TRANSIENT, MediaFailure.of(busy));
    }

    @Test
    public void glideWrapsTheStatusInOtherExceptions() {
        // Glide's own exception holds the loader's exception, which holds the HTTP one
        final GlideException inner = new GlideException("Fetching data failed",
                Collections.singletonList(new HttpException("Not found", 404)));
        final GlideException outer = new GlideException("Failed to load resource",
                Arrays.<Throwable>asList(inner, inner));
        assertEquals(MediaFailure.NOT_FOUND, MediaFailure.of(outer));
    }

    @Test
    public void networkErrorsAreTransient() {
        assertEquals(MediaFailure.TRANSIENT, MediaFailure.of(new SocketTimeoutException("timeout")));
        assertEquals(MediaFailure.TRANSIENT, MediaFailure.of(new UnknownHostException("hif")));
        assertEquals(MediaFailure.TRANSIENT, MediaFailure.of(new IOException("reset")));

        final GlideException timeout = new GlideException("Failed to load resource",
                Collections.singletonList(new SocketTimeoutException("timeout")));
        assertEquals(MediaFailure.TRANSIENT, MediaFailure.of(timeout));
    }

    @Test
    public void whatIsNotIoIsUnreadable() {
        // a decoder refusing the bytes: the same bytes come back at the next request
        assertEquals(MediaFailure.UNREADABLE, MediaFailure.of(new IllegalStateException("decode")));
        final GlideException decode = new GlideException("Failed to load resource",
                Collections.singletonList(new RuntimeException("Failed to decode")));
        assertEquals(MediaFailure.UNREADABLE, MediaFailure.of(decode));
    }

    @Test
    public void aFailureWithoutDetailsIsTransientButAGlideFailureWithNoCauseIsNot() {
        // the listener gets null when the loader gives no detail at all: ask again
        assertEquals(MediaFailure.TRANSIENT, MediaFailure.of(null));
        // Glide's "no model loader" or "null model": nothing in it that a second request would change
        assertEquals(MediaFailure.UNREADABLE, MediaFailure.of(new GlideException("Failed to load resource")));
    }

    @Test
    public void statusWinsOverTheIoExceptionThatCarriesIt() {
        // an IOException holding a 404: the status says more than "it is an I/O error"
        final IOException io = new IOException("bad status", new HttpException("Not found", 404));
        assertEquals(MediaFailure.NOT_FOUND, MediaFailure.of(io));
    }

    @Test
    public void aCauseThatPointsBackDoesNotLoopForEver() {
        final RuntimeException a = new RuntimeException("a");
        final RuntimeException b = new RuntimeException("b");
        a.initCause(b);
        b.initCause(a);
        assertEquals(MediaFailure.UNREADABLE, MediaFailure.of(a));
    }

    // ---- what Media3 reports ----

    @Test
    public void media3StatusIsReadByNameInTheCauses() {
        // the same name as Media3's HttpDataSource.InvalidResponseCodeException, which carries a responseCode
        assertEquals(MediaFailure.NOT_FOUND,
                MediaFailure.ofPlayback(2004, new HttpDataSource$InvalidResponseCodeException(404)));
        assertEquals(MediaFailure.UNAUTHORIZED,
                MediaFailure.ofPlayback(2004, new HttpDataSource$InvalidResponseCodeException(401)));
        assertEquals(MediaFailure.TRANSIENT,
                MediaFailure.ofPlayback(2004, new HttpDataSource$InvalidResponseCodeException(503)));
    }

    @Test
    public void media3ErrorCodes() {
        assertEquals(MediaFailure.TRANSIENT, MediaFailure.ofPlayback(2004, null));
        assertEquals(MediaFailure.NOT_FOUND, MediaFailure.ofPlayback(2005, null));
        assertEquals(MediaFailure.UNAUTHORIZED, MediaFailure.ofPlayback(2006, null));
        // the network: no connection (2002), timeout (2002 / 1003), unspecified I/O (2000)
        for (int code : new int[]{1000, 1001, 1003, 2000, 2001, 2002}) {
            assertEquals(String.valueOf(code), MediaFailure.TRANSIENT, MediaFailure.ofPlayback(code, null));
        }
        // the bytes came and cannot be played: parsing (3xxx), decoding (4xxx), audio sink (5xxx), DRM (6xxx is ours)
        for (int code : new int[]{3001, 3002, 4001, 4003, 5001, 5002}) {
            assertEquals(String.valueOf(code), MediaFailure.UNREADABLE, MediaFailure.ofPlayback(code, null));
        }
        assertEquals(MediaFailure.UNREADABLE, MediaFailure.ofPlayback(2003, null));
    }

    @Test
    public void media3IoErrorReadsItsCause() {
        assertEquals(MediaFailure.TRANSIENT, MediaFailure.ofPlayback(2001, new SocketTimeoutException("timeout")));
        assertEquals(MediaFailure.NOT_FOUND,
                MediaFailure.ofPlayback(2004, new IOException("status", new HttpException("gone", 410))));
    }
}
