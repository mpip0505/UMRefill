package com.umrefill.app.data.firebase;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;
import com.umrefill.app.data.entity.User;
import com.umrefill.app.data.entity.UserRole;
import com.umrefill.app.data.repo.DataException;
import com.umrefill.app.data.repo.UserRepository;

/**
 * Accounts in Firebase Authentication, which also keeps the login and the password (never stored
 * by the app). Accounts are added in the Firebase console; the app has no sign-up screen.
 *
 * The document users/{uid} holds "role" and "displayName". An account without one is a normal
 * user. Only the console can write it, so nobody can make themselves an admin.
 */
public class FirebaseUserRepository implements UserRepository {
    private static final String PREFS = "umrefill_firebase_user";
    private static final String KEY_UID = "uid";
    private static final String KEY_ROLE = "role";
    private static final String KEY_NAME = "name";

    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final FirebaseRefillPointRepository points;
    /** Role and name of the logged-in account, so a restart doesn't need the network. */
    private final SharedPreferences prefs;

    public FirebaseUserRepository(@NonNull Context context,
                                  @NonNull FirebaseRefillPointRepository points) {
        this.points = points;
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    @Nullable
    @Override
    public User login(@NonNull String email, @NonNull String password) {
        FirebaseUser account;
        try {
            account = FirebaseWait.forResult(
                    auth.signInWithEmailAndPassword(email.trim(), password)).getUser();
        } catch (DataException e) {
            if (e.getCause() instanceof FirebaseAuthInvalidCredentialsException
                    || e.getCause() instanceof FirebaseAuthInvalidUserException) {
                return null; // wrong password, or no such account
            }
            throw e;
        }
        if (account == null) return null;

        String role;
        String name;
        try {
            DocumentSnapshot profile = FirebaseWait.forResult(FirebaseFirestore.getInstance()
                    .collection(FirestoreMapper.USERS).document(account.getUid()).get(Source.SERVER));
            role = UserRole.ADMIN.equals(profile.get("role")) ? UserRole.ADMIN : UserRole.USER;
            Object savedName = profile.get("displayName");
            name = savedName instanceof String ? (String) savedName : "";
        } catch (DataException e) {
            auth.signOut(); // without the role an admin would look like a normal user
            throw e;
        }
        prefs.edit().putString(KEY_UID, account.getUid()).putString(KEY_ROLE, role)
                .putString(KEY_NAME, name).apply();
        if (UserRole.ADMIN.equals(role)) points.uploadSeedIfEmpty();
        return toUser(account, role, name);
    }

    @Override
    public void logout() {
        auth.signOut();
        prefs.edit().clear().apply();
    }

    /** Only knows the logged-in account; the rules don't let the app look up anyone else. */
    @Nullable
    @Override
    public User findByEmail(@NonNull String email) {
        FirebaseUser account = auth.getCurrentUser();
        if (account == null || !email.trim().equalsIgnoreCase(account.getEmail())
                || !account.getUid().equals(prefs.getString(KEY_UID, null))) {
            return null;
        }
        return toUser(account, prefs.getString(KEY_ROLE, UserRole.USER), prefs.getString(KEY_NAME, ""));
    }

    @NonNull
    private static User toUser(@NonNull FirebaseUser account, @NonNull String role, @NonNull String name) {
        User u = new User();
        u.userId = FirestoreMapper.userIdFromUid(account.getUid());
        u.email = account.getEmail() == null ? "" : account.getEmail();
        u.role = role;
        u.displayName = name;
        return u;
    }

    @Override
    public boolean resetsByEmail() {
        return true;
    }

    @Override
    public void sendResetEmail(@NonNull String email) {
        try {
            FirebaseWait.forResult(auth.sendPasswordResetEmail(email.trim()));
        } catch (DataException e) {
            // Don't reveal which emails have an account: the screen says "if an account uses this".
            if (!(e.getCause() instanceof FirebaseAuthInvalidUserException)) throw e;
        }
    }

    @Override
    public long register(@NonNull String email, @NonNull String password, @NonNull String displayName) {
        throw new UnsupportedOperationException("Accounts are added in the Firebase console");
    }

    @Nullable
    @Override
    public String getSecurityQuestion(@NonNull String email) {
        return null; // see resetsByEmail()
    }

    @Override
    public boolean resetPassword(@NonNull String email, @NonNull String securityAnswer,
                                 @NonNull String newPassword) {
        return false; // see resetsByEmail()
    }
}
