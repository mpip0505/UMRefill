package com.umrefill.app.ui.impact;

import android.content.Intent;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.umrefill.app.R;
import com.umrefill.app.data.ServiceLocator;
import com.umrefill.app.data.entity.User;
import com.umrefill.app.ui.account.LoginActivity;
import com.umrefill.app.util.AppExecutors;
import com.umrefill.app.util.ImpactStats;
import com.umrefill.app.util.SessionManager;

import java.util.LinkedHashMap;
import java.util.Map;

/** Impact tab. OWNER: Member 4 / Issue #10 (FR5.1 and FR5.2). */
public class ImpactFragment extends Fragment {

    private TextView txtLoading;
    private TextView txtError;
    private MaterialCardView cardPersonalStats;
    private TextView txtMyRefills;
    private TextView txtPlasticBottles;
    private MaterialCardView cardGuestLogin;
    private LinearLayout layoutFacultyTotals;
    private TextView txtNoRefillRecords;
    private TextView txtCampusTotal;
    private long refreshGeneration;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_impact, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        txtLoading = view.findViewById(R.id.txtImpactLoading);
        txtError = view.findViewById(R.id.txtImpactError);
        cardPersonalStats = view.findViewById(R.id.cardPersonalStats);
        txtMyRefills = view.findViewById(R.id.txtMyRefills);
        txtPlasticBottles = view.findViewById(R.id.txtPlasticBottles);
        cardGuestLogin = view.findViewById(R.id.cardGuestLogin);
        layoutFacultyTotals = view.findViewById(R.id.layoutFacultyTotals);
        txtNoRefillRecords = view.findViewById(R.id.txtNoRefillRecords);
        txtCampusTotal = view.findViewById(R.id.txtCampusTotal);

        MaterialButton btnLogin = view.findViewById(R.id.btnImpactLogin);
        btnLogin.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), LoginActivity.class)));
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshStats();
    }

    @Override
    public void onDestroyView() {
        refreshGeneration++;
        super.onDestroyView();
    }

    private void refreshStats() {
        if (!isAdded() || getView() == null) {
            return;
        }

        final long generation = ++refreshGeneration;
        final User currentUser = SessionManager.currentUser();
        final boolean loggedIn = currentUser != null && SessionManager.isLoggedIn();
        final long userId = loggedIn ? currentUser.userId : -1L;

        txtLoading.setVisibility(View.VISIBLE);
        txtError.setVisibility(View.GONE);
        cardPersonalStats.setVisibility(loggedIn ? View.VISIBLE : View.GONE);
        cardGuestLogin.setVisibility(loggedIn ? View.GONE : View.VISIBLE);

        AppExecutors.io().execute(() -> {
            try {
                int refillCount = loggedIn
                        ? ServiceLocator.impact().getRefillCount(userId)
                        : 0;
                Map<String, Integer> facultyTotals =
                        ServiceLocator.impact().getRefillTotalsByFaculty();

                final int safeRefillCount = ImpactStats.calculateBottleCount(refillCount);
                final LinkedHashMap<String, Integer> sortedTotals =
                        ImpactStats.sortFacultyTotals(facultyTotals);
                final int campusTotal = ImpactStats.calculateCampusTotal(sortedTotals);

                AppExecutors.main().execute(() -> {
                    if (!isAdded() || getView() == null || generation != refreshGeneration) {
                        return;
                    }
                    txtLoading.setVisibility(View.GONE);
                    txtError.setVisibility(View.GONE);

                    if (loggedIn) {
                        txtMyRefills.setText(String.valueOf(safeRefillCount));
                        txtPlasticBottles.setText(String.valueOf(safeRefillCount));
                    }
                    renderFacultyTotals(sortedTotals, campusTotal);
                });
            } catch (RuntimeException error) {
                AppExecutors.main().execute(() -> {
                    if (!isAdded() || getView() == null || generation != refreshGeneration) {
                        return;
                    }
                    txtLoading.setVisibility(View.GONE);
                    txtError.setVisibility(View.VISIBLE);
                    txtNoRefillRecords.setVisibility(View.GONE);
                    layoutFacultyTotals.removeAllViews();
                    txtCampusTotal.setText(getString(R.string.impact_campus_total_format, 0));
                });
            }
        });
    }

    private void renderFacultyTotals(@NonNull Map<String, Integer> sortedTotals,
                                     int campusTotal) {
        layoutFacultyTotals.removeAllViews();

        if (sortedTotals.isEmpty()) {
            txtNoRefillRecords.setVisibility(View.VISIBLE);
        } else {
            txtNoRefillRecords.setVisibility(View.GONE);
            int verticalPadding = Math.round(TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP, 8, getResources().getDisplayMetrics()));
            for (Map.Entry<String, Integer> entry : sortedTotals.entrySet()) {
                TextView row = new TextView(requireContext());
                row.setText(getString(R.string.impact_faculty_count_format,
                        entry.getKey(), entry.getValue()));
                row.setPadding(0, verticalPadding, 0, verticalPadding);
                layoutFacultyTotals.addView(row);
            }
        }
        txtCampusTotal.setText(getString(R.string.impact_campus_total_format, campusTotal));
    }
}
