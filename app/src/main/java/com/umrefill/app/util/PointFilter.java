package com.umrefill.app.util;

import androidx.annotation.Nullable;

import com.umrefill.app.data.entity.PointStatus;
import com.umrefill.app.data.entity.RefillPoint;

import java.util.ArrayList;
import java.util.List;

/**
 * Utility class to filter refill points based on working status and water type criteria.
 */
public final class PointFilter {

    private PointFilter() {}

    /**
     * Filters a list of refill points based on working status and water type.
     *
     * @param points      the list of refill points to filter (can be null)
     * @param workingOnly if true, only points with {@link PointStatus#WORKING} status are retained
     * @param type        the type filter (e.g. COLD, FILTERED, NORMAL, or null/empty/"ALL" for any type)
     * @return a new list containing the matching refill points
     */
    public static List<RefillPoint> apply(@Nullable List<RefillPoint> points, boolean workingOnly, @Nullable String type) {
        List<RefillPoint> result = new ArrayList<>();
        if (points == null || points.isEmpty()) {
            return result;
        }

        boolean hasTypeFilter = type != null && !type.trim().isEmpty() && !"ALL".equalsIgnoreCase(type.trim());

        for (RefillPoint p : points) {
            if (p == null) continue;

            if (workingOnly && !PointStatus.WORKING.equals(p.status)) {
                continue;
            }

            if (hasTypeFilter && !type.trim().equalsIgnoreCase(p.type)) {
                continue;
            }

            result.add(p);
        }

        return result;
    }
}
