package com.project_t48.t8.fonction;

import androidx.annotation.NonNull;

import java.io.IOException;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import okio.Buffer;
import okio.BufferedSink;
import okio.ForwardingSink;
import okio.Okio;
import okio.Sink;

/**
 * The type Fonction progress okhttp.
 */
public class fonctionProgressOkhttp extends RequestBody {

    /**
     * The Delegate.
     */
    protected RequestBody delegate;
    /**
     * The Listener.
     */
    protected Listener listener;

    /**
     * The Counting sink.
     */
    protected CountingSink countingSink;

    /**
     * Instantiates a new Fonction progress okhttp.
     *
     * @param delegate the delegate
     * @param listener the listener
     */
    public fonctionProgressOkhttp(RequestBody delegate, Listener listener) {
        this.delegate = delegate;
        this.listener = listener;
    }

    /**
     * Content type media type.
     *
     * @return the media type
     */
    @Override
    public MediaType contentType() {
        return delegate.contentType();
    }

    /**
     * Content length long.
     *
     * @return the long
     */
    @Override
    public long contentLength() {
        try {
            return delegate.contentLength();
        } catch (IOException ignored) {
            return -1;
        }
    }

    /**
     * Write to.
     *
     * @param sink the sink
     * @throws IOException the io exception
     */
    @Override
    public void writeTo(@NonNull BufferedSink sink) throws IOException {

        countingSink = new CountingSink(sink);
        BufferedSink bufferedSink = Okio.buffer(countingSink);

        delegate.writeTo(bufferedSink);

        bufferedSink.flush();
    }

    /**
     * The interface Listener.
     */
    public interface Listener {
        /**
         * On request progress.
         *
         * @param bytesWritten  the bytes written
         * @param contentLength the content length
         */
        void onRequestProgress(long bytesWritten, long contentLength);
    }

    /**
     * The type Counting sink.
     */
    protected final class CountingSink extends ForwardingSink {

        /**
         * The Bytes written.
         */
        private long bytesWritten = 0;

        /**
         * Instantiates a new Counting sink.
         *
         * @param delegate the delegate
         */
        public CountingSink(@NonNull Sink delegate) {
            super(delegate);
        }

        /**
         * Write.
         *
         * @param source    the source
         * @param byteCount the byte count
         * @throws IOException the io exception
         */
        @Override
        public void write(@NonNull Buffer source, long byteCount) throws IOException {
            super.write(source, byteCount);

            bytesWritten += byteCount;
            listener.onRequestProgress(bytesWritten, contentLength());
        }

    }

}
