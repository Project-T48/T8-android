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

        // JavaMail was loaded for this check alone. Android's pattern recognises the same addresses, and already does
        // the three checks above — they stay because they set the trivial case aside without building a regular
        // expression.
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
     * @return false if the writing failed: the caller must not send the path of a missing file
     */
    public static boolean save(@NonNull File file, byte[] bytes) {
        OutputStream output = null;
        // the file's parent folder: removing the name from the path by text replacement also removed any other
        // occurrence of that name in the path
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
