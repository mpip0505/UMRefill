package com.umrefill.app.data.fake;

import com.umrefill.app.data.entity.EntryKind;
import com.umrefill.app.data.entity.EntryPoint;
import com.umrefill.app.data.entity.Faculty;
import com.umrefill.app.data.entity.Floor;
import com.umrefill.app.data.entity.PointStatus;
import com.umrefill.app.data.entity.PointType;
import com.umrefill.app.data.entity.RefillLog;
import com.umrefill.app.data.entity.RefillPoint;
import com.umrefill.app.data.entity.Report;
import com.umrefill.app.data.entity.SecurityQuestion;
import com.umrefill.app.data.entity.User;
import com.umrefill.app.data.entity.UserRole;
import com.umrefill.app.util.PasswordUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * In-memory tables shared by the fake repositories, so every screen can be built before Room exists.
 *
 * FSKTM data is based on walk-through observations and manually calibrated coordinates.
 * ENG data remains placeholder sample data.
 * FBL floors (floorId 6-9) are seeded with surveyed coordinates calibrated to map_fbl_*.webp drawables.
 *
 * Demo accounts: admin@um.edu.my / admin123 (admin), student@siswa.um.edu.my / student123 (user).
 * Security answers for the reset-password test (FR1.2): admin "Kuala Lumpur" (hometown),
 * student "SK Bukit Damansara" (primary school).
 *
 * Changes made in the app are saved to a file by {@link FakeStoreFile}, so they survive a restart.
 */
final class FakeStore {
    static final List<Faculty> faculties = new ArrayList<>();
    static final List<Floor> floors = new ArrayList<>();
    static final List<EntryPoint> entryPoints = new ArrayList<>();
    static final List<RefillPoint> points = new ArrayList<>();
    static final List<Report> reports = new ArrayList<>();
    static final List<User> users = new ArrayList<>();
    static final List<RefillLog> refillLogs = new ArrayList<>();

    private static long nextId = 1000;
    private static boolean seeded = false;

    private FakeStore() {}

    static synchronized long newId() {
        return nextId++;
    }

    /** For {@link FakeStoreFile}: the next id that {@link #newId()} will hand out. */
    static synchronized long peekNextId() {
        return nextId;
    }

    /** For {@link FakeStoreFile}: never hand out an id that a saved row already uses. */
    static synchronized void raiseNextId(long atLeast) {
        if (atLeast > nextId) nextId = atLeast;
    }

    /** Tests only: forget everything, as if the app process had been killed. */
    static synchronized void resetForTests() {
        faculties.clear();
        floors.clear();
        entryPoints.clear();
        points.clear();
        reports.clear();
        users.clear();
        refillLogs.clear();
        nextId = 1000;
        seeded = false;
    }

