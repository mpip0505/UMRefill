package com.umrefill.app.ui.floorguide;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.TextUtils;
import android.text.format.DateUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.snackbar.Snackbar;
import com.umrefill.app.R;
import com.umrefill.app.data.ServiceLocator;
import com.umrefill.app.data.entity.Faculty;
import com.umrefill.app.data.entity.Floor;
import com.umrefill.app.data.entity.PointType;
import com.umrefill.app.data.entity.RefillPoint;
import com.umrefill.app.data.entity.User;
import com.umrefill.app.data.repo.RefillPointRepository;
import com.umrefill.app.ui.account.LoginActivity;
import com.umrefill.app.ui.common.BaseActivity;
import com.umrefill.app.ui.common.StatusStyle;
import com.umrefill.app.ui.report.ReportActivity;
import com.umrefill.app.util.AppExecutors;
import com.umrefill.app.util.Extras;
import com.umrefill.app.util.SessionManager;

/**
 * 05 Point detail (FR3.3). Opened in one tap from a floor-plan pin, the point list, or a QR scan
 * (FR3.4). Open to guests; ReportActivity asks for login itself when "Report status" is tapped.
 * Reloads in onResume() so a report submitted from here shows straight away.
 */
public class PointDetailActivity extends BaseActivity {

    private long pointId;
    @Nullable private RefillPoint point;

