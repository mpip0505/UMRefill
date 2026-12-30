package com.umrefill.app.data.fake;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.umrefill.app.data.entity.PointStatus;
import com.umrefill.app.data.entity.Report;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * FR5.1 "the counter survives an app restart", plus reports, statuses, admin edits and
 * password resets. A restart is simulated by wiping the in-memory store and attaching again.
 */
public class FakeStoreFileTest {
    private static final long STUDENT_ID = 2L;
    private static final long POINT_FSKTM_B1 = 104L;

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private File storeFile;

    @Before
    public void setUp() throws IOException {
        FakeStore.resetForTests();
        storeFile = new File(tmp.newFolder(), "umrefill_store.json");
        FakeStoreFile.attach(storeFile);
    }

    @After
    public void tearDown() {
        FakeStoreFile.detachForTests();
        FakeStore.resetForTests();
    }

    private void restartApp() {
        FakeStoreFile.flushForTests();
        FakeStore.resetForTests();
        FakeStoreFile.attach(storeFile);
    }

    @Test
    public void refillCounterSurvivesRestart() {
        FakeImpactRepository impact = new FakeImpactRepository();
        int before = impact.getRefillCount(STUDENT_ID);
        assertTrue(impact.logRefill(STUDENT_ID, POINT_FSKTM_B1));

        restartApp();

        assertEquals(before + 1, new FakeImpactRepository().getRefillCount(STUDENT_ID));
    }

    @Test
    public void reportAndNewStatusSurviveRestart() {
        FakeRefillPointRepository points = new FakeRefillPointRepository();
        FakeReportRepository reports = new FakeReportRepository(points);
        Report r = new Report();
        r.pointId = POINT_FSKTM_B1;
        r.userId = STUDENT_ID;
        r.status = PointStatus.EMPTY;
        long id = reports.submit(r);
        points.updateStatus(POINT_FSKTM_B1, PointStatus.EMPTY, 1234L);

        restartApp();

        FakeRefillPointRepository pointsAfter = new FakeRefillPointRepository();
        assertEquals(PointStatus.EMPTY, pointsAfter.getPoint(POINT_FSKTM_B1).status);
        assertEquals(1234L, pointsAfter.getPoint(POINT_FSKTM_B1).lastConfirmedAt);
        boolean found = false;
        for (Report saved : new FakeReportRepository(pointsAfter).getOpenReports()) {
            if (saved.reportId == id) found = true;
        }
        assertTrue(found);
    }

    @Test
    public void newIdsDoNotReuseSavedIds() {
        long first = new FakeReportRepository(new FakeRefillPointRepository()).submit(new Report());

        restartApp();

        long second = new FakeReportRepository(new FakeRefillPointRepository()).submit(new Report());
        assertTrue(second > first);
    }

    @Test
    public void passwordResetSurvivesRestart() {
        assertTrue(new FakeUserRepository().resetPassword(
                "student@siswa.um.edu.my", "SK Bukit Damansara", "newpassword1"));

        restartApp();

        FakeUserRepository users = new FakeUserRepository();
        assertNotNull(users.login("student@siswa.um.edu.my", "newpassword1"));
        assertNull(users.login("student@siswa.um.edu.my", "student123"));
    }

    @Test
    public void adminDeleteSurvivesRestart() {
        new FakeRefillPointRepository().deletePoint(POINT_FSKTM_B1);

        restartApp();

        assertNull(new FakeRefillPointRepository().getPoint(POINT_FSKTM_B1));
    }

    @Test
    public void saveFromOlderSeedIsIgnored() throws IOException {
        new FakeRefillPointRepository().updateStatus(POINT_FSKTM_B1, PointStatus.BROKEN, 1L);
        FakeStoreFile.flushForTests();
        // Pretend the file was written by a build whose seed data was different.
        String json = new String(Files.readAllBytes(storeFile.toPath()), StandardCharsets.UTF_8);
        writeFile(json.replaceFirst("\"seedFingerprint\":\"[^\"]*\"", "\"seedFingerprint\":\"old\""));

        FakeStore.resetForTests();
        FakeStoreFile.attach(storeFile);

        assertEquals(PointStatus.WORKING, new FakeRefillPointRepository().getPoint(POINT_FSKTM_B1).status);
    }

    @Test
    public void corruptFileFallsBackToSeed() throws IOException {
        FakeStoreFile.flushForTests();
        writeFile("{ not json");

        FakeStore.resetForTests();
        FakeStoreFile.attach(storeFile);

        assertNotNull(new FakeRefillPointRepository().getPoint(POINT_FSKTM_B1));
        assertNotNull(new FakeUserRepository().login("student@siswa.um.edu.my", "student123"));
    }

    private void writeFile(String content) throws IOException {
        try (Writer w = new FileWriter(storeFile)) {
            w.write(content);
        }
    }
}
