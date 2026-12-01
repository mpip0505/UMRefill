package com.umrefill.app.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.umrefill.app.data.entity.PointStatus;
import com.umrefill.app.data.entity.PointType;
import com.umrefill.app.data.entity.RefillPoint;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PointFilterTest {

    private final List<RefillPoint> samplePoints = new ArrayList<>();

    @Before
    public void setUp() {
        samplePoints.clear();
        samplePoints.add(new RefillPoint(1, 1, "Cooler A", PointType.COLD, PointStatus.WORKING,
                0.5f, 0.5f, "Near lifts", 1000L, "QR1", true));
        samplePoints.add(new RefillPoint(2, 1, "Tap B", PointType.NORMAL, PointStatus.BROKEN,
                0.6f, 0.6f, "Near cafe", 1000L, "QR2", true));
        samplePoints.add(new RefillPoint(3, 1, "Dispenser C", PointType.FILTERED, PointStatus.WORKING,
                0.3f, 0.4f, "Outside lab", 1000L, "QR3", false));
        samplePoints.add(new RefillPoint(4, 1, "Cooler D", PointType.COLD, PointStatus.EMPTY,
                0.8f, 0.2f, "East hall", 1000L, "QR4", false));
        samplePoints.add(new RefillPoint(5, 1, "Dispenser E", PointType.FILTERED, PointStatus.DIRTY,
                0.2f, 0.7f, "West stairs", 1000L, "QR5", false));
        samplePoints.add(new RefillPoint(6, 1, "Tap F", PointType.NORMAL, PointStatus.OUT_OF_SERVICE,
                0.1f, 0.1f, "Foyer", 1000L, "QR6", true));
    }

    @Test
    public void apply_nullOrEmptyInput_returnsEmptyList() {
        assertTrue(PointFilter.apply(null, false, null).isEmpty());
        assertTrue(PointFilter.apply(Collections.emptyList(), true, "COLD").isEmpty());
    }

    @Test
    public void apply_noFilters_returnsAllPoints() {
        List<RefillPoint> result = PointFilter.apply(samplePoints, false, null);
        assertEquals(6, result.size());

        List<RefillPoint> resultAll = PointFilter.apply(samplePoints, false, "ALL");
        assertEquals(6, resultAll.size());
    }

    @Test
    public void apply_workingOnlyFilter_returnsOnlyWorkingPoints() {
        List<RefillPoint> result = PointFilter.apply(samplePoints, true, null);
        assertEquals(2, result.size());
        for (RefillPoint p : result) {
            assertEquals(PointStatus.WORKING, p.status);
        }
    }

    @Test
    public void apply_typeFilter_returnsOnlyMatchingTypePoints() {
        List<RefillPoint> coldPoints = PointFilter.apply(samplePoints, false, PointType.COLD);
        assertEquals(2, coldPoints.size());
        for (RefillPoint p : coldPoints) {
            assertEquals(PointType.COLD, p.type);
        }

        List<RefillPoint> filteredPoints = PointFilter.apply(samplePoints, false, PointType.FILTERED);
        assertEquals(2, filteredPoints.size());
        for (RefillPoint p : filteredPoints) {
            assertEquals(PointType.FILTERED, p.type);
        }
    }

    @Test
    public void apply_combinedFilters_returnsMatchingWorkingAndTypePoints() {
        List<RefillPoint> workingCold = PointFilter.apply(samplePoints, true, PointType.COLD);
        assertEquals(1, workingCold.size());
        assertEquals("Cooler A", workingCold.get(0).name);

        List<RefillPoint> workingFiltered = PointFilter.apply(samplePoints, true, PointType.FILTERED);
        assertEquals(1, workingFiltered.size());
        assertEquals("Dispenser C", workingFiltered.get(0).name);
    }

    @Test
    public void apply_noMatches_returnsEmptyList() {
        List<RefillPoint> result = PointFilter.apply(samplePoints, true, PointType.NORMAL);
        assertTrue(result.isEmpty());
    }
}
