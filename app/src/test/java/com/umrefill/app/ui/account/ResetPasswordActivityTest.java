package com.umrefill.app.ui.account;

import static org.junit.Assert.assertEquals;

import com.umrefill.app.R;
import com.umrefill.app.data.entity.SecurityQuestion;

import org.junit.Test;

/** FR1.2 form rules. */
public class ResetPasswordActivityTest {

    @Test
    public void passwordRules() {
        assertEquals(R.string.error_password_required, ResetPasswordActivity.passwordError("", ""));
        assertEquals(R.string.error_password_too_short, ResetPasswordActivity.passwordError("short1", "short1"));
        assertEquals(R.string.error_password_mismatch, ResetPasswordActivity.passwordError("longenough", "different1"));
        assertEquals(0, ResetPasswordActivity.passwordError("longenough", "longenough"));
    }

    @Test
    public void everyQuestionHasText() {
        assertEquals(R.string.security_q_hometown, ResetPasswordActivity.questionText(SecurityQuestion.HOMETOWN));
        assertEquals(R.string.security_q_first_pet, ResetPasswordActivity.questionText(SecurityQuestion.FIRST_PET));
        assertEquals(R.string.security_q_primary_school,
                ResetPasswordActivity.questionText(SecurityQuestion.PRIMARY_SCHOOL));
    }
}
