package com.umrefill.app.ai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.umrefill.app.data.entity.PointStatus;
import com.umrefill.app.data.entity.Report;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * FR6.3: Unit tests for {@link FaultFlagger}.
 */
public class FaultFlaggerTest {

    private static final long NOW = 1_700_000_000_000L;
    private static final long HOUR = 60L * 60L * 1000L;

    @Test
    public void constantsMatchThresholdAndWindow() {
        assertEquals(3, FaultFlagger.NEGATIVE_REPORT_THRESHOLD);
        assertEquals(24L * HOUR, FaultFlagger.WINDOW_MILLIS);
    }

    @Test
    public void emptyReportsIsNotLikelyFaulty() {
        assertFalse(FaultFlagger.isLikelyFaulty(Collections.emptyList(), NOW));
    }

    @Test
    public void twoNegativeReportsWithinWindowIsNotLikelyFaulty() {
        List<Report> reports = Arrays.asList(
                makeReport(PointStatus.BROKEN, NOW - HOUR),
                makeReport(PointStatus.EMPTY, NOW - 2 * HOUR)
        );
        assertFalse(FaultFlagger.isLikelyFaulty(reports, NOW));
    }

    @Test
    public void threeNegativeReportsWithinWindowFlagsPoint() {
        List<Report> reports = Arrays.asList(
                makeReport(PointStatus.BROKEN, NOW - HOUR),
                makeReport(PointStatus.EMPTY, NOW - 5 * HOUR),
                makeReport(PointStatus.DIRTY, NOW - 10 * HOUR)
        );
        assertTrue(FaultFlagger.isLikelyFaulty(reports, NOW));
    }

    @Test
    public void outOfServiceCountsAsNegativeReport() {
        List<Report> reports = Arrays.asList(
                makeReport(PointStatus.OUT_OF_SERVICE, NOW - HOUR),
                makeReport(PointStatus.BROKEN, NOW - 2 * HOUR),
                makeReport(PointStatus.BROKEN, NOW - 3 * HOUR)
        );
        assertTrue(FaultFlagger.isLikelyFaulty(reports, NOW));
    }

    @Test
    public void workingReportsDoNotTriggerFlag() {
        List<Report> reports = Arrays.asList(
                makeReport(PointStatus.WORKING, NOW - HOUR),
                makeReport(PointStatus.WORKING, NOW - 2 * HOUR),
                makeReport(PointStatus.WORKING, NOW - 3 * HOUR),
                makeReport(PointStatus.BROKEN, NOW - 4 * HOUR),
                makeReport(PointStatus.EMPTY, NOW - 5 * HOUR)
        );
        assertFalse(FaultFlagger.isLikelyFaulty(reports, NOW));
        assertEquals(2, FaultFlagger.countRecentNegativeReports(reports, NOW));
    }

    @Test
    public void reportOutsideWindowIsIgnored() {
        List<Report> reports = Arrays.asList(
                makeReport(PointStatus.BROKEN, NOW - HOUR),
                makeReport(PointStatus.BROKEN, NOW - 2 * HOUR),
                makeReport(PointStatus.BROKEN, NOW - FaultFlagger.WINDOW_MILLIS - 1L)
        );
        assertFalse(FaultFlagger.isLikelyFaulty(reports, NOW));
    }

    @Test
    public void reportAtExactWindowBoundaryIsIncluded() {
        List<Report> reports = Arrays.asList(
                makeReport(PointStatus.BROKEN, NOW),
                makeReport(PointStatus.DIRTY, NOW - 12 * HOUR),
                makeReport(PointStatus.EMPTY, NOW - FaultFlagger.WINDOW_MILLIS)
        );
        assertTrue(FaultFlagger.isLikelyFaulty(reports, NOW));
    }

    @Test
    public void nullEntriesAndFutureTimestampsAreIgnored() {
        List<Report> reports = new ArrayList<>();
        reports.add(null);
        reports.add(makeReport(PointStatus.BROKEN, NOW + 1000L));
        reports.add(makeReport(PointStatus.BROKEN, NOW - HOUR));
        reports.add(makeReport(PointStatus.BROKEN, NOW - 2 * HOUR));
        assertFalse(FaultFlagger.isLikelyFaulty(reports, NOW));
    }

    private static Report makeReport(String status, long createdAt) {
        Report r = new Report();
        r.pointId = 1L;
        r.status = status;
        r.createdAt = createdAt;
        return r;
    }
}
