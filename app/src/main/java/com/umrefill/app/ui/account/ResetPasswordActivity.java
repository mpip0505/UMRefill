package com.umrefill.app.ui.account;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.constraintlayout.widget.Group;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.umrefill.app.R;
import com.umrefill.app.data.ServiceLocator;
import com.umrefill.app.data.entity.SecurityQuestion;
import com.umrefill.app.data.repo.DataException;
import com.umrefill.app.ui.common.BaseActivity;
import com.umrefill.app.util.AppExecutors;

/**
 * FR1.2: reset a forgotten password.
 *
 * With Firebase, the user gets an emailed link and sets the new password on that page, so only the
 * email box is shown. Without it the app cannot send email, so the user proves who they are by
 * answering the account's security question. On success the password hash and salt are
 * replaced, so the old password stops working. After {@link #MAX_WRONG_ANSWERS} wrong answers
 * the form locks until the screen is opened again.
 */
public class ResetPasswordActivity extends BaseActivity {

    static final int MIN_PASSWORD_LENGTH = 8;
    static final int MAX_WRONG_ANSWERS = 5;

    private static final String STATE_EMAIL = "state_email";
    private static final String STATE_QUESTION = "state_question";
    private static final String STATE_WRONG = "state_wrong";

    private TextInputLayout layoutEmail;
    private TextInputEditText editEmail;
    private Button btnContinue;
    private Group groupStep2;
    private TextView txtQuestion;
    private TextInputLayout layoutAnswer;
    private TextInputEditText editAnswer;
    private TextInputLayout layoutNewPassword;
    private TextInputEditText editNewPassword;
    private TextInputLayout layoutConfirm;
    private TextInputEditText editConfirm;
    private Button btnReset;
    private TextView txtError;

