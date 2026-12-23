package com.umrefill.app.data.fake;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.umrefill.app.data.entity.Floor;
import com.umrefill.app.data.entity.RefillLog;
import com.umrefill.app.data.entity.RefillPoint;
import com.umrefill.app.data.entity.Report;
import com.umrefill.app.data.entity.User;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Saves the changeable part of {@link FakeStore} to a JSON file, so refill logs (FR5.1), reports,
 * point status, admin edits and password resets survive an app restart.
 *
 * Why a file and not Room yet: every screen already uses the fake repositories, many of them
 * from the main thread, and Room refuses main-thread queries. Swapping to Room would touch every
 * screen during testing week. This keeps the screens unchanged; Room can still replace it later
 * through {@link com.umrefill.app.data.ServiceLocator}.
 *
 * Faculties, floors and entry points are not saved: they always come from the seed in code.
 * If the seeded points or accounts change in code (a new station, a moved pin), the saved file
 * no longer matches and is ignored, so the new seed data shows up instead of an old save.
 *
 * Without {@link #attach(File)} (plain JUnit tests) nothing is written.
 */
public final class FakeStoreFile {
    /** Bump if the snapshot layout changes in a way old files can't be read. */
    private static final int FORMAT = 1;

    private static final Gson GSON = new Gson();
    private static final ExecutorService WRITER = Executors.newSingleThreadExecutor();

    @Nullable
    private static File file;

    /** Fingerprint of the seed in code, taken in attach() before any saved copy replaces it. */
    @NonNull
    private static String seedFingerprint = "";

    private FakeStoreFile() {}

    /** What goes in the file. */
    static final class Snapshot {
        int format;
        String seedFingerprint;
        long nextId;
        List<RefillPoint> points;
        List<Report> reports;
        List<User> users;
        List<RefillLog> refillLogs;
    }

    /**
     * Call once at app start (UMRefillApp), before any screen reads data. Seeds the store, then
     * replaces the changeable tables with the saved copy if there is a matching one.
     */
    public static synchronized void attach(@NonNull File storeFile) {
        FakeStore.ensureSeeded();
        file = storeFile;
        seedFingerprint = fingerprintOfCurrentTables();
        Snapshot saved = read(storeFile);
        if (saved == null
                || saved.format != FORMAT
                || !seedFingerprint.equals(saved.seedFingerprint)
                || saved.points == null || saved.reports == null
                || saved.users == null || saved.refillLogs == null) {
            return; // nothing usable saved: keep the fresh seed
        }
        replace(FakeStore.points, saved.points);
        replace(FakeStore.reports, saved.reports);
        replace(FakeStore.users, saved.users);
        synchronized (FakeStore.refillLogs) {
            replace(FakeStore.refillLogs, saved.refillLogs);
        }
        FakeStore.raiseNextId(saved.nextId);
    }

    /** Tests only: stop saving (and wait for pending writes) so other tests stay in memory. */
    static synchronized void detachForTests() {
        flushForTests();
        file = null;
    }

    /** Tests only: block until every queued write has reached the file. */
    static void flushForTests() {
        try {
            WRITER.submit(() -> { }).get(5, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Call after every change to points, reports, users or refill logs. Copies the tables to
     * JSON on the calling thread (a few KB) and writes the file on a background thread.
     */
    static synchronized void save() {
        File target = file;
        if (target == null) return;
        String json;
        try {
            Snapshot s = new Snapshot();
            s.format = FORMAT;
            s.seedFingerprint = seedFingerprint;
            s.nextId = FakeStore.peekNextId();
            s.points = new ArrayList<>(FakeStore.points);
            s.reports = new ArrayList<>(FakeStore.reports);
            s.users = new ArrayList<>(FakeStore.users);
            synchronized (FakeStore.refillLogs) {
                s.refillLogs = new ArrayList<>(FakeStore.refillLogs);
            }
            json = GSON.toJson(s);
        } catch (RuntimeException e) {
            // A table changed on another thread mid-copy. Keep the data in memory; the next
            // change saves again.
            return;
        }
        WRITER.execute(() -> write(target, json));
    }

    /**
     * Identifies the seed in code: the floors, the ids, places and QR codes of the points, and
     * the account emails. Statuses and times are left out because they change at runtime.
     * Only meaningful straight after seeding, which is when attach() calls it.
     */
    @NonNull
    static String fingerprintOfCurrentTables() {
        StringBuilder sb = new StringBuilder();
        for (Floor f : FakeStore.floors) {
            sb.append('F').append(f.floorId).append(':').append(f.facultyId).append(':')
                    .append(f.planImage).append(';');
        }
        for (RefillPoint p : FakeStore.points) {
            sb.append('P').append(p.pointId).append(':').append(p.floorId).append(':').append(p.name)
                    .append(':').append(p.xPct).append(':').append(p.yPct).append(':')
                    .append(p.qrCode).append(':').append(p.locationNote).append(';');
        }
        for (User u : FakeStore.users) {
            sb.append('U').append(u.userId).append(':').append(u.email).append(';');
        }
        return Integer.toHexString(sb.toString().hashCode()) + "-" + sb.length();
    }

    private static <T> void replace(List<T> target, List<T> source) {
        target.clear();
        target.addAll(source);
    }

    @Nullable
    private static Snapshot read(@NonNull File f) {
        if (!f.exists()) return null;
        try (Reader r = new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8)) {
            return GSON.fromJson(r, Snapshot.class);
        } catch (IOException | RuntimeException e) {
            return null; // unreadable or corrupt file: start from the seed
        }
    }

    /** Writes to a temp file first, so a crash mid-write never leaves a half-written save. */
    private static void write(@NonNull File target, @NonNull String json) {
        File tmp = new File(target.getPath() + ".tmp");
        try (Writer w = new OutputStreamWriter(new FileOutputStream(tmp), StandardCharsets.UTF_8)) {
            w.write(json);
        } catch (IOException e) {
            //noinspection ResultOfMethodCallIgnored
            tmp.delete();
            return;
        }
        if (!tmp.renameTo(target)) {
            //noinspection ResultOfMethodCallIgnored
            target.delete();
            //noinspection ResultOfMethodCallIgnored
            tmp.renameTo(target);
        }
    }
}