    static synchronized void ensureSeeded() {
        if (seeded) return;
        seeded = true;
        long now = System.currentTimeMillis();
        long hour = 60L * 60L * 1000L;

        faculties.add(new Faculty(1, "Faculty of Computer Science and Information Technology", "FSKTM"));
        faculties.add(new Faculty(2, "Faculty of Engineering", "ENG"));
        faculties.add(new Faculty(3, "Faculty of Languages and Linguistics", "FBL"));

        // FSKTM Block A Floors (facultyId = 1)
        floors.add(new Floor(1, 1, "Block A", 0, "Ground Floor", "map_fsktm_blk_a_ground"));
        floors.add(new Floor(2, 1, "Block A", 1, "Floor 1", "map_fsktm_blk_a_floor1"));
        floors.add(new Floor(3, 1, "Block A", 2, "Floor 2", "map_fsktm_blk_a_floor2"));

        // FSKTM Block B Floors (facultyId = 1)
        floors.add(new Floor(10, 1, "Block B", 0, "Ground Floor", "map_fsktm_blk_b_ground"));
        floors.add(new Floor(11, 1, "Block B", 1, "Floor 1", "map_fsktm_blk_b_floor1"));
        floors.add(new Floor(12, 1, "Block B", 2, "Floor 2", "map_fsktm_blk_b_floor2"));

        // Placeholder sample floors for ENG
        floors.add(new Floor(4, 2, null, 0, "Ground floor", null));
        floors.add(new Floor(5, 2, null, 1, "Level 1", null));

        // FBL Floors matched to res/drawable/map_fbl_*.webp (level is 0=Ground, 1=Floor 1 per building)
        floors.add(new Floor(6, 3, "Anggerik", 0, "Anggerik · Ground Floor", "map_fbl_anggerik_ground"));
        floors.add(new Floor(7, 3, "Anggerik", 1, "Anggerik · Floor 1", "map_fbl_anggerik_floor1"));
        floors.add(new Floor(8, 3, "Bakawali", 0, "Bakawali · Ground Floor", "map_fbl_bakawali_ground"));
        floors.add(new Floor(9, 3, "Bakawali", 1, "Bakawali · Floor 1", "map_fbl_bakawali_floor1"));

        // FSKTM Block A Ground Floor (Floor ID = 1)
        entryPoints.add(new EntryPoint(11, 1, "Main Entrance", EntryKind.ENTRANCE, 0.52f, 0.796f));
        entryPoints.add(new EntryPoint(12, 1, "Exit to Block B", EntryKind.ENTRANCE, 0.15f, 0.39f));
        entryPoints.add(new EntryPoint(13, 1, "East Exit", EntryKind.ENTRANCE, 0.90f, 0.39f));
        entryPoints.add(new EntryPoint(14, 1, "Main Stairs", EntryKind.STAIRS, 0.52f, 0.70f));

        // FSKTM Block A Floor 1 (Floor ID = 2)
        entryPoints.add(new EntryPoint(21, 2, "Main Stairs", EntryKind.STAIRS, 0.52f, 0.73f));
        entryPoints.add(new EntryPoint(22, 2, "Bridge to Block B", EntryKind.BRIDGE, 0.15f, 0.41f));

        // FSKTM Block A Floor 2 (Floor ID = 3)
        entryPoints.add(new EntryPoint(31, 3, "West Exit", EntryKind.ENTRANCE, 0.13f, 0.42f));
        entryPoints.add(new EntryPoint(32, 3, "East Exit", EntryKind.ENTRANCE, 0.86f, 0.42f));
        entryPoints.add(new EntryPoint(33, 3, "Main Stairs", EntryKind.STAIRS, 0.48f, 0.705f));

        // FSKTM Block B Ground Floor (Floor ID = 10)
        entryPoints.add(new EntryPoint(101, 10, "Side Entrance", EntryKind.ENTRANCE, 0.70f, 0.65f));
        entryPoints.add(new EntryPoint(102, 10, "Exit to Block A", EntryKind.ENTRANCE, 0.86f, 0.35f));
        entryPoints.add(new EntryPoint(103, 10, "North Exit", EntryKind.ENTRANCE, 0.475f, 0.125f));
        entryPoints.add(new EntryPoint(104, 10, "South Exit", EntryKind.ENTRANCE, 0.51f, 0.88f));
        entryPoints.add(new EntryPoint(105, 10, "Lift", EntryKind.LIFT, 0.51f, 0.71f));
        entryPoints.add(new EntryPoint(106, 10, "Main Stairs", EntryKind.STAIRS, 0.64f, 0.555f));

        // FSKTM Block B Floor 1 (Floor ID = 11)
        entryPoints.add(new EntryPoint(111, 11, "Lift", EntryKind.LIFT, 0.525f, 0.71f));
        entryPoints.add(new EntryPoint(112, 11, "Main Stairs", EntryKind.STAIRS, 0.64f, 0.565f));
        entryPoints.add(new EntryPoint(113, 11, "Stairs near Block A", EntryKind.STAIRS, 0.80f, 0.38f));

        // FSKTM Block B Floor 2 (Floor ID = 12)
        entryPoints.add(new EntryPoint(121, 12, "Lift", EntryKind.LIFT, 0.49f, 0.71f));
        entryPoints.add(new EntryPoint(122, 12, "Main Stairs", EntryKind.STAIRS, 0.61f, 0.56f));
        entryPoints.add(new EntryPoint(123, 12, "Exit to Block A", EntryKind.ENTRANCE, 0.85f, 0.39f));

        // Placeholder entry points for ENG (Floor ID 4–5)
        for (long floorId = 4; floorId <= 5; floorId++) {
            entryPoints.add(new EntryPoint(floorId * 10 + 1, floorId, "Main lifts", EntryKind.LIFT, 0.50f, 0.50f));
            entryPoints.add(new EntryPoint(floorId * 10 + 2, floorId, "Stairs A", EntryKind.STAIRS, 0.10f, 0.85f));
        }

        // FBL Floor 6: Anggerik Ground Floor Entry Points (Calibrated to map_fbl_anggerik_ground.webp)
        entryPoints.add(new EntryPoint(61, 6, "Main Entrance (Foyer)", EntryKind.ENTRANCE, 0.424f, 0.775f));
        entryPoints.add(new EntryPoint(62, 6, "Left Exit (Hunian Lendip / GL28)", EntryKind.ENTRANCE, 0.115f, 0.748f));
        entryPoints.add(new EntryPoint(63, 6, "Latar Siswa Stairs (Hunian Cendekia)", EntryKind.STAIRS, 0.171f, 0.495f));
        entryPoints.add(new EntryPoint(64, 6, "Right Exit (Hunian Santun / GL13)", EntryKind.ENTRANCE, 0.725f, 0.748f));
        entryPoints.add(new EntryPoint(65, 6, "North Stairs (Hunian Bajik / GR1)", EntryKind.STAIRS, 0.712f, 0.210f));

        // FBL Floor 7: Anggerik Floor 1 Entry Points (Calibrated to map_fbl_anggerik_floor1.webp)
        entryPoints.add(new EntryPoint(71, 7, "Center Stairs (Hunian Amal / FL22)", EntryKind.STAIRS, 0.498f, 0.815f));
        entryPoints.add(new EntryPoint(72, 7, "Bridge to Bakawali (Laluan Keluar)", EntryKind.BRIDGE, 0.328f, 0.284f));
        entryPoints.add(new EntryPoint(73, 7, "Left Exit Stairs (FL30)", EntryKind.STAIRS, 0.160f, 0.810f));
        entryPoints.add(new EntryPoint(74, 7, "Right Exit Stairs (Surau Lelaki)", EntryKind.STAIRS, 0.870f, 0.810f));
        entryPoints.add(new EntryPoint(75, 7, "North Stairs (Hunian Tulus / FL1)", EntryKind.STAIRS, 0.880f, 0.145f));

        // FBL Floor 8: Bakawali Ground Floor Entry Points (Calibrated to map_fbl_bakawali_ground.webp)
        entryPoints.add(new EntryPoint(81, 8, "Main Entrance Stairs (Lobi)", EntryKind.ENTRANCE, 0.355f, 0.675f));
        entryPoints.add(new EntryPoint(82, 8, "Lobi Central Stairs (Bilik Suis)", EntryKind.STAIRS, 0.368f, 0.415f));
        entryPoints.add(new EntryPoint(83, 8, "West Stairs (Near TB17)", EntryKind.STAIRS, 0.092f, 0.415f));
        entryPoints.add(new EntryPoint(84, 8, "East Stairs (Near TB26 & OKU)", EntryKind.STAIRS, 0.632f, 0.415f));
        entryPoints.add(new EntryPoint(85, 8, "Perpustakaan Corridor", EntryKind.CORRIDOR, 0.670f, 0.472f));

        // FBL Floor 9: Bakawali Floor 1 Entry Points (Calibrated to map_fbl_bakawali_floor1.webp)
        entryPoints.add(new EntryPoint(91, 9, "SAC Foyer (Anda Di Sini / TS24)", EntryKind.CORRIDOR, 0.645f, 0.470f));
        entryPoints.add(new EntryPoint(92, 9, "Central Stairs (Near TS20 / SAC1)", EntryKind.STAIRS, 0.498f, 0.385f));
        entryPoints.add(new EntryPoint(93, 9, "West Stairs (Near TS2)", EntryKind.STAIRS, 0.102f, 0.385f));
        entryPoints.add(new EntryPoint(94, 9, "East Stairs (Near TS26)", EntryKind.STAIRS, 0.890f, 0.385f));

        // Placeholder sample refill points for ENG
        points.add(new RefillPoint(5, 4, "Lobby cooler", PointType.COLD, PointStatus.WORKING,
                0.50f, 0.30f, "Main lobby, by the notice board", now - hour, "UMR-ENG-G-01", true));
        points.add(new RefillPoint(6, 5, "Filtered tap", PointType.FILTERED, PointStatus.DIRTY,
                0.20f, 0.70f, "Near the west stairs", now - (72L * hour), "UMR-ENG-1-01", false));

        // FBL Floor 6 (Anggerik Ground Floor) — 3 Red Dots calibrated to map_fbl_anggerik_ground.webp
        points.add(new RefillPoint(7, 6, "Foyer Dispenser (Near GL19)", PointType.FILTERED, PointStatus.WORKING,
                0.456f, 0.718f, "At Foyer & Hunian Santun corridor above GL19", now - hour, "UMR-FBL-AG-01", true));
        points.add(new RefillPoint(8, 6, "Hunian Santun Toilet Cooler (GL13)", PointType.COLD, PointStatus.WORKING,
                0.642f, 0.718f, "Beside GL13 and Men's Toilet at Hunian Santun end", now - (2L * hour), "UMR-FBL-AG-02", true));
        points.add(new RefillPoint(9, 6, "Hunian Bistari / Bajik Cooler", PointType.FILTERED, PointStatus.WORKING,
                0.680f, 0.500f, "Between GR6 WC and GL6 WC along Hunian Bistari", now - (3L * hour), "UMR-FBL-AG-03", true));

        // FBL Floor 7 (Anggerik Floor 1) — 2 Red Dots calibrated to map_fbl_anggerik_floor1.webp
        points.add(new RefillPoint(10, 7, "Hunian Amal (Surau Perempuan) Dispenser", PointType.FILTERED, PointStatus.WORKING,
                0.285f, 0.785f, "Along Hunian Amal corridor beside FR25 and Surau Perempuan", now - (2L * hour), "UMR-FBL-AF1-01", true));
        points.add(new RefillPoint(11, 7, "Hunian Adab (FR10 Toilet) Cooler", PointType.COLD, PointStatus.WORKING,
                0.805f, 0.785f, "Corner of Hunian Adab & Hunian Insaf beside FR10 and FL13 Toilet", now - (4L * hour), "UMR-FBL-AF1-02", true));

        // FBL Floor 8 (Bakawali Ground Floor) — 1 Red Dot calibrated to map_fbl_bakawali_ground.webp
        points.add(new RefillPoint(12, 8, "Bakawali Lobi Dispenser (Near TB2)", PointType.FILTERED, PointStatus.WORKING,
                0.338f, 0.520f, "Inside Bakawali Lobi beside lecturer room TB2", now - (2L * hour), "UMR-FBL-BG-01", true));

        // FBL Floor 9 (Bakawali Floor 1) — 1 Red Dot calibrated to map_fbl_bakawali_floor1.webp
        points.add(new RefillPoint(13, 9, "West Wing Dispenser (Near TS1 & TS2)", PointType.COLD, PointStatus.WORKING,
                0.138f, 0.462f, "Along West lecturer corridor between TS1 and TS2 near toilets", now - hour, "UMR-FBL-BF1-01", true));

        // FSKTM Block A Ground Floor
        points.add(new RefillPoint(101, 1, "Water Dispenser 1", PointType.COLD, PointStatus.WORKING,
                0.59f, 0.56f, "At the Lobby, near The Cube", now - hour, "UMR-FSKTM-G-01", true));

        // FSKTM Block A Floor 2
        points.add(new RefillPoint(102, 3, "Water Dispenser 2", PointType.COLD, PointStatus.WORKING,
                0.35f, 0.82f, "Near the Surau", now - hour, "UMR-FSKTM-2-01", true));

        // FSKTM Block B Ground Floor
        points.add(new RefillPoint(103, 10, "Water Dispenser 3", PointType.COLD, PointStatus.WORKING,
                0.83f, 0.38f, "At the exit to Block A", now - hour, "UMR-FSKTM-BG-01", true));

        // FSKTM Block B Floor 1
        points.add(new RefillPoint(104, 11, "Water Dispenser 4", PointType.COLD, PointStatus.WORKING,
                0.61f, 0.34f, "In the Student Lounge", now - hour, "UMR-FSKTM-B1-01", true));

        users.add(makeUser(1, "admin@um.edu.my", "admin123", "Admin", UserRole.ADMIN,
                SecurityQuestion.HOMETOWN, "Kuala Lumpur"));
        users.add(makeUser(2, "student@siswa.um.edu.my", "student123", "Demo Student", UserRole.USER,
                SecurityQuestion.PRIMARY_SCHOOL, "SK Bukit Damansara"));

        long minute = 60L * 1000L;

        // Seeded open reports so Admin ReportQueue (FR4.3) and FaultFlagger (FR6.3) can be tested immediately.
        // ENG Point 5 has 3 recent negative reports in 24h -> flagged as "Likely faulty".
        addReport(1, 5, 2, PointStatus.BROKEN, "No water comes out", now - (23L * hour));
        addReport(2, 5, 2, PointStatus.BROKEN, "Button stuck, no water flow", now - (5L * hour));
        addReport(3, 5, 2, PointStatus.BROKEN, "Still broken after lunch", now - (3L * hour));
        addReport(4, 5, 2, PointStatus.OUT_OF_SERVICE, "Maintenance sign taped on tap", now - hour);
        addReport(5, 6, 2, PointStatus.EMPTY, "Tank is completely empty", now - (2L * hour));
        addReport(6, 6, 2, PointStatus.DIRTY, "Water looks cloudy with sediment", now - (30L * minute));

        addLog(1, 2, 101, now - (3L * hour));
        addLog(2, 2, 103, now - (6L * hour));
        addLog(3, 2, 5, now - (30L * hour));
    }

    private static void addReport(long reportId, long pointId, long userId,
                                  String status, String note, long createdAt) {
        Report r = new Report();
        r.reportId = reportId;
        r.pointId = pointId;
        r.userId = userId;
        r.status = status;
        r.note = note;
        r.createdAt = createdAt;
        reports.add(r);
    }

    private static User makeUser(long id, String email, String password, String name, String role,
                                 String question, String answer) {
        User u = new User();
        u.userId = id;
        u.email = email;
        u.salt = PasswordUtils.newSalt();
        u.passwordHash = PasswordUtils.hash(password, u.salt);
        u.displayName = name;
        u.role = role;
        u.securityQuestion = question;
        u.securityAnswerSalt = PasswordUtils.newSalt();
        u.securityAnswerHash = PasswordUtils.hash(PasswordUtils.normaliseAnswer(answer), u.securityAnswerSalt);
        return u;
    }

    private static void addLog(long logId, long userId, long pointId, long at) {
        RefillLog log = new RefillLog();
        log.logId = logId;
        log.userId = userId;
        log.pointId = pointId;
        log.loggedAt = at;
        refillLogs.add(log);
    }
}