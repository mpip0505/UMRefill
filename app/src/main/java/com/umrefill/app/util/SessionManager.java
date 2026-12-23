package com.umrefill.app.util;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.umrefill.app.data.ServiceLocator;
import com.umrefill.app.data.entity.User;
import com.umrefill.app.data.entity.UserRole;

/**
 * Who is logged in. The email of the logged-in account is kept in SharedPreferences, so the
 * login survives an app restart; the User itself is looked up again from the repository.
 * Only the email is stored, never the password.
 *
 * Without {@link #init(Context)} (plain JUnit tests) the session lives in memory only.
 */
public final class SessionManager {
    private static final String PREFS = "umrefill_session";
    private static final String KEY_EMAIL = "email";

    @Nullable
    private static User currentUser;
    @Nullable
    private static SharedPreferences prefs;
    private static boolean restored = false;

    private SessionManager() {}

    /** Call once at app start (UMRefillApp), after the data store is ready. */
    public static synchronized void init(@NonNull Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        restored = false;
    }

    public static synchronized void login(@NonNull User user) {
        currentUser = user;
        restored = true;
        if (prefs != null) prefs.edit().putString(KEY_EMAIL, user.email).apply();
    }

    public static synchronized void logout() {
        currentUser = null;
        restored = true;
        if (prefs != null) prefs.edit().remove(KEY_EMAIL).apply();
    }

    @Nullable
    public static synchronized User currentUser() {
        if (!restored) {
            restored = true;
            String email = prefs != null ? prefs.getString(KEY_EMAIL, null) : null;
            if (email != null) {
                currentUser = ServiceLocator.users().findByEmail(email);
                // The account is gone (e.g. the seed changed): forget the stale login.
                if (currentUser == null) prefs.edit().remove(KEY_EMAIL).apply();
            }
        }
        return currentUser;
    }

    public static boolean isLoggedIn() {
        return currentUser() != null;
    }

    public static boolean isAdmin() {
        User u = currentUser();
        return u != null && UserRole.ADMIN.equals(u.role);
    }
}
