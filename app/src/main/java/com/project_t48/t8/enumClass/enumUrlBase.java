package com.project_t48.t8.enumClass;

import androidx.annotation.Nullable;

import com.project_t48.t8.BuildConfig;

import java.util.HashMap;

public enum enumUrlBase {

    release("https://hif-beta.project-t48.com/"),
    beta("https://hif-alpha.project-t48.com/"),
    alpha("https://hif-alpha.project-t48.com/"),
    /**
     * A HiF server that the user hosts themselves: its address is entered in the settings ({@code
     * ModelSetting.customServer}), not carried here. Its value is empty — never read it to call a server: go through
     * {@code ServerChoice.baseUrl}.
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
     * The server of an installation that has chosen nothing: {@code release} for the published application, {@code
     * alpha} for a debug version (see {@code DEFAULT_SERVER} in {@code app/build.gradle}). A settings file already
     * written keeps the server it carries: for an existing debug installation to move to alpha, erase its data.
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
