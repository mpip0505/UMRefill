package com.umrefill.app.ui.home;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.umrefill.app.R;
import com.umrefill.app.data.ServiceLocator;
import com.umrefill.app.data.entity.Faculty;
import com.umrefill.app.data.entity.Floor;
import com.umrefill.app.data.entity.PointStatus;
import com.umrefill.app.data.entity.RefillPoint;
import com.umrefill.app.data.repo.RefillPointRepository;
import com.umrefill.app.ui.browse.FacultyListActivity;
import com.umrefill.app.ui.common.LivePoints;
import com.umrefill.app.ui.common.StatusStyle;

/** Home tab: two big buttons, scan a QR code to report (FR3.4, FR4.1) and the faculty list (FR2.1). */
public class HomeFragment extends Fragment {
    private TextView txtBadge;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        txtBadge = view.findViewById(R.id.txtBadge);
        view.findViewById(R.id.cardScan).setOnClickListener(v -> {
            BottomNavigationView nav = requireActivity().findViewById(R.id.bottomNav);
            nav.setSelectedItemId(R.id.nav_scan);
        });
        view.findViewById(R.id.cardFaculties).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), FacultyListActivity.class)));
        LivePoints.observe(getViewLifecycleOwner(), this::showWorkingCount);
    }

    /** Recounts on every return, because a report may have changed a status. */
    @Override
    public void onResume() {
        super.onResume();
        showWorkingCount();
    }

    private void showWorkingCount() {
        RefillPointRepository repo = ServiceLocator.refillPoints();
        int working = 0;
        int total = 0;
        for (Faculty faculty : repo.getFaculties()) {
            for (Floor floor : repo.getFloors(faculty.facultyId)) {
                for (RefillPoint point : repo.getPoints(floor.floorId)) {
                    total++;
                    if (PointStatus.WORKING.equals(point.status)) working++;
                }
            }
        }
        txtBadge.setVisibility(total > 0 ? View.VISIBLE : View.GONE);
        StatusStyle.applyBadge(txtBadge, working > 0 ? PointStatus.WORKING : PointStatus.BROKEN);
        txtBadge.setText(getString(R.string.points_working_format, working, total));
    }
}
