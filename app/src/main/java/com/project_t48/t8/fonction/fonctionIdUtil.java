package com.project_t48.t8.fonction;

import androidx.annotation.NonNull;

import com.projectt48.T6.enums.enumLength;

import java.security.SecureRandom;

/**
 * The type Fonction id util.
 */
public class fonctionIdUtil {
    /**
     * These identifiers designate messages, media and groups, and the server relies on them: a predictable generator
     * (java.util.Random) made it possible to guess the next ones. A single instance, so as not to seed the generator
     * again at each call.
     */
    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * Generate string.
     *
     * @param enumLength the enum length
     * @return the string
     */
    @NonNull
    public static String generate(@NonNull enumLength enumLength) {
        String valeur = "ABCDEFGHIJKLMNOPQRSTUVWXYZazertyuiopqsdfghjklmwxcvbn0123456789";
        int nb = 5;
        StringBuilder salt = new StringBuilder();
        while (salt.length() < enumLength.getValue()) { // length of the random string.
            if (salt.length() == nb && enumLength.getValue() > nb + 1) {
                salt.append("-");
                nb = nb + 5;
            } else {
                salt.append(valeur.charAt(RANDOM.nextInt(valeur.length())));
            }

        }
        return salt.toString();

    }

}
