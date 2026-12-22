package com.project_t48.t8.fragment;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * The photo chosen at the registration, kept until the new account is signed in. Storing that account erases the
 * folders of the one that was on this phone before ({@code AccountData.FILES_FOLDERS}), where a photo just taken in T8
 * lies too: the copy is in a folder of its own, erased as soon as the photo is handed over to the upload.
 */
final class RegistrationPhoto {

    static final String DIR = "registration";
    private static final String NAME = "photo";

    private RegistrationPhoto() {
    }

    /** The path of the copy; the photo itself when it could not be copied, {@code null} when none was chosen. */
    @Nullable
    static String keep(@NonNull Context context, @Nullable String photo) {
        return photo == null ? null : copy(new File(photo), new File(context.getCacheDir(), DIR));
    }

    /** Pure file work, for the tests. */
    @NonNull
    static String copy(@NonNull File photo, @NonNull File folder) {
        final File kept = new File(folder, NAME);
        try {
            Files.createDirectories(folder.toPath());
            Files.copy(photo.toPath(), kept.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return kept.getPath();
        } catch (IOException | RuntimeException e) {
            Log.w("RegistrationPhoto", "photo de profil non mise à part : " + e);
            return photo.getPath();
        }
    }

    static void forget(@NonNull Context context) {
        final File kept = new File(new File(context.getCacheDir(), DIR), NAME);
        if (kept.exists() && !kept.delete()) Log.w("RegistrationPhoto", "copie de la photo de profil non effacée");
    }
}
