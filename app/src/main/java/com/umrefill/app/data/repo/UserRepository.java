package com.umrefill.app.data.repo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.umrefill.app.data.entity.User;

/** Local accounts (Module 1). Blocking methods: see RefillPointRepository. */
public interface UserRepository {
    /** Returns the user if the email and password match, otherwise null. */
    @Nullable User login(@NonNull String email, @NonNull String password);

    /** Returns the new userId, or -1 if the email is already registered. */
    long register(@NonNull String email, @NonNull String password, @NonNull String displayName);

    /**
     * FR1.2: the {@link com.umrefill.app.data.entity.SecurityQuestion} key for this account,
     * or null if no account has this email or it has no security question.
     */
    @Nullable String getSecurityQuestion(@NonNull String email);

    /**
     * FR1.2: sets a new password only when the security answer matches, so the old password
     * stops working. Returns false (and changes nothing) for an unknown email or a wrong answer.
     */
    boolean resetPassword(@NonNull String email, @NonNull String securityAnswer, @NonNull String newPassword);

    @Nullable User findByEmail(@NonNull String email);
}
