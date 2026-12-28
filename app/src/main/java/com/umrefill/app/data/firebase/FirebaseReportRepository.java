package com.umrefill.app.data.firebase;

import android.util.Log;

import androidx.annotation.NonNull;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;
import com.umrefill.app.data.entity.Report;
import com.umrefill.app.data.repo.DataException;
import com.umrefill.app.data.repo.RefillPointRepository;
import com.umrefill.app.data.repo.ReportRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Reports shared by all phones. The rules let any UM account add one, but only admins read them.
 *
 * {@link #getOpenReports()} downloads the reports; {@link #getReportsForPoint} then answers from
 * that copy, because the admin screens call it once per point right after.
 */
public class FirebaseReportRepository implements ReportRepository {
    private static final String TAG = "UMRefill-Firebase";

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final RefillPointRepository points;

    /** Newest first. Replaced as a whole, never edited. */
    @NonNull
    private volatile List<Report> downloaded = Collections.emptyList();

    public FirebaseReportRepository(@NonNull RefillPointRepository points) {
        this.points = points;
    }

    private CollectionReference collection() {
        return db.collection(FirestoreMapper.REPORTS);
    }

    @Override
    public long submit(@NonNull Report report) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) throw new DataException("Not logged in", null);
        report.reportId = FirestoreMapper.newId();
        if (report.createdAt == 0) report.createdAt = System.currentTimeMillis();
        FirebaseWait.forWrite(collection().document(String.valueOf(report.reportId))
                .set(FirestoreMapper.reportToMap(report, user.getUid())));
        return report.reportId;
    }

    @NonNull
    @Override
    public List<Report> getOpenReports() {
        try {
            List<Report> fresh = new ArrayList<>();
            for (DocumentSnapshot doc : FirebaseWait.forResult(collection().get()).getDocuments()) {
                Report r = doc.getData() == null ? null : FirestoreMapper.reportFromMap(doc.getData());
                if (r != null) fresh.add(r);
            }
            Collections.sort(fresh, (a, b) -> Long.compare(b.createdAt, a.createdAt));
            downloaded = Collections.unmodifiableList(fresh);
        } catch (DataException e) {
            Log.w(TAG, "Showing the last downloaded reports", e);
        }
        List<Report> open = new ArrayList<>();
        for (Report r : downloaded) {
            if (!r.resolved) open.add(r);
        }
        return open;
    }

    @NonNull
    @Override
    public List<Report> getReportsForPoint(long pointId) {
        List<Report> result = new ArrayList<>();
        for (Report r : downloaded) {
            if (r.pointId == pointId) result.add(r);
        }
        return result;
    }

    @Override
    public void resolve(long reportId, long adminUserId, @NonNull String newPointStatus) {
        WriteBatch batch = db.batch();
        batch.update(collection().document(String.valueOf(reportId)),
                "resolved", true, "resolvedBy", adminUserId);
        long pointId = 0;
        for (Report r : downloaded) {
            if (r.reportId == reportId) pointId = r.pointId;
        }
        // A deleted point has no status to change, but its report must still be closable.
        if (points.getPoint(pointId) != null) {
            batch.update(db.collection(FirestoreMapper.POINTS).document(String.valueOf(pointId)),
                    "status", newPointStatus, "lastConfirmedAt", System.currentTimeMillis());
        }
        FirebaseWait.forWrite(batch.commit());
    }
}
