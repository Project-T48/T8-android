package com.project_t48.t8.chat;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;

import java.io.File;

/**
 * Where the files a form makes before sending wait (HiF FORMATS.md step 3): a voice note or the sound of a slideshow,
 * an annotated photo, a loop copied without its sound. A folder of the cache of its own, erased at logout with the
 * account's other cache folders ({@code AccountData.CACHE_FOLDERS}): they are the account's media.
 */
public final class FormatFiles {

    /** The folder, inside the cache. */
    public static final String DIR = "formats";

    private FormatFiles() {
    }

    /** The folder, made when missing. */
    @NonNull
    public static File dir(@NonNull Context context) {
        final File dir = new File(context.getCacheDir(), DIR);
        if (!dir.isDirectory() && !dir.mkdirs()) Log.w("T8Formats", "dossier des formats impossible à créer");
        return dir;
    }
}
