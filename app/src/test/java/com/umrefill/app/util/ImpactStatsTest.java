package com.umrefill.app.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ImpactStatsTest {

    @Test
    public void campusTotalEqualsSumOfFacultyTotals() {
        Map<String, Integer> totals = new LinkedHashMap<>();
        totals.put("Faculty A", 10);
        totals.put("Faculty B", 20);
        totals.put("Faculty C", 5);

        assertEquals(35, ImpactStats.calculateCampusTotal(totals));
    }

    @Test
    public void facultyTotalsSortHighestFirst() {
        Map<String, Integer> totals = new LinkedHashMap<>();
        totals.put("Faculty A", 10);
        totals.put("Faculty B", 30);
        totals.put("Faculty C", 20);

        List<Map.Entry<String, Integer>> sorted =
                new ArrayList<>(ImpactStats.sortFacultyTotals(totals).entrySet());

        assertEquals("Faculty B", sorted.get(0).getKey());
        assertEquals(30, (int) sorted.get(0).getValue());
        assertEquals("Faculty C", sorted.get(1).getKey());
        assertEquals(20, (int) sorted.get(1).getValue());
        assertEquals("Faculty A", sorted.get(2).getKey());
        assertEquals(10, (int) sorted.get(2).getValue());
    }

    @Test
    public void bottleCountIncreasesWithOneRefill() {
        int refillCount = 4;
        assertEquals(5, ImpactStats.calculateBottleCount(refillCount + 1));
        assertEquals(5, ImpactStats.calculateBottlesAvoided(refillCount + 1));
    }

    @Test
    public void emptyFacultyListProducesZeroAndEmptySortedList() {
        Map<String, Integer> totals = new LinkedHashMap<>();

        assertEquals(0, ImpactStats.calculateCampusTotal(totals));
        assertTrue(ImpactStats.sortFacultyTotals(totals).isEmpty());
        assertEquals(0, ImpactStats.calculateCampusTotal(null));
        assertTrue(ImpactStats.sortFacultyTotals(null).isEmpty());
    }

    @Test
    public void zeroAndInvalidCountsAreHandledWithoutErrors() {
        Map<String, Integer> totals = new LinkedHashMap<>();
        totals.put("Faculty A", 0);
        totals.put("Faculty B", null);
        totals.put("Faculty C", -4);

        assertEquals(0, ImpactStats.calculateCampusTotal(totals));
        assertEquals(0, ImpactStats.calculateBottleCount(-1));
    }

    @Test
    public void equalCountsUseFacultyNameAsTieBreaker() {
        Map<String, Integer> totals = new LinkedHashMap<>();
        totals.put("FSKTM", 10);
        totals.put("FBE", 10);
        totals.put("FCSIT", 10);

        List<String> names =
                new ArrayList<>(ImpactStats.sortFacultyTotals(totals).keySet());

        assertEquals("FBE", names.get(0));
        assertEquals("FCSIT", names.get(1));
        assertEquals("FSKTM", names.get(2));
    }
}
