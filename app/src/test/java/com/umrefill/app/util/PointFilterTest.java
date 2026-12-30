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

    private List<RefillPoint> samplePoints;

    @Before
    public void setUp() {
        samplePoints = new ArrayList<>();
        // ID 1: COLD, WORKING, Accessible
        samplePoints.add(new RefillPoint(1, 1, "Cooler A", PointType.COLD, PointStatus.WORKING,
                0.1f, 0.2f, "Lobby", System.currentTimeMillis(), "QR1", true));
        // ID 2: COLD, BROKEN, Not Accessible
        samplePoints.add(new RefillPoint(2, 1, "Cooler B", PointType.COLD, PointStatus.BROKEN,
                0.3f, 0.4f, "Hallway", System.currentTimeMillis(), "QR2", false));
        // ID 3: FILTERED, WORKING, Not Accessible
        samplePoints.add(new RefillPoint(3, 1, "Filtered C", PointType.FILTERED, PointStatus.WORKING,
                0.5f, 0.6f, "Cafeteria", System.currentTimeMillis(), "QR3", false));
        // ID 4: NORMAL, DIRTY, Accessible
        samplePoints.add(new RefillPoint(4, 1, "Tap D", PointType.NORMAL, PointStatus.DIRTY,
                0.7f, 0.8f, "Restroom", System.currentTimeMillis(), "QR4", true));
        // ID 5: FILTERED, EMPTY, Accessible
        samplePoints.add(new RefillPoint(5, 1, "Filtered E", PointType.FILTERED, PointStatus.EMPTY,
                0.9f, 0.9f, "Office", System.currentTimeMillis(), "QR5", true));
    }

    @Test
    public void testNullOrEmptyList() {
        assertTrue(PointFilter.apply(null, false, null).isEmpty());
        assertTrue(PointFilter.apply(Collections.emptyList(), true, PointType.COLD).isEmpty());
    }

    @Test
    public void testNoFilterAndAllReturnsAll() {
        List<RefillPoint> filteredNull = PointFilter.apply(samplePoints, false, null);
        assertEquals(5, filteredNull.size());

        List<RefillPoint> filteredEmpty = PointFilter.apply(samplePoints, false, "");
        assertEquals(5, filteredEmpty.size());

        List<RefillPoint> filteredAll = PointFilter.apply(samplePoints, false, "ALL");
        assertEquals(5, filteredAll.size());

        List<RefillPoint> filteredAllLowerCase = PointFilter.apply(samplePoints, false, "all");
        assertEquals(5, filteredAllLowerCase.size());
    }

    @Test
    public void testWorkingOnlyFilter() {
        List<RefillPoint> filtered = PointFilter.apply(samplePoints, true, null);
        assertEquals(2, filtered.size());
        for (RefillPoint p : filtered) {
            assertEquals(PointStatus.WORKING, p.status);
        }
    }

    @Test
    public void testTypeMatchIgnoringCase() {
        List<RefillPoint> coldUpper = PointFilter.apply(samplePoints, false, "COLD");
        assertEquals(2, coldUpper.size());

        List<RefillPoint> coldLower = PointFilter.apply(samplePoints, false, "cold");
        assertEquals(2, coldLower.size());

        List<RefillPoint> coldMixed = PointFilter.apply(samplePoints, false, "  Cold ");
        assertEquals(2, coldMixed.size());

        for (RefillPoint p : coldUpper) {
            assertEquals(PointType.COLD, p.type);
        }
    }

    @Test
    public void testCombinedWorkingAndTypeFilter() {
        List<RefillPoint> filtered = PointFilter.apply(samplePoints, true, "COLD");
        assertEquals(1, filtered.size());
        assertEquals(1, filtered.get(0).pointId);
        assertEquals(PointStatus.WORKING, filtered.get(0).status);
        assertEquals(PointType.COLD, filtered.get(0).type);
    }

    @Test
    public void testAccessibleOnlyFilter() {
        List<RefillPoint> accessible = PointFilter.apply(samplePoints, false, null, true);
        assertEquals(3, accessible.size());
        for (RefillPoint p : accessible) {
            assertTrue(p.accessible);
        }

        List<RefillPoint> accessibleWorkingCold = PointFilter.apply(samplePoints, true, "cold", true);
        assertEquals(1, accessibleWorkingCold.size());
        assertEquals(1, accessibleWorkingCold.get(0).pointId);
    }
}
