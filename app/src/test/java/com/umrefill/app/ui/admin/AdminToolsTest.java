package com.umrefill.app.ui.admin;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.umrefill.app.ai.UrgencyModel;
import com.umrefill.app.data.entity.PointStatus;
import com.umrefill.app.data.entity.PointType;
import com.umrefill.app.data.entity.RefillPoint;
import com.umrefill.app.data.entity.Report;
import com.umrefill.app.data.fake.FakeRefillPointRepository;
import com.umrefill.app.data.fake.FakeReportRepository;
import com.umrefill.app.data.repo.RefillPointRepository;
import com.umrefill.app.data.repo.ReportRepository;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

/**
 * FR4.3, FR5.3, FR6.3: Unit tests for Admin tools (queue sorting, CSV export, coordinate parsing,
 * resolving reports, and managing refill points).
 */
public class AdminToolsTest {

    @Test
    public void queueSortsLikelyFaultyFirstThenNewestFirst() {
        Report rOldFlagged = makeReport(1, 1000L);
        Report rNewFlagged = makeReport(2, 5000L);
        Report rNewestNormal = makeReport(3, 9000L);
        Report rOlderNormal = makeReport(4, 2000L);

        List<ReportQueueActivity.QueueItem> items = Arrays.asList(
                new ReportQueueActivity.QueueItem(rOlderNormal, "Normal Old", "FSKTM", false, null),
                new ReportQueueActivity.QueueItem(rOldFlagged, "Flagged Old", "FSKTM", true, null),
                new ReportQueueActivity.QueueItem(rNewestNormal, "Normal New", "FSKTM", false, null),
                new ReportQueueActivity.QueueItem(rNewFlagged, "Flagged New", "FSKTM", true, null)
        );

        ReportQueueActivity.sortQueueItems(items);

        assertEquals(2, items.get(0).report.reportId);
        assertEquals(1, items.get(1).report.reportId);
        assertEquals(3, items.get(2).report.reportId);
        assertEquals(4, items.get(3).report.reportId);
    }

    @Test
    public void queuePutsUrgentNotesAboveLikelyFaultyAndLowLast() {
        List<ReportQueueActivity.QueueItem> items = Arrays.asList(
                rated(1, 9000L, false, UrgencyModel.Level.LOW),
                rated(2, 8000L, false, null),
                rated(3, 7000L, false, UrgencyModel.Level.HIGH),
                rated(4, 6000L, true, UrgencyModel.Level.LOW),
                rated(5, 1000L, false, UrgencyModel.Level.URGENT));

        ReportQueueActivity.sortQueueItems(items);

        for (int i = 0; i < 5; i++) {
            assertEquals(5 - i, items.get(i).report.reportId);
        }
    }

    private static ReportQueueActivity.QueueItem rated(
            long id, long createdAt, boolean likelyFaulty, UrgencyModel.Level level) {
        return new ReportQueueActivity.QueueItem(makeReport(id, createdAt), "Point", "FSKTM", likelyFaulty,
                level == null ? null : new UrgencyModel.Result(level, 0.9f, Arrays.asList("word")));
    }

    @Test
    public void csvEscapesSpecialCharactersForExcel() {
        assertEquals("", CsvExporter.escapeCsv(null));
        assertEquals("plain", CsvExporter.escapeCsv("plain"));
        assertEquals("\"Tap, Level 1\"", CsvExporter.escapeCsv("Tap, Level 1"));
        assertEquals("\"Say \"\"broken\"\"\"", CsvExporter.escapeCsv("Say \"broken\""));
        assertEquals("\"Line1\nLine2\"", CsvExporter.escapeCsv("Line1\nLine2"));
    }

    @Test
    public void csvExportIncludesHeaderAndPointsWithFaults() {
        RefillPointRepository pointRepo = new FakeRefillPointRepository();
        ReportRepository reportRepo = new FakeReportRepository(pointRepo);

        RefillPoint testPoint = new RefillPoint();
        testPoint.floorId = 1L;
        testPoint.name = "CSV Test Station";
        testPoint.type = PointType.FILTERED;
        testPoint.status = PointStatus.BROKEN;
        testPoint.xPct = 0.25f;
        testPoint.yPct = 0.75f;
        testPoint.locationNote = "Near main entrance";
        testPoint.accessible = true;
        long pointId = pointRepo.addPoint(testPoint);

        Report fault = new Report();
        fault.pointId = pointId;
        fault.userId = 2L;
        fault.status = PointStatus.BROKEN;
        fault.note = "CSV fault check";
        long reportId = reportRepo.submit(fault);

        try {
            String csv = CsvExporter.buildPointsAndFaultsCsv(
                    pointRepo, reportRepo, System.currentTimeMillis());
            String[] lines = csv.split("\r\n");

            assertTrue(lines.length > 2);
            assertTrue(lines[0].startsWith("Point ID,Faculty,Floor,Name,Type,Status,"));
            assertTrue(lines[0].contains("Open Fault Count,Likely Faulty,Open Fault Details"));
            assertTrue(csv.contains("CSV Test Station"));
            assertTrue(csv.contains("CSV fault check"));
        } finally {
            reportRepo.resolve(reportId, 1L, PointStatus.WORKING);
            pointRepo.deletePoint(pointId);
        }
    }

