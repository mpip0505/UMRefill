package com.umrefill.app.data.repo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.umrefill.app.data.entity.User;

/**
 * Accounts (Module 1). Blocking methods: call them off the main thread, except
 * {@link #findByEmail}, {@link #logout} and {@link #resetsByEmail}.
 */
public interface UserRepository {
    /**
     * Returns the user if the email and password match, otherwise null.
     * Throws {@link DataException} when the server can't be reached.
     */
    @Nullable User login(@NonNull String email, @NonNull String password);

    /** Returns the new userId, or -1 if the email is already registered. */
    long register(@NonNull String email, @NonNull String password, @NonNull String displayName);

    /** Forget the logged-in account. Only the server version has something to do here. */
    default void logout() {}

    /**
     * FR1.2: true when a password is reset with an emailed link ({@link #sendResetEmail}),
     * false when it is reset in the app with a security question.
     */
    default boolean resetsByEmail() {
        return false;
    }

    /** FR1.2: emails a reset link. Throws {@link DataException} if it could not be sent. */
    default void sendResetEmail(@NonNull String email) {
        throw new UnsupportedOperationException();
    }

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
