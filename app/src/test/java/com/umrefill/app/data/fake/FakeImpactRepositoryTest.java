package com.umrefill.app.data.fake;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Map;

public class FakeImpactRepositoryTest {

    @Test
    public void sameUserCannotLogSamePointTwiceWithinDuplicateWindow() {
        FakeImpactRepository repository = new FakeImpactRepository();
        long userId = System.nanoTime();
        long pointId = 101L;
        int beforeRefillCount = repository.getRefillCount(userId);
        Map<String, Integer> beforeFacultyTotals = repository.getRefillTotalsByFaculty();

        assertTrue(repository.logRefill(userId, pointId));
        int countAfterFirstLog = repository.getRefillCount(userId);
        Map<String, Integer> totalsAfterFirstLog = repository.getRefillTotalsByFaculty();

        assertEquals(beforeRefillCount + 1, countAfterFirstLog);
        assertEquals(beforeFacultyTotals.get("FSKTM").intValue() + 1,
                totalsAfterFirstLog.get("FSKTM").intValue());
        assertFalse(repository.logRefill(userId, pointId));
        assertEquals(countAfterFirstLog, repository.getRefillCount(userId));
        assertEquals(totalsAfterFirstLog, repository.getRefillTotalsByFaculty());
    }

    @Test
    public void differentPointsCanBeLoggedImmediately() {
        FakeImpactRepository repository = new FakeImpactRepository();
        long userId = System.nanoTime();

        assertTrue(repository.logRefill(userId, 101L));
        assertTrue(repository.logRefill(userId, 103L));
        assertEquals(2, repository.getRefillCount(userId));
    }
}
