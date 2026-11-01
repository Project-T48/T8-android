package com.project_t48.t8.model;

/**
 * Les numéros de version des modules que l'application a chargés : les nouveautés, les cercles, et l'application
 * elle-même. Rangé en JSON par {@code fonctionUserPreferences} : les noms des champs sont ceux du fichier, ils
 * ne changent pas.
 */
public class modelActualVersionModule {
    private int versionNew = 0, versionCircle = 0, versionT8 = 0;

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
