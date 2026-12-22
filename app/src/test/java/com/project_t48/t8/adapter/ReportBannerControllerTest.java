package com.project_t48.t8.adapter;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * When the « groupes signalés masqués » banner appears, and when the reader's setting has changed.
 */
public class ReportBannerControllerTest {

    @Test
    public void leBandeauParaitQuandDesGroupesSignalesSontMasques() {
        assertTrue(ReportBannerController.isShown(1, false));
        assertTrue(ReportBannerController.isShown(12, false));
    }

    @Test
    public void sansGroupeSignaleLeBandeauResteCache() {
        assertFalse(ReportBannerController.isShown(0, false));
    }

    @Test
    public void unLecteurQuiAccepteLesContenusSignalesNeVoitPasLeBandeau() {
        assertFalse(ReportBannerController.isShown(3, true));
        assertFalse(ReportBannerController.isShown(0, true));
    }

    @Test
    public void leReglageEstLuAvecLeControleur() {
        final boolean[] setting = {true};
        final ReportBannerController controller = new ReportBannerController(() -> setting[0]);

        assertTrue(controller.isReadAllowed());
    }

    @Test
    public void unReglageInchangeNeDemandePasDeRedessiner() {
        final boolean[] setting = {false};
        final ReportBannerController controller = new ReportBannerController(() -> setting[0]);

        assertFalse(controller.refreshSetting());
        assertFalse(controller.isReadAllowed());
    }

    @Test
    public void unReglageChangeDemandeDeRedessinerUneSeuleFois() {
        final boolean[] setting = {false};
        final ReportBannerController controller = new ReportBannerController(() -> setting[0]);

        setting[0] = true;
        assertTrue(controller.refreshSetting());
        assertTrue(controller.isReadAllowed());
        // read again without any other change: nothing left to redraw
        assertFalse(controller.refreshSetting());

        setting[0] = false;
        assertTrue(controller.refreshSetting());
        assertEquals(false, controller.isReadAllowed());
    }
}
