package com.project_t48.t8.enumClass;

import androidx.annotation.Nullable;

import java.util.HashMap;

public enum enumButtonGravity {

    DEFAULT(-1),
    GRAVITY_CENTER(2),
    GRAVITY_TEXT_END(1),
    GRAVITY_TEXT_START(0);

    private static final HashMap<Object, Object> map = new HashMap<>();

    static {
        for (enumButtonGravity length : enumButtonGravity.values()) {
            map.put(length.value, length);
        }
    }

    /**
     * The Value.
     */
    private final int value;

    /**
     * Instantiates a new Enum length.
     *
     * @param i the
     */
    enumButtonGravity(int i) {
        this.value = i;
    }

    /**
     * Value of enum length.
     *
     * @param pageType the page type
     * @return the enum length
     */
    @Nullable
    public static enumButtonGravity valueOf(int pageType) {
        return (enumButtonGravity) map.get(pageType);
    }

    /**
     * Gets value.
     *
     * @return the value
     */
    public int getValue() {
        return value;
    }

}

