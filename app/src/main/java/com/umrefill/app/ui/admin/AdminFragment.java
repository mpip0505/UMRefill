package com.umrefill.app.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.umrefill.app.R;
import com.umrefill.app.ai.FaultFlagger;
import com.umrefill.app.data.ServiceLocator;
import com.umrefill.app.data.entity.Faculty;
import com.umrefill.app.data.entity.Floor;
import com.umrefill.app.data.entity.Report;
import com.umrefill.app.data.repo.RefillPointRepository;
import com.umrefill.app.data.repo.ReportRepository;
import com.umrefill.app.util.AppExecutors;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Admin tab (visible to admin accounts only). OWNER: Dev C (reporting and admin). */
public class AdminFragment extends Fragment {

    private TextView txtAdminSummary;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_admin, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        txtAdminSummary = view.findViewById(R.id.txtAdminSummary);
        Button btnReportQueue = view.findViewById(R.id.btnReportQueue);
        Button btnManagePoints = view.findViewById(R.id.btnManagePoints);
        Button btnExportCsv = view.findViewById(R.id.btnExportCsv);

        btnReportQueue.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ReportQueueActivity.class)));
        btnManagePoints.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ManagePointsActivity.class)));
        btnExportCsv.setOnClickListener(v ->
                CsvExporter.exportAndShare(requireContext()));
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshSummary();
    }

    private void refreshSummary() {
        AppExecutors.io().execute(() -> {
            ReportRepository reportRepo = ServiceLocator.reports();
            RefillPointRepository pointRepo = ServiceLocator.refillPoints();

            List<Report> openReports = reportRepo.getOpenReports();
            long now = System.currentTimeMillis();
            Set<Long> checkedPoints = new HashSet<>();
            int likelyFaultyPoints = 0;
            for (Report report : openReports) {
                if (checkedPoints.add(report.pointId)
                        && FaultFlagger.isLikelyFaulty(reportRepo.getReportsForPoint(report.pointId), now)) {
                    likelyFaultyPoints++;
                }
            }

            int totalPoints = 0;
            for (Faculty faculty : pointRepo.getFaculties()) {
                for (Floor floor : pointRepo.getFloors(faculty.facultyId)) {
                    totalPoints += pointRepo.getPoints(floor.floorId).size();
                }
            }

            int openCount = openReports.size();
            int faultyCount = likelyFaultyPoints;
            int pointCount = totalPoints;

            AppExecutors.main().execute(() -> {
                if (!isAdded() || txtAdminSummary == null) {
                    return;
                }
                txtAdminSummary.setText(getString(R.string.admin_summary_format,
                        openCount, faultyCount, pointCount));
            });
        });
    }
}
