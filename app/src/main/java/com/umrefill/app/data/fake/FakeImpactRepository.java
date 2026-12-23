package com.umrefill.app.data.fake;

import androidx.annotation.NonNull;

import com.umrefill.app.data.entity.Faculty;
import com.umrefill.app.data.entity.Floor;
import com.umrefill.app.data.entity.RefillLog;
import com.umrefill.app.data.entity.RefillPoint;
import com.umrefill.app.data.repo.ImpactRepository;

import java.util.LinkedHashMap;
import java.util.Map;

public class FakeImpactRepository implements ImpactRepository {
    private static final long DUPLICATE_REFILL_WINDOW_MS = 60_000L;

    public FakeImpactRepository() {
        FakeStore.ensureSeeded();
    }

    @Override
    public boolean logRefill(long userId, long pointId) {
        long now = System.currentTimeMillis();
        synchronized (FakeStore.refillLogs) {
            for (RefillLog existing : FakeStore.refillLogs) {
                if (existing.userId == userId && existing.pointId == pointId) {
                    long age = now - existing.loggedAt;
                    if (age >= 0L && age < DUPLICATE_REFILL_WINDOW_MS) {
                        return false;
                    }
                }
            }

            RefillLog log = new RefillLog();
            log.logId = FakeStore.newId();
            log.userId = userId;
            log.pointId = pointId;
            log.loggedAt = now;
            FakeStore.refillLogs.add(log);
        }
        FakeStoreFile.save();
        return true;
    }

    @Override
    public int getRefillCount(long userId) {
        int count = 0;
        synchronized (FakeStore.refillLogs) {
            for (RefillLog log : FakeStore.refillLogs) {
                if (log.userId == userId) count++;
            }
        }
        return count;
    }

    @NonNull
    @Override
    public Map<String, Integer> getRefillTotalsByFaculty() {
        Map<String, Integer> totals = new LinkedHashMap<>();
        for (Faculty f : FakeStore.faculties) totals.put(f.shortCode, 0);
        synchronized (FakeStore.refillLogs) {
            for (RefillLog log : FakeStore.refillLogs) {
                String code = facultyCodeOfPoint(log.pointId);
                if (code != null) totals.put(code, totals.get(code) + 1);
            }
        }
        return totals;
    }

    private static String facultyCodeOfPoint(long pointId) {
        for (RefillPoint p : FakeStore.points) {
            if (p.pointId != pointId) continue;
            for (Floor fl : FakeStore.floors) {
                if (fl.floorId != p.floorId) continue;
                for (Faculty f : FakeStore.faculties) {
                    if (f.facultyId == fl.facultyId) return f.shortCode;
                }
            }
        }
        return null;
    }
}
