package com.project_t48.t8.report;

import androidx.annotation.NonNull;
import androidx.annotation.WorkerThread;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * The end of this process's own log. Android lets an application read its own lines without any permission; the
 * lines of other applications are not read.
 */
final class LogCapture {

    private LogCapture() {
    }

    /** The last lines of T8's log, oldest first; a single explaining line when logcat cannot be read. */
    @NonNull
    @WorkerThread
    static List<String> ownLog(int maxLines) {
        final List<String> lines = new ArrayList<>();
        Process process = null;
        try {
            process = new ProcessBuilder("logcat", "-d", "-v", "threadtime", "-t", Integer.toString(maxLines),
                    "--pid=" + android.os.Process.myPid()).redirectErrorStream(true).start();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) lines.add(line);
            }
            process.waitFor(5, TimeUnit.SECONDS);
        } catch (IOException unreadable) {
            lines.add("(journal illisible : " + unreadable.getMessage() + ")");
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } finally {
            if (process != null) process.destroy();
        }
        return lines;
    }
}
