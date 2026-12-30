package com.umrefill.app.ui.admin;

import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.umrefill.app.R;
import com.umrefill.app.ai.FaultFlagger;
import com.umrefill.app.ai.UrgencyModel;
import com.umrefill.app.data.ServiceLocator;
import com.umrefill.app.data.entity.Faculty;
import com.umrefill.app.data.entity.Floor;
import com.umrefill.app.data.entity.PointStatus;
import com.umrefill.app.data.entity.RefillPoint;
import com.umrefill.app.data.entity.Report;
import com.umrefill.app.data.entity.User;
import com.umrefill.app.data.repo.DataException;
import com.umrefill.app.data.repo.RefillPointRepository;
import com.umrefill.app.data.repo.ReportRepository;
import com.umrefill.app.ui.common.BaseActivity;
import com.umrefill.app.util.AppExecutors;
import com.umrefill.app.util.SessionManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * FR4.3, FR6.3 & FR6.4: Lists open reports, most important first (see sortQueueItems),
 * letting admins mark points fixed or out of service.
 * OWNER: Dev C (reporting and admin).
 */
public class ReportQueueActivity extends BaseActivity {

    private RecyclerView recyclerReports;
    private TextView txtEmptyQueue;
    private ReportQueueAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report_queue);
        setTitle(R.string.title_report_queue);

        recyclerReports = findViewById(R.id.recyclerReports);
        txtEmptyQueue = findViewById(R.id.txtEmptyQueue);

        adapter = new ReportQueueAdapter(new ReportQueueAdapter.ActionListener() {
            @Override
            public void onMarkFixed(@NonNull Report report) {
                resolveReport(report, PointStatus.WORKING, R.string.msg_marked_fixed);
            }

            @Override
            public void onMarkOutOfService(@NonNull Report report) {
                resolveReport(report, PointStatus.OUT_OF_SERVICE, R.string.msg_marked_out_of_service);
            }
        });

        recyclerReports.setLayoutManager(new LinearLayoutManager(this));
        recyclerReports.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadOpenReports();
    }

    private void loadOpenReports() {
        AppExecutors.io().execute(() -> {
            ReportRepository reportRepo = ServiceLocator.reports();
            RefillPointRepository pointRepo = ServiceLocator.refillPoints();

            Map<Long, String> facultyCodes = new HashMap<>();
            for (Faculty f : pointRepo.getFaculties()) {
                facultyCodes.put(f.facultyId, f.shortCode);
            }

            List<Report> openReports = reportRepo.getOpenReports();
            long now = System.currentTimeMillis();

            UrgencyModel urgencyModel = UrgencyModel.get(this);
            Map<Long, Boolean> likelyFaultyCache = new HashMap<>();
            Map<Long, RefillPoint> pointCache = new HashMap<>();
            Map<Long, Floor> floorCache = new HashMap<>();

            List<QueueItem> items = new ArrayList<>();
            for (Report report : openReports) {
                Boolean flagged = likelyFaultyCache.get(report.pointId);
                if (flagged == null) {
                    flagged = FaultFlagger.isLikelyFaulty(
                            reportRepo.getReportsForPoint(report.pointId), now);
                    likelyFaultyCache.put(report.pointId, flagged);
                }

                RefillPoint point = pointCache.get(report.pointId);
                if (point == null && !pointCache.containsKey(report.pointId)) {
                    point = pointRepo.getPoint(report.pointId);
                    pointCache.put(report.pointId, point);
                }

                String pointName = point != null
                        ? point.name
                        : getString(R.string.report_location_unknown);
                String location = "";
                if (point != null) {
                    Floor floor = floorCache.get(point.floorId);
                    if (floor == null && !floorCache.containsKey(point.floorId)) {
                        floor = pointRepo.getFloor(point.floorId);
                        floorCache.put(point.floorId, floor);
                    }
                    if (floor != null) {
                        String code = facultyCodes.get(floor.facultyId);
                        location = code != null ? code + " · " + floor.fullLabel() : floor.fullLabel();
                    }
                }

                items.add(new QueueItem(report, pointName, location, flagged,
                        urgencyModel == null ? null : urgencyModel.rate(report.note)));
            }

            sortQueueItems(items);

            AppExecutors.main().execute(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                adapter.submit(items);
                boolean empty = items.isEmpty();
                txtEmptyQueue.setVisibility(empty ? View.VISIBLE : View.GONE);
                recyclerReports.setVisibility(empty ? View.GONE : View.VISIBLE);
            });
        });
    }

    private void showSaveFailed() {
        AppExecutors.main().execute(() -> {
            if (!isFinishing() && !isDestroyed()) toast(R.string.error_save_failed);
        });
    }

    private void resolveReport(@NonNull Report report, @NonNull String newStatus, @StringRes int toastRes) {
        User current = SessionManager.currentUser();
        long adminId = current != null ? current.userId : 1L;

        AppExecutors.io().execute(() -> {
            try {
                ServiceLocator.reports().resolve(report.reportId, adminId, newStatus);
            } catch (DataException e) {
                showSaveFailed();
                return;
            }
            AppExecutors.main().execute(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                toast(toastRes);
                loadOpenReports();
            });
        });
    }

    /**
     * Order: urgent notes (safety), "likely faulty" points, high, medium or not rated, low.
     * Newest first within each group.
     */
    static void sortQueueItems(@NonNull List<QueueItem> items) {
        Collections.sort(items, (a, b) -> {
            int groupCompare = Integer.compare(sortGroup(a), sortGroup(b));
            if (groupCompare != 0) {
                return groupCompare;
            }
            return Long.compare(b.report.createdAt, a.report.createdAt);
        });
    }

    private static int sortGroup(@NonNull QueueItem item) {
        UrgencyModel.Level level = item.urgency == null
                ? UrgencyModel.Level.MEDIUM : item.urgency.level;
        if (level == UrgencyModel.Level.URGENT) return 0;
        if (item.likelyFaulty) return 1;
        if (level == UrgencyModel.Level.HIGH) return 2;
        return level == UrgencyModel.Level.MEDIUM ? 3 : 4;
    }

    static final class QueueItem {
        final Report report;
        final String pointName;
        final String locationLabel;
        final boolean likelyFaulty;
        /** FR6.4 rating of the note, null if there is no note to rate. */
        @Nullable final UrgencyModel.Result urgency;

        QueueItem(@NonNull Report report, @NonNull String pointName,
                  @NonNull String locationLabel, boolean likelyFaulty,
                  @Nullable UrgencyModel.Result urgency) {
            this.report = report;
            this.pointName = pointName;
            this.locationLabel = locationLabel;
            this.likelyFaulty = likelyFaulty;
            this.urgency = urgency;
        }
    }

    private static final class ReportQueueAdapter extends RecyclerView.Adapter<ReportQueueAdapter.Holder> {

        interface ActionListener {
            void onMarkFixed(@NonNull Report report);
            void onMarkOutOfService(@NonNull Report report);
        }

        private final List<QueueItem> items = new ArrayList<>();
        private final ActionListener listener;

        ReportQueueAdapter(@NonNull ActionListener listener) {
            this.listener = listener;
        }

        void submit(@NonNull List<QueueItem> newItems) {
            items.clear();
            items.addAll(newItems);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_report_queue, parent, false);
            return new Holder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            QueueItem item = items.get(position);
            Report report = item.report;

            holder.txtPointName.setText(item.pointName);
            holder.txtLikelyFaultyBadge.setVisibility(item.likelyFaulty ? View.VISIBLE : View.GONE);

            if (item.locationLabel.isEmpty()) {
                holder.txtLocation.setVisibility(View.GONE);
            } else {
                holder.txtLocation.setVisibility(View.VISIBLE);
                holder.txtLocation.setText(item.locationLabel);
            }

            holder.txtStatusBadge.setText(AdminUiHelper.getStatusLabelRes(report.status));
            holder.txtStatusBadge.setBackgroundColor(ContextCompat.getColor(
                    holder.itemView.getContext(), AdminUiHelper.getStatusBgColorRes(report.status)));
            holder.txtStatusBadge.setTextColor(ContextCompat.getColor(
                    holder.itemView.getContext(), AdminUiHelper.getStatusTextColorRes(report.status)));

            CharSequence relativeTime = DateUtils.getRelativeTimeSpanString(
                    report.createdAt, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS);
            holder.txtTimestamp.setText(relativeTime);

            if (report.note != null && !report.note.trim().isEmpty()) {
                holder.txtNote.setText(report.note.trim());
            } else {
                holder.txtNote.setText(R.string.report_no_note);
            }

            AdminUiHelper.bindUrgency(item.urgency, (MaterialCardView) holder.itemView,
                    holder.txtUrgencyBadge, holder.txtUrgencyReason);

            holder.btnMarkFixed.setOnClickListener(v -> listener.onMarkFixed(report));
            holder.btnOutOfService.setOnClickListener(v -> listener.onMarkOutOfService(report));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static final class Holder extends RecyclerView.ViewHolder {
            final TextView txtPointName;
            final TextView txtLikelyFaultyBadge;
            final TextView txtLocation;
            final TextView txtStatusBadge;
            final TextView txtTimestamp;
            final TextView txtNote;
            final TextView txtUrgencyBadge;
            final TextView txtUrgencyReason;
            final Button btnMarkFixed;
            final Button btnOutOfService;

            Holder(@NonNull View itemView) {
                super(itemView);
                txtPointName = itemView.findViewById(R.id.txtPointName);
                txtLikelyFaultyBadge = itemView.findViewById(R.id.txtLikelyFaultyBadge);
                txtLocation = itemView.findViewById(R.id.txtLocation);
                txtStatusBadge = itemView.findViewById(R.id.txtStatusBadge);
                txtTimestamp = itemView.findViewById(R.id.txtTimestamp);
                txtNote = itemView.findViewById(R.id.txtNote);
                txtUrgencyBadge = itemView.findViewById(R.id.txtUrgencyBadge);
                txtUrgencyReason = itemView.findViewById(R.id.txtUrgencyReason);
                btnMarkFixed = itemView.findViewById(R.id.btnMarkFixed);
                btnOutOfService = itemView.findViewById(R.id.btnOutOfService);
            }
        }
    }
}
