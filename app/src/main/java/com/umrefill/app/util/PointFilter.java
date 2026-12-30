package com.umrefill.app.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.umrefill.app.data.entity.PointStatus;
import com.umrefill.app.data.entity.RefillPoint;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure utility class for filtering a list of {@link RefillPoint} items.
 */
public final class PointFilter {

    private PointFilter() {}

    /**
     * Filters the input list of refill points by working status and water type.
     *
     * @param points list of points to filter (can be null or empty)
     * @param workingOnly if true, only points with {@link PointStatus#WORKING} are kept
     * @param targetType if non-null and not empty/ALL, only points matching this type are kept
     * @return a new filtered list of {@link RefillPoint}
     */
    @NonNull
    public static List<RefillPoint> apply(@Nullable List<RefillPoint> points,
                                         boolean workingOnly,
                                         @Nullable String targetType) {
        return apply(points, workingOnly, targetType, false);
    }

    /**
     * Filters the input list of refill points by working status, water type, and wheelchair accessibility.
     *
     * @param points list of points to filter
     * @param workingOnly if true, only points with {@link PointStatus#WORKING} are kept
     * @param targetType if non-null and not empty/ALL, only points matching this type are kept
     * @param accessibleOnly if true, only points marked as wheelchair accessible are kept
     * @return a new filtered list of {@link RefillPoint}
     */
    @NonNull
    public static List<RefillPoint> apply(@Nullable List<RefillPoint> points,
                                         boolean workingOnly,
                                         @Nullable String targetType,
                                         boolean accessibleOnly) {
        List<RefillPoint> result = new ArrayList<>();
        if (points == null || points.isEmpty()) {
            return result;
        }

        for (RefillPoint p : points) {
            if (p == null) continue;

            if (workingOnly && !PointStatus.WORKING.equals(p.status)) {
                continue;
            }

            if (targetType != null && !targetType.trim().isEmpty()
                    && !"ALL".equalsIgnoreCase(targetType.trim())) {
                if (!targetType.trim().equalsIgnoreCase(p.type)) {
                    continue;
                }
            }

            if (accessibleOnly && !p.accessible) {
                continue;
            }

            result.add(p);
        }

        return result;
    }
}
