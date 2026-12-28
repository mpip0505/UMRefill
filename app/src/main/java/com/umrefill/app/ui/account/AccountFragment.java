package com.umrefill.app.ui.account;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.umrefill.app.R;
import com.umrefill.app.data.ServiceLocator;
import com.umrefill.app.data.entity.User;
import com.umrefill.app.data.entity.UserRole;
import com.umrefill.app.data.repo.DataException;
import com.umrefill.app.ui.welcome.WelcomeActivity;
import com.umrefill.app.util.AppExecutors;
import com.umrefill.app.util.SessionManager;

/**
 * Account tab (Module 1: FR1.1, FR1.3).
 * Shows who is logged in and their role, with Log in and Log out buttons.
 * OWNER: Dev D (accounts and impact).
 */
public class AccountFragment extends Fragment {

    private TextView txtUserName;
    private TextView txtUserEmail;
    private TextView txtUserRole;
    private Button btnLogin;
    private Button btnLogout;
    private Button btnTempStudent;
    private Button btnTempAdmin;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_account, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        txtUserName = view.findViewById(R.id.txtUserName);
        txtUserEmail = view.findViewById(R.id.txtUserEmail);
        txtUserRole = view.findViewById(R.id.txtUserRole);
        btnLogin = view.findViewById(R.id.btnLogin);
        btnLogout = view.findViewById(R.id.btnLogout);
        btnTempStudent = view.findViewById(R.id.btnTempStudent);
        btnTempAdmin = view.findViewById(R.id.btnTempAdmin);

        btnLogin.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), LoginActivity.class)));
        btnLogout.setOnClickListener(v -> logout());

        // TEMP: lets other devs test logged-in and admin screens before login is built.
        btnTempStudent.setOnClickListener(v ->
                tempLogin("student@siswa.um.edu.my", "student123"));
        btnTempAdmin.setOnClickListener(v ->
                tempLogin("admin@um.edu.my", "admin123"));
    }

    @Override
    public void onResume() {
        super.onResume();
        updateUi();
    }

    private void updateUi() {
        User user = SessionManager.currentUser();
        if (user != null) {
            String name = user.displayName != null && !user.displayName.trim().isEmpty()
                    ? user.displayName
                    : user.email;
            txtUserName.setText(name);
            txtUserEmail.setText(user.email);
            String roleText = formatRole(user.role);
            txtUserRole.setText(getString(R.string.account_role_format, roleText));
            txtUserRole.setVisibility(View.VISIBLE);

            btnLogin.setVisibility(View.GONE);
            btnLogout.setVisibility(View.VISIBLE);
        } else {
            txtUserName.setText(R.string.account_guest);
            txtUserEmail.setText(R.string.account_not_logged_in);
            txtUserRole.setVisibility(View.GONE);

            btnLogin.setVisibility(View.VISIBLE);
            btnLogout.setVisibility(View.GONE);
        }
    }

    private String formatRole(String role) {
        int resId = getRoleStringRes(role);
        return resId != 0 ? getString(resId) : (role != null ? role : "");
    }

    static int getRoleStringRes(String role) {
        if (UserRole.ADMIN.equalsIgnoreCase(role)) {
            return R.string.role_admin;
        } else if (UserRole.USER.equalsIgnoreCase(role)) {
            return R.string.role_user;
        }
        return 0;
    }

    private void logout() {
        SessionManager.logout();
        startActivity(new Intent(requireContext(), WelcomeActivity.class));
        requireActivity().finish();
    }

    private void tempLogin(String email, String password) {
        AppExecutors.io().execute(() -> {
            User user = null;
            int error = R.string.error_login_failed;
            try {
                user = ServiceLocator.users().login(email, password);
            } catch (DataException e) {
                error = R.string.error_no_connection;
            }
            final User found = user;
            final int message = error;
            AppExecutors.main().execute(() -> {
                if (found != null) SessionManager.login(found);
                if (!isAdded()) return;
                if (found != null) {
                    requireActivity().recreate(); // refreshes the Admin tab visibility
                } else {
                    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                }
            });
        });
    }
}
