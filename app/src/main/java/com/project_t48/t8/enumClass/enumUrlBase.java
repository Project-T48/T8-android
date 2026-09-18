package com.project_t48.t8.enumClass;

import androidx.annotation.Nullable;

import java.util.HashMap;

public enum enumUrlBase {

    release("https://hif-beta.project-t48.com/"),
    beta("https://hif-alpha.project-t48.com/"),
    alpha("https://hif-alpha.project-t48.com/");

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
