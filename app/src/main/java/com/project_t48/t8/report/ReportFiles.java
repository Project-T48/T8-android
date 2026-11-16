package com.project_t48.t8.report;

import android.content.Context;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Where a report's files wait to be shared: a folder of the cache, handed to the chosen application through the
 * {@code FileProvider} declared in the manifest. Files older than a day are removed at the next report.
 */
public final class ReportFiles {

    /**
     * The folder, under the cache; {@code res/xml/report_paths.xml} names the same one. A logout erases it
     * ({@code AccountData.CACHE_FOLDERS}): its screenshots and logs can show the account's messages.
     */
    public static final String FOLDER = "reports";
    /** The provider's authority is the application id followed by this. */
    static final String AUTHORITY_SUFFIX = ".reports";

    private static final long KEPT_MS = 24L * 60 * 60 * 1000;

    private ReportFiles() {
    }

    @NonNull
    static File folder(@NonNull Context context) {
        final File folder = new File(context.getCacheDir(), FOLDER);
        //noinspection ResultOfMethodCallIgnored: a folder that cannot be made fails at the write, which says so
        folder.mkdirs();
        return folder;
    }

    /** A new file for a screenshot. */
    @NonNull
    static File newScreenshot(@NonNull Context context) {
        return new File(folder(context), "capture-" + stamp() + ".png");
    }

    /** Writes the report's text and gives its file. */
    @NonNull
    static File writeText(@NonNull Context context, @NonNull String text) throws IOException {
        final File file = new File(folder(context), "rapport-t8-" + stamp() + ".txt");
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            writer.write(text);
        }
        return file;
    }

    /** The address another application reads the file by. */
    @NonNull
    static Uri uri(@NonNull Context context, @NonNull File file) {
        return FileProvider.getUriForFile(context, context.getPackageName() + AUTHORITY_SUFFIX, file);
    }

    /** Removes the files of reports made more than a day ago. */
    static void purgeOld(@NonNull Context context) {
        final File[] files = folder(context).listFiles();
        if (files == null) return;
        final long limit = System.currentTimeMillis() - KEPT_MS;
        for (File file : files) {
            //noinspection ResultOfMethodCallIgnored: a file left is removed at a later report
            if (file.lastModified() < limit) file.delete();
        }
    }

    @NonNull
    private static String stamp() {
        return new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(new Date());
    }
}
