package com.project_t48.t8.enumClass;

import androidx.annotation.Nullable;

import com.project_t48.t8.BuildConfig;

import java.util.HashMap;

public enum enumUrlBase {

    release("https://hif-beta.project-t48.com/"),
    beta("https://hif-alpha.project-t48.com/"),
    alpha("https://hif-alpha.project-t48.com/"),
    /**
     * Un serveur HiF que l'utilisateur héberge lui-même : son adresse est saisie dans les réglages
     * ({@code ModelSetting.customServer}), pas portée ici. Sa valeur est vide — ne jamais la lire pour appeler
     * un serveur : passer par {@code ServerChoice.baseUrl}.
     */
    custom("");

    private static final HashMap<Object, Object> map = new HashMap<>();

    static {
        for (enumUrlBase length : enumUrlBase.values()) {
            map.put(length.value, length);
        }
    }

    /**
     * The Value.
     */
    private final String value;

    /**
     * Instantiates a new Enum length.
     *
     * @param i the
     */
    enumUrlBase(String i) {
        this.value = i;
    }

    /**
     * Le serveur d'une installation qui n'a rien choisi : {@code release} pour l'application publiée,
     * {@code alpha} pour une version de débogage (voir {@code DEFAULT_SERVER} dans {@code app/build.gradle}).
     * Un fichier de réglages déjà écrit garde le serveur qu'il porte : pour qu'une installation de débogage
     * déjà faite passe sur alpha, effacer ses données.
     */
    public static enumUrlBase byDefault() {
        return valueOf(BuildConfig.DEFAULT_SERVER);
    }

    /**
     * Value of enum length.
     *
     * @param pageType the page type
     * @return the enum length
     */
    @Nullable
    public static enumUrlBase valueOf(int pageType) {
        return (enumUrlBase) map.get(pageType);
    }

    /**
     * Gets value.
     *
     * @return the value
     */
    public String getValue() {
        return value;
    }
}
