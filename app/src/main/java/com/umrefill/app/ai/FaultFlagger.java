package com.umrefill.app.ai;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.umrefill.app.data.entity.PointStatus;
import com.umrefill.app.data.entity.Report;

import java.util.List;

/**
 * FR6.3: flags a point as "likely faulty" after repeated negative reports in a short window,
 * so the admin report queue can show it first. Owner: data/AI lead.
 */
public final class FaultFlagger {

    /** Minimum number of negative reports within {@link #WINDOW_MILLIS} to flag a point. */
    public static final int NEGATIVE_REPORT_THRESHOLD = 3;

    /** Rolling time window (24 hours) for counting repeated negative reports. */
    public static final long WINDOW_MILLIS = 24L * 60L * 60L * 1000L;

    private FaultFlagger() {}

    /**
     * Returns true if {@code reportsForPoint} contains at least {@link #NEGATIVE_REPORT_THRESHOLD}
     * negative reports within the last {@link #WINDOW_MILLIS} ending at {@code now}.
     */
    public static boolean isLikelyFaulty(@NonNull List<Report> reportsForPoint, long now) {
        return countRecentNegativeReports(reportsForPoint, now) >= NEGATIVE_REPORT_THRESHOLD;
    }

    /**
     * Counts negative reports in {@code reportsForPoint} created within
     * {@code [now - WINDOW_MILLIS, now]}.
     */
    public static int countRecentNegativeReports(@NonNull List<Report> reportsForPoint, long now) {
        long cutoff = now - WINDOW_MILLIS;
        int count = 0;
        for (Report report : reportsForPoint) {
            if (report == null) {
                continue;
            }
            if (isNegativeStatus(report.status)
                    && report.createdAt >= cutoff
                    && report.createdAt <= now) {
                count++;
            }
        }
        return count;
    }

    /**
     * Returns true for statuses indicating a problem with the refill point.
     */
    public static boolean isNegativeStatus(@Nullable String status) {
        return PointStatus.BROKEN.equals(status)
                || PointStatus.EMPTY.equals(status)
                || PointStatus.DIRTY.equals(status)
                || PointStatus.OUT_OF_SERVICE.equals(status);
    }
}
