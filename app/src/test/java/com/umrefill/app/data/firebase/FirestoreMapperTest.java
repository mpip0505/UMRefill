package com.umrefill.app.data.firebase;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.umrefill.app.data.entity.PointStatus;
import com.umrefill.app.data.entity.PointType;
import com.umrefill.app.data.entity.RefillPoint;
import com.umrefill.app.data.entity.Report;

import org.junit.Test;

import java.util.Collections;
import java.util.Map;

public class FirestoreMapperTest {
    @Test
    public void pointSurvivesTheRoundTrip() {
        RefillPoint p = new RefillPoint(103, 10, "Water Dispenser 3", PointType.COLD, PointStatus.DIRTY,
                0.83f, 0.38f, "At the exit", 1_766_000_000_000L, "UMR-FSKTM-BG-01", true);
        RefillPoint back = FirestoreMapper.pointFromMap(FirestoreMapper.pointToMap(p));
        assertEquals(103, back.pointId);
        assertEquals(10, back.floorId);
        assertEquals("Water Dispenser 3", back.name);
        assertEquals(PointType.COLD, back.type);
        assertEquals(PointStatus.DIRTY, back.status);
        assertEquals(0.83f, back.xPct, 0f);
        assertEquals(0.38f, back.yPct, 0f);
        assertEquals("At the exit", back.locationNote);
        assertEquals(1_766_000_000_000L, back.lastConfirmedAt);
        assertEquals("UMR-FSKTM-BG-01", back.qrCode);
        assertTrue(back.accessible);
    }

    @Test
    public void reportSurvivesTheRoundTripWithoutItsPhoto() {
        Report r = new Report();
        r.reportId = 7;
        r.pointId = 103;
        r.userId = 42;
        r.status = PointStatus.BROKEN;
        r.note = "No water";
        r.photoPath = "/data/photo.jpg";
        r.createdAt = 99;
        r.resolved = true;
        r.resolvedBy = 5L;
        Map<String, Object> map = FirestoreMapper.reportToMap(r, "abc");
        assertEquals("abc", map.get("uid"));
        assertFalse(map.containsValue("/data/photo.jpg"));
        Report back = FirestoreMapper.reportFromMap(map);
        assertEquals(7, back.reportId);
        assertEquals(103, back.pointId);
        assertEquals(42, back.userId);
        assertEquals(PointStatus.BROKEN, back.status);
        assertEquals("No water", back.note);
        assertEquals(99, back.createdAt);
        assertTrue(back.resolved);
        assertEquals(Long.valueOf(5), back.resolvedBy);
        assertNull(back.photoPath);
    }

    @Test
    public void brokenDocumentsAreSkipped() {
        assertNull(FirestoreMapper.pointFromMap(Collections.singletonMap("name", 5)));
        assertNull(FirestoreMapper.reportFromMap(Collections.emptyMap()));
    }

    @Test
    public void userIdIsStableAndDiffersPerAccount() {
        assertEquals(FirestoreMapper.userIdFromUid("a"), FirestoreMapper.userIdFromUid("a"));
        assertNotEquals(FirestoreMapper.userIdFromUid("a"), FirestoreMapper.userIdFromUid("b"));
        assertTrue(FirestoreMapper.userIdFromUid("a") > 0);
    }
}
