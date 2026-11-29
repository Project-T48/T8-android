package com.project_t48.t8.instances;

import com.project_t48.t8.alerts.AlertText;
import com.projectt48.T7.herald.HeraldAlert;
import com.projectt48.T6.enums.enumAlertType;
import com.projectt48.T6.model.modelAlert;

import org.junit.Test;


import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/** An alert of a favourite (its stream itself is T7's since phase 4: TempleRegistryTest, ShrineStateTest). */
public class InstanceStreamsTest {

    @Test
    public void anAlertOfAnInstanceIsKeyedAndTitledByItsServer() {
        final modelAlert alert = new modelAlert(enumAlertType.maintenance, "a1", 1_800_000_000_000L, "{}", null);
        final HeraldAlert filed = HeraldAlert.of(alert, "https://B.exemple.org:443/");
        assertEquals("https://b.exemple.org|a1", filed.id());
        assertEquals("https://b.exemple.org", filed.server());
        assertEquals("a1", HeraldAlert.of(alert, null).id());
        assertNull(HeraldAlert.of(alert, null).server());
        assertEquals("b.exemple.org · Maintenance", InstanceNotice.title("https://b.exemple.org", new AlertText.Line("Maintenance", "")));
    }
}
