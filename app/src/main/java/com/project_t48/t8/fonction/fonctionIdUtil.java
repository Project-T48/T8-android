package com.project_t48.t8.fonction;

import androidx.annotation.NonNull;

import com.projectt48.T6.enums.enumLength;

import java.security.SecureRandom;

/**
 * The type Fonction id util.
 */
public class fonctionIdUtil {
    /**
     * Ces identifiants désignent des messages, des médias et des groupes, et le serveur s'y fie : un
     * générateur prévisible (java.util.Random) permettait de deviner les suivants. Un seul exemplaire,
     * pour ne pas réamorcer le générateur à chaque appel.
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
