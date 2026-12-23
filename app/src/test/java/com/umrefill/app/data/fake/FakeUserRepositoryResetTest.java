package com.umrefill.app.data.fake;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.umrefill.app.data.entity.SecurityQuestion;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/** FR1.2: reset a forgotten password with the account's security question. */
public class FakeUserRepositoryResetTest {
    private static final String STUDENT = "student@siswa.um.edu.my";
    private FakeUserRepository repo;

    @Before
    public void setUp() {
        FakeStore.resetForTests();
        repo = new FakeUserRepository();
    }

    @After
    public void tearDown() {
        FakeStore.resetForTests(); // other tests expect the seeded passwords
    }

    @Test
    public void seededAccountsHaveSecurityQuestions() {
        assertEquals(SecurityQuestion.PRIMARY_SCHOOL, repo.getSecurityQuestion(STUDENT));
        assertEquals(SecurityQuestion.HOMETOWN, repo.getSecurityQuestion("ADMIN@um.edu.my"));
    }

    @Test
    public void unknownEmailHasNoQuestionAndCannotReset() {
        assertNull(repo.getSecurityQuestion("nobody@um.edu.my"));
        assertFalse(repo.resetPassword("nobody@um.edu.my", "anything", "newpassword1"));
    }

    @Test
    public void wrongAnswerChangesNothing() {
        assertFalse(repo.resetPassword(STUDENT, "SK Wrong School", "newpassword1"));
        assertNotNull(repo.login(STUDENT, "student123"));
        assertNull(repo.login(STUDENT, "newpassword1"));
    }

    @Test
    public void rightAnswerSetsNewPasswordAndOldOneStopsWorking() {
        // Case and extra spaces don't matter.
        assertTrue(repo.resetPassword(STUDENT, "  sk   bukit DAMANSARA ", "newpassword1"));
        assertNotNull(repo.login(STUDENT, "newpassword1"));
        assertNull(repo.login(STUDENT, "student123"));
    }
}
