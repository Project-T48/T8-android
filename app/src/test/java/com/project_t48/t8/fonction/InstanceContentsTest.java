package com.project_t48.t8.fonction;

import com.projectt48.T6.enums.enumGroupContent;

import org.junit.Test;

import java.util.EnumSet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** What the HiF switched off for everyone (HiF beta-32), as T8 keeps it between two starts. */
public class InstanceContentsTest {

    @Test
    public void theKeptListIsReadBack() {
        assertEquals(EnumSet.of(enumGroupContent.location, enumGroupContent.event),
                InstanceContents.parse(enumGroupContent.join(EnumSet.of(enumGroupContent.event, enumGroupContent.location))));
    }

    @Test
    public void nothingKnownMeansEverythingOffered() {
        assertTrue(InstanceContents.parse(null).isEmpty());
        assertTrue(InstanceContents.parse("").isEmpty());
    }

    @Test
    public void aKindOfANewerHiFIsSkipped() {
        assertEquals(EnumSet.of(enumGroupContent.image), InstanceContents.parse("image,hologram"));
    }
}
