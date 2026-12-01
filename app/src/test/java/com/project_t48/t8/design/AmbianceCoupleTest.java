package com.project_t48.t8.design;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import com.project_t48.t8.enumClass.enumSetting;
import com.project_t48.t8.model.ModelSetting;
import com.project_t48.t8.settings.SettingChange;

import org.junit.Test;

/**
 * The couple of the ambiance (part 6, owner 2026-12-01): one colour per mode, the T9 default as 0, the one colour of
 * before read until the couple is saved once.
 */
public class AmbianceCoupleTest {

    private static final int COBALT = 0xFF2563EB;
    private static final int TURQUOISE = 0xFF1ABC9C;
    private static final int AMBER = 0xFFF2A541;
    private static final int VIOLET = 0xFF7B6CF0;

    @Test
    public void sansChoixChaqueModePrendLeDefautDeT9() {
        assertEquals(COBALT, AmbianceCouple.resolve(null, 0, COBALT));
        assertEquals(TURQUOISE, AmbianceCouple.resolve(null, 0, TURQUOISE));
    }

    @Test
    public void laCouleurDAvantVautPourLesDeuxModesTantQueLeCoupleNEstPasEnregistre() {
        assertEquals(AMBER, AmbianceCouple.resolve(null, AMBER, COBALT));
        assertEquals(AMBER, AmbianceCouple.resolve(null, AMBER, TURQUOISE));
    }

    @Test
    public void leCoupleEnregistreLEmporteEtZeroEstLeDefautChoisi() {
        assertEquals(VIOLET, AmbianceCouple.resolve(VIOLET, AMBER, COBALT));
        // the T9 default chosen for this mode, even with a colour of before
        assertEquals(TURQUOISE, AmbianceCouple.resolve(0, AMBER, TURQUOISE));
    }

    @Test
    public void leDefautSeGardeEnZero() {
        assertEquals(0, AmbianceCouple.kept(COBALT, COBALT));
        assertEquals(AMBER, AmbianceCouple.kept(AMBER, COBALT));
    }

    @Test
    public void leCoupleEstAbsentDuFichierTantQuIlNEstPasEnregistre() {
        final ModelSetting setting = new ModelSetting();
        assertNull(setting.getAmbianceLight());
        assertNull(setting.getAmbianceDark());
        assertFalse(new Gson().toJson(setting).contains("ambiance"));

        assertFalse(SettingChange.apply(setting, enumSetting.ambianceDark, VIOLET));
        assertFalse(SettingChange.apply(setting, enumSetting.ambianceLight, 0));
        assertEquals(Integer.valueOf(VIOLET), setting.getAmbianceDark());
        assertEquals(Integer.valueOf(0), setting.getAmbianceLight());
        final String json = new Gson().toJson(setting);
        assertTrue(json, json.contains("\"ambianceDark\":" + VIOLET) && json.contains("\"ambianceLight\":0"));
        assertEquals(Integer.valueOf(VIOLET), new Gson().fromJson(json, ModelSetting.class).getAmbianceDark());
    }
}