    @Test
    public void parseCoordinateValidatesNormalizedRange() {
        assertEquals(0.0f, ManagePointsActivity.parseCoordinate("0.0"), 0.0001f);
        assertEquals(0.55f, ManagePointsActivity.parseCoordinate(" 0.55 "), 0.0001f);
        assertEquals(1.0f, ManagePointsActivity.parseCoordinate("1.0"), 0.0001f);

        assertNull(ManagePointsActivity.parseCoordinate(null));
        assertNull(ManagePointsActivity.parseCoordinate(""));
        assertNull(ManagePointsActivity.parseCoordinate("-0.01"));
        assertNull(ManagePointsActivity.parseCoordinate("1.01"));
        assertNull(ManagePointsActivity.parseCoordinate("abc"));
        assertNull(ManagePointsActivity.parseCoordinate("NaN"));
    }

    @Test
    public void resolvingReportUpdatesPointAndRemovesFromOpenQueue() {
        RefillPointRepository pointRepo = new FakeRefillPointRepository();
        ReportRepository reportRepo = new FakeReportRepository(pointRepo);

        Report report = new Report();
        report.pointId = 101L;
        report.userId = 2L;
        report.status = PointStatus.BROKEN;
        report.note = "Test fault";
        long reportId = reportRepo.submit(report);

        assertTrue(containsReport(reportRepo.getOpenReports(), reportId));

        reportRepo.resolve(reportId, 1L, PointStatus.OUT_OF_SERVICE);

        assertFalse(containsReport(reportRepo.getOpenReports(), reportId));
        RefillPoint updated = pointRepo.getPoint(101L);
        assertNotNull(updated);
        assertEquals(PointStatus.OUT_OF_SERVICE, updated.status);

        // Restore point 1 status for other tests
        pointRepo.updateStatus(101L, PointStatus.WORKING, System.currentTimeMillis());
    }

    @Test
    public void addUpdateAndDeletePointReflectOnFloorImmediately() {
        RefillPointRepository pointRepo = new FakeRefillPointRepository();

        RefillPoint p = new RefillPoint();
        p.floorId = 1L;
        p.name = "Admin Added Cooler";
        p.type = PointType.COLD;
        p.status = PointStatus.WORKING;
        p.xPct = 0.42f;
        p.yPct = 0.64f;
        p.locationNote = "Near main stairs";
        p.accessible = true;

        long id = pointRepo.addPoint(p);
        assertNotNull(pointRepo.getPoint(id));
        assertTrue(containsPoint(pointRepo.getPoints(1L), id));

        p.name = "Admin Edited Cooler";
        p.status = PointStatus.OUT_OF_SERVICE;
        pointRepo.updatePoint(p);

        RefillPoint fetched = pointRepo.getPoint(id);
        assertNotNull(fetched);
        assertEquals("Admin Edited Cooler", fetched.name);
        assertEquals(PointStatus.OUT_OF_SERVICE, fetched.status);

        pointRepo.deletePoint(id);
        assertNull(pointRepo.getPoint(id));
        assertFalse(containsPoint(pointRepo.getPoints(1L), id));
    }

    private static Report makeReport(long id, long createdAt) {
        Report r = new Report();
        r.reportId = id;
        r.pointId = id;
        r.status = PointStatus.BROKEN;
        r.createdAt = createdAt;
        return r;
    }

    private static boolean containsReport(List<Report> reports, long reportId) {
        for (Report r : reports) {
            if (r.reportId == reportId) return true;
        }
        return false;
    }

    private static boolean containsPoint(List<RefillPoint> points, long pointId) {
        for (RefillPoint p : points) {
            if (p.pointId == pointId) return true;
        }
        return false;
    }
}
