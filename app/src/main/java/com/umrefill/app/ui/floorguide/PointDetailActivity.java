package com.umrefill.app.ui.floorguide;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.umrefill.app.R;
import com.umrefill.app.data.ServiceLocator;
import com.umrefill.app.data.entity.User;
import com.umrefill.app.ui.account.LoginActivity;
import com.umrefill.app.ui.common.BaseActivity;
import com.umrefill.app.ui.common.Placeholder;
import com.umrefill.app.ui.report.ReportActivity;
import com.umrefill.app.util.AppExecutors;
import com.umrefill.app.util.Extras;
import com.umrefill.app.util.SessionManager;

/** OWNER: Dev B (floor guide and QR). Opened from a pin, the list, or a QR scan. */
public class PointDetailActivity extends BaseActivity {

    private boolean refillRequestInProgress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_point_detail);
        setTitle(R.string.title_point);
        long pointId = getIntent().getLongExtra(Extras.POINT_ID, -1);

        View root = findViewById(android.R.id.content);
        MaterialButton btnLogRefill = findViewById(R.id.btnLogRefill);
        btnLogRefill.setOnClickListener(v -> logRefill(pointId));

        Placeholder.show(root, "TODO Dev B\n"
                + "FR3.3: show the point's type, status and last-confirmed date (repo.getPoint(pointId)).\n"
                + "'Report status' button -> ReportActivity (login needed: SessionManager.isLoggedIn()).\n"
                + "'I refilled here' button -> ServiceLocator.impact().logRefill(...) (FR5.1).\n"
                + "Reload in onResume() so a new report shows straight away.");

        Placeholder.shortcut(root, 1, "Report status (temp)", v -> {
            Intent i = new Intent(this, ReportActivity.class);
            i.putExtra(Extras.POINT_ID, pointId);
            startActivity(i);
        });
    }

    private void logRefill(long pointId) {
        if (refillRequestInProgress) {
            return;
        }

        User currentUser = SessionManager.currentUser();
        if (!SessionManager.isLoggedIn() || currentUser == null) {
            startActivity(new Intent(this, LoginActivity.class));
            return;
        }
        if (pointId < 0L) {
            Snackbar.make(findViewById(android.R.id.content),
                    R.string.refill_logging_failed, Snackbar.LENGTH_SHORT).show();
            return;
        }

        refillRequestInProgress = true;
        MaterialButton btnLogRefill = findViewById(R.id.btnLogRefill);
        btnLogRefill.setEnabled(false);
        final long userId = currentUser.userId;

        AppExecutors.io().execute(() -> {
            try {
                boolean logged = ServiceLocator.impact().logRefill(userId, pointId);
                AppExecutors.main().execute(() -> {
                    refillRequestInProgress = false;
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    btnLogRefill.setEnabled(true);
                    Snackbar.make(findViewById(android.R.id.content),
                            logged ? R.string.refill_logged_success
                                    : R.string.refill_duplicate_rejected,
                            Snackbar.LENGTH_SHORT).show();
                });
            } catch (RuntimeException error) {
                AppExecutors.main().execute(() -> {
                    refillRequestInProgress = false;
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    btnLogRefill.setEnabled(true);
                    Snackbar.make(findViewById(android.R.id.content),
                            R.string.refill_logging_failed,
                            Snackbar.LENGTH_SHORT).show();
                });
            }
        });
    }
}
