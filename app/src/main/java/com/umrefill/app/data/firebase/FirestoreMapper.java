package com.umrefill.app.data.firebase;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.umrefill.app.data.entity.RefillPoint;
import com.umrefill.app.data.entity.Report;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Converts between the entities and Firestore documents. The field names here are also used in
 * firebase/firestore.rules, so change both together.
 */
final class FirestoreMapper {
    static final String POINTS = "points";
    static final String REPORTS = "reports";
    static final String USERS = "users";

    /** Leaves the ids below this to the points seeded in code. */
    private static final long FIRST_NEW_ID = 1_000_000L;

    private FirestoreMapper() {}

    @NonNull
    static Map<String, Object> pointToMap(@NonNull RefillPoint p) {
        Map<String, Object> m = new HashMap<>();
        m.put("pointId", p.pointId);
        m.put("floorId", p.floorId);
        m.put("name", p.name);
        m.put("type", p.type);
        m.put("status", p.status);
        m.put("xPct", (double) p.xPct);
        m.put("yPct", (double) p.yPct);
        m.put("locationNote", p.locationNote);
        m.put("lastConfirmedAt", p.lastConfirmedAt);
        m.put("qrCode", p.qrCode);
        m.put("accessible", p.accessible);
        return m;
    }

    /** Returns null for a document without an id, name or floor, e.g. a typo in the console. */
    @Nullable
    static RefillPoint pointFromMap(@NonNull Map<String, Object> m) {
        long id = number(m, "pointId").longValue();
        long floorId = number(m, "floorId").longValue();
        String name = text(m, "name");
        if (id <= 0 || floorId <= 0 || name == null) return null;
        RefillPoint p = new RefillPoint();
        p.pointId = id;
        p.floorId = floorId;
        p.name = name;
        String type = text(m, "type");
        if (type != null) p.type = type;
        String status = text(m, "status");
        if (status != null) p.status = status;
        p.xPct = number(m, "xPct").floatValue();
        p.yPct = number(m, "yPct").floatValue();
        String note = text(m, "locationNote");
        if (note != null) p.locationNote = note;
        p.lastConfirmedAt = number(m, "lastConfirmedAt").longValue();
        p.qrCode = text(m, "qrCode");
        p.accessible = Boolean.TRUE.equals(m.get("accessible"));
        return p;
    }

    /** The photo is left out: it stays on the phone that took it (Storage needs a paid plan). */
    @NonNull
    static Map<String, Object> reportToMap(@NonNull Report r, @NonNull String uid) {
        Map<String, Object> m = new HashMap<>();
        m.put("reportId", r.reportId);
        m.put("pointId", r.pointId);
        m.put("uid", uid);
        m.put("userId", r.userId);
        m.put("status", r.status);
        m.put("note", r.note);
        m.put("createdAt", r.createdAt);
        m.put("resolved", r.resolved);
        m.put("resolvedBy", r.resolvedBy);
        return m;
    }

    @Nullable
    static Report reportFromMap(@NonNull Map<String, Object> m) {
        long id = number(m, "reportId").longValue();
        String status = text(m, "status");
        if (id <= 0 || status == null) return null;
        Report r = new Report();
        r.reportId = id;
        r.pointId = number(m, "pointId").longValue();
        r.userId = number(m, "userId").longValue();
        r.status = status;
        r.note = text(m, "note");
        r.createdAt = number(m, "createdAt").longValue();
        r.resolved = Boolean.TRUE.equals(m.get("resolved"));
        Object by = m.get("resolvedBy");
        r.resolvedBy = by instanceof Number ? ((Number) by).longValue() : null;
        return r;
    }

    /** Random, because two phones can't share a counter. */
    static long newId() {
        return ThreadLocalRandom.current().nextLong(FIRST_NEW_ID, Long.MAX_VALUE);
    }

    /** The app's entities use number ids, so turn a Firebase uid into the same number every time. */
    static long userIdFromUid(@NonNull String uid) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(uid.getBytes(StandardCharsets.UTF_8));
            long id = ByteBuffer.wrap(hash).getLong() & Long.MAX_VALUE;
            return Math.max(id, FIRST_NEW_ID);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e); // every Android version has SHA-256
        }
    }

    @NonNull
    private static Number number(@NonNull Map<String, Object> m, @NonNull String key) {
        Object v = m.get(key);
        return v instanceof Number ? (Number) v : 0L;
    }

    @Nullable
    private static String text(@NonNull Map<String, Object> m, @NonNull String key) {
        Object v = m.get(key);
        return v instanceof String ? (String) v : null;
    }
}
