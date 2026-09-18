/*
 * Decompiled with CFR 0.150.
 *
 * Could not load the following classes:
 *  androidx.annotation.DimenRes
 *  androidx.annotation.StringRes
 *  com.example.myapplication.enumButtonGravity
 *  kotlin.Metadata
 *  org.jetbrains.annotations.Nullable
 */
package com.project_t48.t8.model;

import androidx.annotation.DimenRes;
import androidx.annotation.StringRes;

import com.project_t48.t8.enumClass.enumButtonGravity;

import org.jetbrains.annotations.Nullable;

public class modelSettingButtonDrawable {
    @StringRes
    private int buttonTextRes = 0;
    @Nullable
    private String buttonText;
    private enumButtonGravity gravity = enumButtonGravity.GRAVITY_TEXT_END;
    @DimenRes
    private int textMarginRes = 0;
    private int textMarginPx = enumButtonGravity.GRAVITY_TEXT_START.getValue();

    public int getButtonTextRes() {
        return buttonTextRes;
    }

    public void setButtonTextRes(int buttonTextRes) {
        this.buttonTextRes = buttonTextRes;
    }

    @Nullable
    public String getButtonText() {
        return buttonText;
    }

    public void setButtonText(@Nullable String buttonText) {
        this.buttonText = buttonText;
    }

    public enumButtonGravity getGravity() {
        return gravity;
    }

    public void setGravity(enumButtonGravity gravity) {
        this.gravity = gravity;
    }

    public int getTextMarginRes() {
        return textMarginRes;
    }

    public void setTextMarginRes(int textMarginRes) {
        this.textMarginRes = textMarginRes;
    }

    public int getTextMarginPx() {
        return textMarginPx;
    }

    public void setTextMarginPx(int textMarginPx) {
        this.textMarginPx = textMarginPx;
    }
}