    private View groupContent;
    private View txtNotFound;
    private View barActions;
    private TextView txtName;
    private TextView txtWhere;
    private MaterialCardView cardStatus;
    private ImageView imgStatusIcon;
    private TextView txtStatus;
    private TextView txtStatusUpdated;
    private View rowType;
    private View rowLocation;
    private View rowAccessible;
    private View rowLastConfirmed;
    private View rowQrCode;
    private View btnShowOnPlan;
    private MaterialButton btnLogRefill;
    private boolean refillRequestInProgress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_point_detail);
        setTitle(R.string.title_point);
        pointId = getIntent().getLongExtra(Extras.POINT_ID, -1L);

        groupContent = findViewById(R.id.groupDetailContent);
        txtNotFound = findViewById(R.id.txtPointNotFound);
        barActions = findViewById(R.id.barActions);
        txtName = findViewById(R.id.txtPointName);
        txtWhere = findViewById(R.id.txtPointWhere);
        cardStatus = findViewById(R.id.cardStatus);
        imgStatusIcon = findViewById(R.id.imgStatusIcon);
        txtStatus = findViewById(R.id.txtStatus);
        txtStatusUpdated = findViewById(R.id.txtStatusUpdated);
        rowType = findViewById(R.id.rowType);
        rowLocation = findViewById(R.id.rowLocation);
        rowAccessible = findViewById(R.id.rowAccessible);
        rowLastConfirmed = findViewById(R.id.rowLastConfirmed);
        rowQrCode = findViewById(R.id.rowQrCode);
        btnShowOnPlan = findViewById(R.id.btnShowOnPlan);
        btnLogRefill = findViewById(R.id.btnLogRefill);

        ViewCompat.setAccessibilityHeading(txtName, true);
        setRowLabel(rowType, R.string.detail_label_type);
        setRowLabel(rowLocation, R.string.detail_label_location);
        setRowLabel(rowAccessible, R.string.detail_label_accessible);
        setRowLabel(rowLastConfirmed, R.string.detail_label_last_confirmed);
        setRowLabel(rowQrCode, R.string.detail_label_qr_code);

        findViewById(R.id.btnReportStatus).setOnClickListener(v -> openReport());
        btnLogRefill.setOnClickListener(v -> logRefill());
        btnShowOnPlan.setOnClickListener(v -> openFloorPlan());

        // targetSdk 35+ draws edge-to-edge: keep the bottom buttons above the navigation bar.
        int basePadding = barActions.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(barActions, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.navigationBars());
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(),
                    basePadding + bars.bottom);
            return insets;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadPoint();
    }

    private void loadPoint() {
        AppExecutors.io().execute(() -> {
            RefillPointRepository repo = ServiceLocator.refillPoints();
            RefillPoint p = repo.getPoint(pointId);
            Floor floor = p == null ? null : repo.getFloor(p.floorId);
            Faculty faculty = floor == null ? null : findFaculty(repo, floor.facultyId);
            AppExecutors.main().execute(() -> {
                if (isFinishing() || isDestroyed()) return;
                bind(p, floor, faculty);
            });
        });
    }

    @Nullable
    private static Faculty findFaculty(@NonNull RefillPointRepository repo, long facultyId) {
        for (Faculty f : repo.getFaculties()) {
            if (f.facultyId == facultyId) return f;
        }
        return null;
    }

    private void bind(@Nullable RefillPoint p, @Nullable Floor floor, @Nullable Faculty faculty) {
        point = p;
        boolean found = p != null;
        groupContent.setVisibility(found ? View.VISIBLE : View.GONE);
        barActions.setVisibility(found ? View.VISIBLE : View.GONE);
        txtNotFound.setVisibility(found ? View.GONE : View.VISIBLE);
        if (p == null) return;

        txtName.setText(p.name);
        String where = describeWhere(floor, faculty);
        txtWhere.setText(where);
        txtWhere.setVisibility(where.isEmpty() ? View.GONE : View.VISIBLE);

        bindStatus(p);

        setRowValue(rowType, getString(typeLabel(p.type)));
        setRowValue(rowLocation, p.locationNote.isEmpty()
                ? getString(R.string.detail_value_none) : p.locationNote);
        setRowValue(rowAccessible, getString(p.accessible ? R.string.detail_value_yes : R.string.detail_value_no));
        setRowValue(rowLastConfirmed, p.lastConfirmedAt > 0
                ? DateUtils.formatDateTime(this, p.lastConfirmedAt,
                        DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_SHOW_TIME | DateUtils.FORMAT_SHOW_YEAR)
                : getString(R.string.detail_value_never));
        rowQrCode.setVisibility(TextUtils.isEmpty(p.qrCode) ? View.GONE : View.VISIBLE);
        setRowValue(rowQrCode, p.qrCode);

        btnShowOnPlan.setVisibility(floor != null && floor.planImage != null ? View.VISIBLE : View.GONE);
    }

    /** Icon + word + colour, all from StatusStyle (design brief hard rule 3). */
    private void bindStatus(@NonNull RefillPoint p) {
        StatusStyle style = StatusStyle.of(p.status);
        int fg = ContextCompat.getColor(this, style.foreground);
        int bg = ContextCompat.getColor(this, style.background);
        cardStatus.setCardBackgroundColor(bg);
        // Unknown has a white tint, so it relies on the outline (brief: "outlined").
        cardStatus.setStrokeColor(ContextCompat.getColor(this, style.background == R.color.umr_surface_white
                ? R.color.umr_status_unknown_outline : style.background));
        imgStatusIcon.setImageResource(style.icon);
        imgStatusIcon.setImageTintList(ColorStateList.valueOf(fg));
        txtStatus.setText(style.label);
        txtStatus.setTextColor(fg);
        txtStatusUpdated.setTextColor(fg);
        if (p.lastConfirmedAt > 0) {
            CharSequence ago = DateUtils.getRelativeTimeSpanString(p.lastConfirmedAt,
                    System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS);
            txtStatusUpdated.setText(getString(R.string.detail_status_updated_format, ago));
        } else {
            txtStatusUpdated.setText(R.string.detail_status_never_confirmed);
        }
        cardStatus.setContentDescription(getString(R.string.detail_status_content_desc,
                getString(style.label), txtStatusUpdated.getText()));
    }

    @NonNull
    private String describeWhere(@Nullable Floor floor, @Nullable Faculty faculty) {
        StringBuilder sb = new StringBuilder();
        if (faculty != null) sb.append(faculty.shortCode.isEmpty() ? faculty.name : faculty.shortCode);
        if (floor != null) {
            // Some labels already name the building ("Anggerik · Ground Floor"): don't repeat it.
            if (!TextUtils.isEmpty(floor.building) && !floor.label.contains(floor.building)) {
                appendPart(sb, floor.building);
            }
            if (!floor.label.isEmpty()) appendPart(sb, floor.label);
        }
        return sb.toString();
    }

    private static void appendPart(@NonNull StringBuilder sb, @NonNull String part) {
        if (sb.length() > 0) sb.append(" · ");
        sb.append(part);
    }

    @StringRes
    private static int typeLabel(@NonNull String type) {
        if (PointType.COLD.equals(type)) return R.string.filter_type_cold;
        if (PointType.FILTERED.equals(type)) return R.string.filter_type_filtered;
        return R.string.filter_type_normal;
    }

    private static void setRowLabel(@NonNull View row, @StringRes int label) {
        ((TextView) row.findViewById(R.id.txtInfoLabel)).setText(label);
    }

    private static void setRowValue(@NonNull View row, @Nullable CharSequence value) {
        ((TextView) row.findViewById(R.id.txtInfoValue)).setText(value);
    }

    private void openReport() {
        if (point == null) return;
        Intent i = new Intent(this, ReportActivity.class);
        i.putExtra(Extras.POINT_ID, point.pointId);
        startActivity(i);
    }

    /** FR5.1: log one refill here. The repository rejects a repeat within 60 s (issue #10). */
    private void logRefill() {
        if (point == null || refillRequestInProgress) return;

        User currentUser = SessionManager.currentUser();
        if (!SessionManager.isLoggedIn() || currentUser == null) {
            startActivity(new Intent(this, LoginActivity.class));
            return;
        }

        refillRequestInProgress = true;
        btnLogRefill.setEnabled(false);
        final long userId = currentUser.userId;
        final long refillPointId = point.pointId;

        AppExecutors.io().execute(() -> {
            int message;
            try {
                message = ServiceLocator.impact().logRefill(userId, refillPointId)
                        ? R.string.refill_logged_success
                        : R.string.refill_duplicate_rejected;
            } catch (RuntimeException error) {
                message = R.string.refill_logging_failed;
            }
            final int result = message;
            AppExecutors.main().execute(() -> {
                refillRequestInProgress = false;
                if (isFinishing() || isDestroyed()) return;
                btnLogRefill.setEnabled(true);
                Snackbar.make(barActions, result, Snackbar.LENGTH_SHORT)
                        .setAnchorView(barActions)
                        .show();
            });
        });
    }

    private void openFloorPlan() {
        if (point == null) return;
        Intent i = new Intent(this, FloorActivity.class);
        i.putExtra(Extras.FLOOR_ID, point.floorId);
        // Opened from a pin: go back to that floor guide (re-created on this floor) instead of stacking another.
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(i);
    }
}
