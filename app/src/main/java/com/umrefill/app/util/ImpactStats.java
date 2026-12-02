package com.umrefill.app.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Pure impact-statistics calculations shared by the UI and unit tests. */
public final class ImpactStats {

    private ImpactStats() {}

    public static int calculateCampusTotal(@Nullable Map<String, Integer> facultyTotals) {
        if (facultyTotals == null) {
            return 0;
        }

        int total = 0;
        for (Integer count : facultyTotals.values()) {
            total += validCount(count);
        }
        return total;
    }

    @NonNull
    public static LinkedHashMap<String, Integer> sortFacultyTotals(
            @Nullable Map<String, Integer> facultyTotals) {
        LinkedHashMap<String, Integer> sorted = new LinkedHashMap<>();
        if (facultyTotals == null || facultyTotals.isEmpty()) {
            return sorted;
        }

        List<Map.Entry<String, Integer>> entries = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : facultyTotals.entrySet()) {
            if (entry == null || entry.getKey() == null) {
                continue;
            }
            entries.add(entry);
        }

        entries.sort((left, right) -> {
            int countComparison = Integer.compare(validCount(right.getValue()), validCount(left.getValue()));
            if (countComparison != 0) {
                return countComparison;
            }
            int nameComparison = left.getKey().compareToIgnoreCase(right.getKey());
            return nameComparison != 0
                    ? nameComparison
                    : left.getKey().compareTo(right.getKey());
        });

        for (Map.Entry<String, Integer> entry : entries) {
            sorted.put(entry.getKey(), validCount(entry.getValue()));
        }
        return sorted;
    }

    public static int calculateBottleCount(int refillCount) {
        return validCount(refillCount);
    }

    public static int calculateBottlesAvoided(int refillCount) {
        return calculateBottleCount(refillCount);
    }

    private static int validCount(@Nullable Integer count) {
        return count == null || count < 0 ? 0 : count;
    }
}
