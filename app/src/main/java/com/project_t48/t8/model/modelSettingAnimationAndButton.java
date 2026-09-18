/*
 * Decompiled with CFR 0.150.
 *
 * Could not load the following classes:
 *  android.content.res.ColorStateList
 *  androidx.annotation.ColorInt
 *  androidx.annotation.ColorRes
 *  kotlin.Metadata
 *  org.jetbrains.annotations.Nullable
 */
package com.project_t48.t8.model;

import android.content.res.ColorStateList;

import androidx.annotation.ColorInt;
import androidx.annotation.ColorRes;

import org.jetbrains.annotations.Nullable;

public final class modelSettingAnimationAndButton {
    private boolean useCurrentTextColor = true;
    @ColorInt
    private int textColor;
    @Nullable
    private ColorStateList textColorList;
    @ColorRes
    @Nullable
    private Integer textColorRes;
    private long fadeInMills = 150L;
    private long fadeOutMills = 150L;

    public boolean getUseCurrentTextColor() {
        return this.useCurrentTextColor;
    }

    public void setUseCurrentTextColor(boolean bl) {
        this.useCurrentTextColor = bl;
    }

    public int getTextColor() {
        return this.textColor;
    }

    public void setTextColor(int n) {
        this.textColor = n;
    }

    @Nullable
    public ColorStateList getTextColorList() {
        return this.textColorList;
    }

    public void setTextColorList(@Nullable ColorStateList colorStateList) {
        this.textColorList = colorStateList;
    }

    @Nullable
    public Integer getTextColorRes() {
        return this.textColorRes;
    }

    public void setTextColorRes(@Nullable Integer n) {
        this.textColorRes = n;
    }

    public long getFadeInMills() {
        return this.fadeInMills;
    }

    public void setFadeInMills(long l) {
        this.fadeInMills = l;
    }

    public long getFadeOutMills() {
        return this.fadeOutMills;
    }

    public void setFadeOutMills(long l) {
        this.fadeOutMills = l;
    }
}
