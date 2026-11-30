package com.project_t48.t8.export;

import com.project_t48.t8.R;
import com.projectt48.T7.chat.GroupExportFormat;
import com.projectt48.T7.chat.GroupExportRequest;
import com.projectt48.T7.chat.GroupExportResult;

import org.junit.Test;

import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** What « Exporter mes groupes » decides without Android (HiF EXPORT.md §6). */
public class GroupExportChoiceTest {

    @Test
    public void everyGroupIgnoresTheTickedOnes() {
        final GroupExportRequest request = GroupExportChoice.request(true, List.of("g1"), true, false, GroupExportFormat.XML);

        assertTrue(request.allGroups());
        assertTrue(request.includeNoUserContent());
        assertFalse(request.include13CircleContent());
        assertEquals(GroupExportFormat.XML, request.format());
    }

    @Test
    public void theTickedGroupsInTheirOrder() {
        final GroupExportRequest request = GroupExportChoice.request(false, List.of("g2", "g1"), false, true, null);

        assertEquals(List.of("g2", "g1"), request.idGroups());
        assertTrue(request.include13CircleContent());
        assertEquals("JSON when no format is ticked", GroupExportFormat.JSON, request.format());
    }

    @Test
    public void nothingTickedIsNoRequest() {
        assertNull(GroupExportChoice.request(false, List.of(), true, true, GroupExportFormat.JSON));
        assertNull(GroupExportChoice.request(false, List.of(" "), true, true, GroupExportFormat.JSON));
    }

    @Test
    public void theFileIsNamedByTheDateOfThePhone() {
        assertEquals("hif-export-20261130-143005.zip",
                GroupExportChoice.fileName(1_796_049_005_000L, ZoneOffset.UTC));
        assertEquals("hif-export-20261130-153005.zip",
                GroupExportChoice.fileName(1_796_049_005_000L, ZoneId.of("Europe/Paris")));
    }

    @Test
    public void onlyAWholeZipIsKept() {
        for (GroupExportResult.Outcome outcome : GroupExportResult.Outcome.values()) {
            assertEquals(outcome.name(), outcome == GroupExportResult.Outcome.DONE,
                    GroupExportChoice.keepFile(new GroupExportResult(outcome, 10, 0, "")));
        }
    }

    @Test
    public void everyOutcomeHasItsOwnSentence() {
        final Set<Integer> sentences = new HashSet<>();
        for (GroupExportResult.Outcome outcome : GroupExportResult.Outcome.values()) {
            sentences.add(GroupExportChoice.message(outcome));
        }
        assertEquals(GroupExportResult.Outcome.values().length, sentences.size());
        assertEquals(R.string.export_done, GroupExportChoice.message(GroupExportResult.Outcome.DONE));
    }

    @Test
    public void theDelayIsInWholeMinutesAtLeastOne() {
        assertEquals(10, GroupExportChoice.minutes(new GroupExportResult(GroupExportResult.Outcome.BUSY, 0, 600, "busy")));
        assertEquals(2, GroupExportChoice.minutes(new GroupExportResult(GroupExportResult.Outcome.BUSY, 0, 61, "busy")));
        assertEquals(1, GroupExportChoice.minutes(new GroupExportResult(GroupExportResult.Outcome.BUSY, 0, 0, "busy")));
    }
}
