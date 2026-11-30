package com.umrefill.app.ai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.umrefill.app.data.entity.PointStatus;

import org.junit.Test;

/**
 * Unit tests for FR6.2 English and Bahasa Melayu keyword classification in ReportClassifier.
 */
public class ReportClassifierTest {

    @Test
    public void suggestStatus_returnsNullForNullOrBlankNotes() {
        assertNull(ReportClassifier.suggestStatus(null));
        assertNull(ReportClassifier.suggestStatus(""));
        assertNull(ReportClassifier.suggestStatus("   "));
        assertNull(ReportClassifier.suggestStatus("Near the main staircase"));
    }

    @Test
    public void suggestStatus_detectsBrokenInEnglishAndBm() {
        assertEquals(PointStatus.BROKEN, ReportClassifier.suggestStatus("Pipe is leaking badly"));
        assertEquals(PointStatus.BROKEN, ReportClassifier.suggestStatus("Paip bocor di sebelah tandas"));
        assertEquals(PointStatus.BROKEN, ReportClassifier.suggestStatus("Dispenser is broken and jammed"));
        assertEquals(PointStatus.BROKEN, ReportClassifier.suggestStatus("Mesin rosak, tekanan rendah"));
    }

    @Test
    public void suggestStatus_detectsNegatedWorkingAsBroken() {
        assertEquals(PointStatus.BROKEN, ReportClassifier.suggestStatus("Tap is not working today"));
        assertEquals(PointStatus.BROKEN, ReportClassifier.suggestStatus("Penapis air tidak berfungsi"));
        assertEquals(PointStatus.BROKEN, ReportClassifier.suggestStatus("Tak boleh guna sekarang"));
    }

    @Test
    public void suggestStatus_detectsEmptyInEnglishAndBm() {
        assertEquals(PointStatus.EMPTY, ReportClassifier.suggestStatus("No water comes out"));
        assertEquals(PointStatus.EMPTY, ReportClassifier.suggestStatus("Tank is empty"));
        assertEquals(PointStatus.EMPTY, ReportClassifier.suggestStatus("Tangki kosong, tiada air"));
        assertEquals(PointStatus.EMPTY, ReportClassifier.suggestStatus("Takde air sudah habis"));
    }

    @Test
    public void suggestStatus_detectsDirtyInEnglishAndBm() {
        assertEquals(PointStatus.DIRTY, ReportClassifier.suggestStatus("Water looks dirty and cloudy"));
        assertEquals(PointStatus.DIRTY, ReportClassifier.suggestStatus("Air kotor dan berbau"));
        assertEquals(PointStatus.DIRTY, ReportClassifier.suggestStatus("Nozzle has rust and weird taste"));
        assertEquals(PointStatus.DIRTY, ReportClassifier.suggestStatus("Berlumut dan berkarat"));
    }

    @Test
    public void suggestStatus_detectsWorkingInEnglishAndBm() {
        assertEquals(PointStatus.WORKING, ReportClassifier.suggestStatus("Working fine now"));
        assertEquals(PointStatus.WORKING, ReportClassifier.suggestStatus("Already fixed, cold water ok"));
        assertEquals(PointStatus.WORKING, ReportClassifier.suggestStatus("Berfungsi dengan elok"));
    }

    @Test
    public void suggestStatus_respectsWordBoundaries() {
        assertNull(ReportClassifier.suggestStatus("Outside the lecturer office"));
        assertNull(ReportClassifier.suggestStatus("Left my book next to the cooler"));
    }
}