package com.umrefill.app.ui.admin;

import android.content.Context;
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
import com.umrefill.app.ai.UrgencyModel;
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
    private Button btnUrgentReports;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_admin, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        txtAdminSummary = view.findViewById(R.id.txtAdminSummary);
        btnUrgentReports = view.findViewById(R.id.btnUrgentReports);
        Button btnReportQueue = view.findViewById(R.id.btnReportQueue);
        Button btnManagePoints = view.findViewById(R.id.btnManagePoints);
        Button btnExportCsv = view.findViewById(R.id.btnExportCsv);

        View.OnClickListener openQueue = v ->
                startActivity(new Intent(requireContext(), ReportQueueActivity.class));
        btnReportQueue.setOnClickListener(openQueue);
        btnUrgentReports.setOnClickListener(openQueue); // the queue lists urgent reports first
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
        Context appContext = requireContext().getApplicationContext();
        AppExecutors.io().execute(() -> {
            ReportRepository reportRepo = ServiceLocator.reports();
            RefillPointRepository pointRepo = ServiceLocator.refillPoints();

            List<Report> openReports = reportRepo.getOpenReports();
            long now = System.currentTimeMillis();
            Set<Long> checkedPoints = new HashSet<>();
            int likelyFaultyPoints = 0;
            UrgencyModel urgencyModel = UrgencyModel.get(appContext);
            int urgentReports = 0;
            for (Report report : openReports) {
                UrgencyModel.Result urgency = urgencyModel == null ? null : urgencyModel.rate(report.note);
                if (urgency != null && urgency.level == UrgencyModel.Level.URGENT) {
                    urgentReports++;
                }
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
            int urgentCount = urgentReports;

            AppExecutors.main().execute(() -> {
                if (!isAdded() || txtAdminSummary == null) {
                    return;
                }
                txtAdminSummary.setText(getString(R.string.admin_summary_format,
                        openCount, faultyCount, pointCount));
                btnUrgentReports.setVisibility(urgentCount > 0 ? View.VISIBLE : View.GONE);
                btnUrgentReports.setText(getString(R.string.admin_urgent_format, urgentCount));
            });
        });
    }
}