    /** Set once the email is found; step 2 then uses this email. */
    @Nullable
    private String confirmedEmail;
    @Nullable
    private String questionKey;
    private int wrongAnswers = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reset_password);
        setTitle(R.string.title_reset);

        layoutEmail = findViewById(R.id.layoutResetEmail);
        editEmail = findViewById(R.id.editResetEmail);
        btnContinue = findViewById(R.id.btnResetContinue);
        groupStep2 = findViewById(R.id.groupResetStep2);
        txtQuestion = findViewById(R.id.txtSecurityQuestion);
        layoutAnswer = findViewById(R.id.layoutSecurityAnswer);
        editAnswer = findViewById(R.id.editSecurityAnswer);
        layoutNewPassword = findViewById(R.id.layoutNewPassword);
        editNewPassword = findViewById(R.id.editNewPassword);
        layoutConfirm = findViewById(R.id.layoutConfirmPassword);
        editConfirm = findViewById(R.id.editConfirmPassword);
        btnReset = findViewById(R.id.btnResetPassword);
        txtError = findViewById(R.id.txtResetError);

        if (ServiceLocator.users().resetsByEmail()) {
            TextView intro = findViewById(R.id.txtResetIntro);
            intro.setText(R.string.reset_intro_email);
            btnContinue.setText(R.string.btn_send_reset_link);
        }

        btnContinue.setOnClickListener(v -> lookUpEmail());
        btnReset.setOnClickListener(v -> attemptReset());

        if (savedInstanceState != null) {
            wrongAnswers = savedInstanceState.getInt(STATE_WRONG, 0);
            String email = savedInstanceState.getString(STATE_EMAIL);
            String question = savedInstanceState.getString(STATE_QUESTION);
            if (email != null && question != null) showStep2(email, question);
            if (wrongAnswers >= MAX_WRONG_ANSWERS) lockForm();
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_EMAIL, confirmedEmail);
        outState.putString(STATE_QUESTION, questionKey);
        outState.putInt(STATE_WRONG, wrongAnswers);
    }

    private void lookUpEmail() {
        hideError();
        String email = text(editEmail).trim();
        if (email.isEmpty()) {
            layoutEmail.setError(getString(R.string.error_email_required));
            return;
        }
        if (!LoginActivity.isValidUmEmail(email)) {
            layoutEmail.setError(getString(R.string.error_invalid_um_email));
            return;
        }
        layoutEmail.setError(null);
        btnContinue.setEnabled(false);
        if (ServiceLocator.users().resetsByEmail()) {
            sendResetLink(email);
            return;
        }
        AppExecutors.io().execute(() -> {
            String question = ServiceLocator.users().getSecurityQuestion(email);
            AppExecutors.main().execute(() -> {
                if (isFinishing() || isDestroyed()) return;
                btnContinue.setEnabled(true);
                if (question == null) {
                    showError(R.string.error_reset_no_account);
                } else {
                    showStep2(email, question);
                    editAnswer.requestFocus();
                }
            });
        });
    }

    private void sendResetLink(@NonNull String email) {
        AppExecutors.io().execute(() -> {
            boolean sent = true;
            try {
                ServiceLocator.users().sendResetEmail(email);
            } catch (DataException e) {
                sent = false;
            }
            final boolean ok = sent;
            AppExecutors.main().execute(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (ok) {
                    Toast.makeText(this, R.string.reset_link_sent, Toast.LENGTH_LONG).show();
                    finish();
                } else {
                    btnContinue.setEnabled(true);
                    showError(R.string.error_reset_link_failed);
                }
            });
        });
    }

    private void showStep2(@NonNull String email, @NonNull String question) {
        confirmedEmail = email;
        questionKey = question;
        editEmail.setText(email);
        editEmail.setEnabled(false);
        btnContinue.setVisibility(View.GONE);
        txtQuestion.setText(questionText(question));
        groupStep2.setVisibility(View.VISIBLE);
    }

    private void attemptReset() {
        hideError();
        if (confirmedEmail == null || wrongAnswers >= MAX_WRONG_ANSWERS) return;

        String answer = text(editAnswer);
        String newPassword = text(editNewPassword);
        String confirm = text(editConfirm);

        layoutAnswer.setError(answer.trim().isEmpty() ? getString(R.string.error_answer_required) : null);
        @StringRes int passwordError = passwordError(newPassword, confirm);
        layoutNewPassword.setError(passwordError == R.string.error_password_mismatch || passwordError == 0
                ? null : getString(passwordError));
        layoutConfirm.setError(passwordError == R.string.error_password_mismatch
                ? getString(passwordError) : null);
        if (answer.trim().isEmpty() || passwordError != 0) return;

        final String email = confirmedEmail;
        btnReset.setEnabled(false);
        AppExecutors.io().execute(() -> {
            boolean ok = ServiceLocator.users().resetPassword(email, answer, newPassword);
            AppExecutors.main().execute(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (ok) {
                    Toast.makeText(this, R.string.reset_success, Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }
                wrongAnswers++;
                editAnswer.setText(null);
                if (wrongAnswers >= MAX_WRONG_ANSWERS) {
                    lockForm();
                } else {
                    btnReset.setEnabled(true);
                    txtError.setText(getString(R.string.error_reset_wrong_answer,
                            MAX_WRONG_ANSWERS - wrongAnswers));
                    txtError.setVisibility(View.VISIBLE);
                }
            });
        });
    }

    /** Returns 0 when the new password is acceptable, otherwise the error to show. */
    @StringRes
    static int passwordError(@NonNull String newPassword, @NonNull String confirm) {
        if (newPassword.isEmpty()) return R.string.error_password_required;
        if (newPassword.length() < MIN_PASSWORD_LENGTH) return R.string.error_password_too_short;
        if (!newPassword.equals(confirm)) return R.string.error_password_mismatch;
        return 0;
    }

    @StringRes
    static int questionText(@NonNull String key) {
        switch (key) {
            case SecurityQuestion.HOMETOWN:
                return R.string.security_q_hometown;
            case SecurityQuestion.FIRST_PET:
                return R.string.security_q_first_pet;
            case SecurityQuestion.PRIMARY_SCHOOL:
            default:
                return R.string.security_q_primary_school;
        }
    }

    private void lockForm() {
        btnReset.setEnabled(false);
        editAnswer.setEnabled(false);
        editNewPassword.setEnabled(false);
        editConfirm.setEnabled(false);
        showError(R.string.error_reset_locked);
    }

    private void showError(@StringRes int message) {
        txtError.setText(message);
        txtError.setVisibility(View.VISIBLE);
    }

    private void hideError() {
        txtError.setVisibility(View.GONE);
    }

    @NonNull
    private static String text(@NonNull TextInputEditText edit) {
        return edit.getText() != null ? edit.getText().toString() : "";
    }
}
