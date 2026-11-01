package com.project_t48.t8.model;

import static org.junit.Assert.assertEquals;

import com.google.gson.Gson;

import org.junit.Test;

/**
 * Les numéros de version sont rangés en JSON dans un fichier de l'appareil : les noms des champs sont ceux
 * du fichier, et les rendre privés ne doit pas les changer.
 */
public class ActualVersionModuleJsonTest {

    private static final String STORED = "{\"versionNew\":4,\"versionCircle\":5,\"versionT8\":6}";

    @Test
    public void leJsonGardeLesNomsDeChampsDuFichier() {
        final modelActualVersionModule module = new modelActualVersionModule();
        module.setVersionNew(4);
        module.setVersionCircle(5);
        module.setVersionT8(6);

        assertEquals(STORED, new Gson().toJson(module));
    }

    @Test
    public void unFichierEcritAvantLeChangementSeRelit() {
        final modelActualVersionModule module = new Gson().fromJson(STORED, modelActualVersionModule.class);

        assertEquals(4, module.getVersionNew());
        assertEquals(5, module.getVersionCircle());
        assertEquals(6, module.getVersionT8());
    }

    @Test
    public void unFichierIncompletLaisseLesValeursParDefaut() {
        final modelActualVersionModule module = new Gson().fromJson("{\"versionT8\":9}", modelActualVersionModule.class);

        assertEquals(0, module.getVersionNew());
        assertEquals(0, module.getVersionCircle());
        assertEquals(9, module.getVersionT8());
    }
}
