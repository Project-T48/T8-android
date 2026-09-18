package com.project_t48.t8.fonction;

import androidx.annotation.NonNull;

import com.projectt48.T6.enums.enumLength;

import java.util.Random;

/**
 * The type Fonction id util.
 */
public class fonctionIdUtil {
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
        Random rnd = new Random();
        while (salt.length() < enumLength.getValue()) { // length of the random string.
            if (salt.length() == nb && enumLength.getValue() > nb + 1) {
                salt.append("-");
                nb = nb + 5;
            } else {
                salt.append(valeur.charAt((int) (rnd.nextFloat() * valeur.length())));
            }

        }
        return salt.toString();

    }

}
