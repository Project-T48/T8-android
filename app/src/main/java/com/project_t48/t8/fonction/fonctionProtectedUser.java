package com.project_t48.t8.fonction;

import android.app.ActivityManager;
import android.content.Context;
import android.util.Patterns;
import android.util.DisplayMetrics;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.StringTokenizer;


/**
 * The type Fonction protected user.
 */
public class fonctionProtectedUser implements fonctionSecureDataForSQL.CancelForProtected {

    /**
     * Is my service running boolean.
     *
     * @param serviceClass the service class
     * @param context      the context
     * @return the boolean
     */
    public static boolean isMyServiceRunning(@NonNull Class<?> serviceClass, @NonNull Context context) {

        ActivityManager manager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        for (ActivityManager.RunningServiceInfo service : manager.getRunningServices(Integer.MAX_VALUE)) {
            if (serviceClass.getName().equals(service.service.getClassName())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Is valid email address boolean.
     *
     * @param emailAddress the email address
     * @return the boolean
     */
    public static boolean isValidEmailAddress(@Nullable String emailAddress) {
        // a null string is invalid
        if (emailAddress == null) return false;

        // a string without a "@" is an invalid email address
        if (!emailAddress.contains("@")) return false;

        // a string without a "."  is an invalid email address
        if (!emailAddress.contains(".")) return false;

        // JavaMail était chargée pour ce seul contrôle. Le motif d'Android reconnaît les mêmes
        // adresses, et fait déjà les trois vérifications ci-dessus — elles restent parce qu'elles
        // écartent le cas trivial sans construire d'expression régulière.
        return lastEmailFieldTwoCharsOrMore(emailAddress)
                && Patterns.EMAIL_ADDRESS.matcher(emailAddress).matches();
    }

    /**
     * Last email field two chars or more boolean.
     *
     * @param emailAddress the email address
     * @return the boolean
     */
    private static boolean lastEmailFieldTwoCharsOrMore(@Nullable String emailAddress) {
        if (emailAddress == null) return false;
        StringTokenizer st = new StringTokenizer(emailAddress, ".");
        String lastToken = null;
        while (st.hasMoreTokens()) {
            lastToken = st.nextToken();
        }

        assert lastToken != null;
        return lastToken.length() >= 2;
    }

    /**
     * Save.
     *
     * @param file  the file
     * @param bytes the bytes
     * @return faux si l'écriture a échoué : l'appelant ne doit pas envoyer le chemin d'un fichier absent
     */
    public static boolean save(@NonNull File file, byte[] bytes) {
        OutputStream output = null;
        // le dossier parent du fichier : retirer le nom du chemin par remplacement de texte retirait aussi
        // toute autre occurrence de ce nom dans le chemin
        File dir = file.getParentFile();
        if (dir != null && !dir.exists()) {
            dir.mkdirs();
        }
        try {
            output = new FileOutputStream(file);
            output.write(bytes);
            output.flush();
            return true;
        } catch (IOException ignored) {
            return false;
        } finally {
            if (output != null) {
                try {
                    output.close();
                } catch (IOException ignored) {
                }
            }
        }

    }

    public static float convertDpToPixel(float dp, @NonNull Context context) {
        return dp * ((float) context.getResources().getDisplayMetrics().densityDpi / DisplayMetrics.DENSITY_DEFAULT);

    }

    /**
     * Cancel.
     */
    @Override
    public void cancelProtect() {

    }
}
