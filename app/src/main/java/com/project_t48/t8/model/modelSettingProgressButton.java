package com.project_t48.t8.model;

import com.project_t48.t8.enumClass.enumButtonGravity;

import org.jetbrains.annotations.Nullable;

public final class modelSettingProgressButton {

    @androidx.annotation.Nullable
    private Integer progressRadiusRes;
    private int progressRadiusPx = enumButtonGravity.DEFAULT.getValue();
    @androidx.annotation.Nullable
    private Integer progressStrokeRes;
    private int progressStrokePx = enumButtonGravity.DEFAULT.getValue();
    @androidx.annotation.Nullable
    private Integer progressColor;
    @androidx.annotation.Nullable
    private Integer progressColorRes;
    @androidx.annotation.Nullable
    private int[] progressColors;

    @Nullable
    public Integer getProgressRadiusRes() {
        return this.progressRadiusRes;
    }

    public void setProgressRadiusRes(@Nullable Integer n) {
        this.progressRadiusRes = n;
    }

    public int getProgressRadiusPx() {
        return this.progressRadiusPx;
    }

    public void setProgressRadiusPx(int n) {
        this.progressRadiusPx = n;
    }

    @Nullable
    public Integer getProgressStrokeRes() {
        return this.progressStrokeRes;
    }

    public void setProgressStrokeRes(@Nullable Integer n) {
        this.progressStrokeRes = n;
    }

    public int getProgressStrokePx() {
        return this.progressStrokePx;
    }

    public void setProgressStrokePx(int n) {
        this.progressStrokePx = n;
    }

    @Nullable
    public Integer getProgressColor() {
        return this.progressColor;
    }

    public void setProgressColor(@Nullable Integer n) {
        this.progressColor = n;
    }

    @Nullable
    public Integer getProgressColorRes() {
        return this.progressColorRes;
    }

    public void setProgressColorRes(@Nullable Integer n) {
        this.progressColorRes = n;
    }

    @Nullable
    public int[] getProgressColors() {
        return this.progressColors;
    }

    public void setProgressColors(@Nullable int[] arrn) {
        this.progressColors = arrn;
    }
}
