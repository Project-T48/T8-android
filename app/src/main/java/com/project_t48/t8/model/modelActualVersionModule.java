package com.project_t48.t8.model;

import java.io.Serializable;

public class modelActualVersionModule implements Serializable {
    int versionNew = 0, versionCircle = 0, versionT8 = 0;

    public int getVersionNew() {
        return versionNew;
    }

    public void setVersionNew(int versionNew) {
        this.versionNew = versionNew;
    }

    public int getVersionCircle() {
        return versionCircle;
    }

    public void setVersionCircle(int versionCircle) {
        this.versionCircle = versionCircle;
    }

    public int getVersionT8() {
        return versionT8;
    }

    public void setVersionT8(int versionT8) {
        this.versionT8 = versionT8;
    }
}
