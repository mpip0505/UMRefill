package com.umrefill.app.ui.report;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.umrefill.app.R;
import com.umrefill.app.ai.PhotoChecker;
import com.umrefill.app.ai.ReportClassifier;
import com.umrefill.app.data.ServiceLocator;
import com.umrefill.app.data.entity.PointStatus;
import com.umrefill.app.data.entity.RefillPoint;
import com.umrefill.app.data.entity.Report;
import com.umrefill.app.data.entity.User;
import com.umrefill.app.ui.account.LoginActivity;
import com.umrefill.app.ui.common.BaseActivity;
import com.umrefill.app.util.AppExecutors;
import com.umrefill.app.util.Extras;
import com.umrefill.app.util.SessionManager;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** OWNER: Dev C (reporting and admin). */
public class ReportActivity extends BaseActivity {

    private static final String STATE_SELECTED_STATUS = "state_selected_status";
    private static final String STATE_MANUAL_STATUS = "state_manual_status";
    private static final String STATE_PHOTO_PATH = "state_photo_path";
    private static final String STATE_PENDING_CAMERA_PATH = "state_pending_camera_path";
    private static final String PHOTO_DIR_NAME = "report_photos";
    private static final int PREVIEW_MAX_DIM_PX = 720;

    private long pointId = -1L;

    private TextView txtPointName;
    private TextView txtCurrentStatus;
    private MaterialButton btnStatusWorking;
    private MaterialButton btnStatusBroken;
    private MaterialButton btnStatusEmpty;
    private MaterialButton btnStatusDirty;
    private MaterialCardView cardAiSuggestion;
    private TextView txtAiSuggestion;
    private TextInputEditText editReportNote;
    private MaterialButton btnTakePhoto;
    private MaterialButton btnPickGallery;
    private ImageView imgPhotoPreview;
    private MaterialButton btnRemovePhoto;
    private TextView txtPhotoCheck;
    private MaterialButton btnSubmitReport;

    @Nullable
    private String selectedStatus;
    private boolean userManuallySelectedStatus = false;
    @Nullable
    private String selectedPhotoPath;
    @Nullable
    private String pendingCameraPhotoPath;
    /** FR6.1 result for selectedPhotoPath; saved on the report as aiLabel / aiConfidence. */
    @Nullable
    private PhotoChecker.Result photoCheck;

    private final ActivityResultLauncher<Intent> loginLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (!SessionManager.isLoggedIn()) {
                    finish();
                } else {
                    loadPointSummary();
                }
            });

    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    launchCameraCapture();
                } else {
                    toast(R.string.report_error_camera_permission);
                }
            });

    private final ActivityResultLauncher<Uri> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (Boolean.TRUE.equals(success) && pendingCameraPhotoPath != null) {
                    deleteOldPhotoIfReplaced(selectedPhotoPath, pendingCameraPhotoPath);
                    selectedPhotoPath = pendingCameraPhotoPath;
                    pendingCameraPhotoPath = null;
                    renderPhotoPreviewAsync(selectedPhotoPath);
                } else {
                    deleteFileQuietly(pendingCameraPhotoPath);
                    pendingCameraPhotoPath = null;
                }
            });

    private final ActivityResultLauncher<String> galleryPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    copyGalleryPhotoToInternalStorage(uri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report);
        setTitle(R.string.title_report);

        pointId = getIntent().getLongExtra(Extras.POINT_ID, -1L);

        txtPointName = findViewById(R.id.txtPointName);
        txtCurrentStatus = findViewById(R.id.txtCurrentStatus);
        btnStatusWorking = findViewById(R.id.btnStatusWorking);
        btnStatusBroken = findViewById(R.id.btnStatusBroken);
        btnStatusEmpty = findViewById(R.id.btnStatusEmpty);
        btnStatusDirty = findViewById(R.id.btnStatusDirty);
        cardAiSuggestion = findViewById(R.id.cardAiSuggestion);
        txtAiSuggestion = findViewById(R.id.txtAiSuggestion);
        editReportNote = findViewById(R.id.editReportNote);
        btnTakePhoto = findViewById(R.id.btnTakePhoto);
        btnPickGallery = findViewById(R.id.btnPickGallery);
        imgPhotoPreview = findViewById(R.id.imgPhotoPreview);
        btnRemovePhoto = findViewById(R.id.btnRemovePhoto);
        txtPhotoCheck = findViewById(R.id.txtPhotoCheck);
        btnSubmitReport = findViewById(R.id.btnSubmitReport);

        if (savedInstanceState != null) {
            selectedStatus = savedInstanceState.getString(STATE_SELECTED_STATUS);
            userManuallySelectedStatus = savedInstanceState.getBoolean(STATE_MANUAL_STATUS, false);
            selectedPhotoPath = savedInstanceState.getString(STATE_PHOTO_PATH);
            pendingCameraPhotoPath = savedInstanceState.getString(STATE_PENDING_CAMERA_PATH);
        }

        setupListeners();
        updateStatusButtonStyles();
        if (selectedPhotoPath != null) {
            renderPhotoPreviewAsync(selectedPhotoPath);
        }

        // FR1.1: guests must log in with a UM email before submitting a report
        if (!SessionManager.isLoggedIn()) {
            toast(R.string.report_login_required);
            loginLauncher.launch(new Intent(this, LoginActivity.class));
            return;
        }

        loadPointSummary();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_SELECTED_STATUS, selectedStatus);
        outState.putBoolean(STATE_MANUAL_STATUS, userManuallySelectedStatus);
        outState.putString(STATE_PHOTO_PATH, selectedPhotoPath);
        outState.putString(STATE_PENDING_CAMERA_PATH, pendingCameraPhotoPath);
    }

    private void setupListeners() {
        btnStatusWorking.setOnClickListener(v -> onUserSelectedStatus(PointStatus.WORKING));
        btnStatusBroken.setOnClickListener(v -> onUserSelectedStatus(PointStatus.BROKEN));
        btnStatusEmpty.setOnClickListener(v -> onUserSelectedStatus(PointStatus.EMPTY));
        btnStatusDirty.setOnClickListener(v -> onUserSelectedStatus(PointStatus.DIRTY));

        // FR6.2: classify free-text note and pre-select status unless overridden manually
        editReportNote.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                applyClassifierSuggestion(s != null ? s.toString() : null);
            }
        });

        btnTakePhoto.setOnClickListener(v -> requestCameraAndCapture());
        btnPickGallery.setOnClickListener(v -> galleryPickerLauncher.launch("image/*"));
        btnRemovePhoto.setOnClickListener(v -> clearAttachedPhoto());
        btnSubmitReport.setOnClickListener(v -> submitReport());
    }

    private void onUserSelectedStatus(@NonNull String status) {
        selectedStatus = status;
        userManuallySelectedStatus = true;
        updateStatusButtonStyles();
    }

    private void applyClassifierSuggestion(@Nullable String note) {
        String suggested = ReportClassifier.suggestStatus(note);
        if (suggested == null) {
            cardAiSuggestion.setVisibility(View.GONE);
            return;
        }

        txtAiSuggestion.setText(getString(
                R.string.report_ai_suggestion_format, formatStatusLabel(suggested)));
        cardAiSuggestion.setVisibility(View.VISIBLE);

        // Pre-select suggested status automatically while preserving manual user choice
        if (!userManuallySelectedStatus) {
            selectedStatus = suggested;
            updateStatusButtonStyles();
        }
    }

    private void loadPointSummary() {
        if (pointId < 0L) {
            toast(R.string.report_error_point_not_found);
            finish();
            return;
        }

        final long targetPointId = this.pointId;
        AppExecutors.io().execute(() -> {
            RefillPoint point = ServiceLocator.refillPoints().getPoint(targetPointId);
            AppExecutors.main().execute(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (point == null) {
                    toast(R.string.report_error_point_not_found);
                    finish();
                    return;
                }
                txtPointName.setText(point.name);
                txtCurrentStatus.setText(getString(
                        R.string.report_current_status_format, formatStatusLabel(point.status)));
            });
        });
    }

    private void requestCameraAndCapture() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            launchCameraCapture();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void launchCameraCapture() {
        try {
            File photoFile = createInternalPhotoFile(getApplicationContext());
            pendingCameraPhotoPath = photoFile.getAbsolutePath();
            Uri photoUri = FileProvider.getUriForFile(
                    this, getPackageName() + ".fileprovider", photoFile);
            takePictureLauncher.launch(photoUri);
        } catch (IOException e) {
            pendingCameraPhotoPath = null;
            toast(R.string.report_error_photo_save);
        }
    }

    private void copyGalleryPhotoToInternalStorage(@NonNull Uri sourceUri) {
        final Context appContext = getApplicationContext();
        AppExecutors.io().execute(() -> {
            File destFile = null;
            try {
                destFile = createInternalPhotoFile(appContext);
                try (InputStream in = appContext.getContentResolver().openInputStream(sourceUri);
                     OutputStream out = new FileOutputStream(destFile)) {
                    if (in == null) {
                        throw new IOException("Unable to open selected image stream");
                    }
                    byte[] buffer = new byte[8192];
                    int bytesRead;
                    while ((bytesRead = in.read(buffer)) != -1) {
                        out.write(buffer, 0, bytesRead);
                    }
                }
                final String savedPath = destFile.getAbsolutePath();
                AppExecutors.main().execute(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    deleteOldPhotoIfReplaced(selectedPhotoPath, savedPath);
                    selectedPhotoPath = savedPath;
                    renderPhotoPreviewAsync(savedPath);
                });
            } catch (IOException e) {
                if (destFile != null) {
                    deleteFileQuietly(destFile.getAbsolutePath());
                }
                AppExecutors.main().execute(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    toast(R.string.report_error_photo_save);
                });
            }
        });
    }

    private void renderPhotoPreviewAsync(@NonNull String photoPath) {
        AppExecutors.io().execute(() -> {
            Bitmap preview = decodeSampledBitmap(photoPath, PREVIEW_MAX_DIM_PX);
            AppExecutors.main().execute(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (preview != null && photoPath.equals(selectedPhotoPath)) {
                    imgPhotoPreview.setImageBitmap(preview);
                    imgPhotoPreview.setVisibility(View.VISIBLE);
                    btnRemovePhoto.setVisibility(View.VISIBLE);
                    showPhotoChecking();
                } else if (preview == null) {
                    toast(R.string.report_error_photo_save);
                }
            });
            if (preview == null) return;

            // FR6.1: label the photo on-device and warn (never block) if it doesn't look right.
            PhotoChecker.Result result;
            try {
                result = new PhotoChecker().check(preview);
            } catch (Exception e) {
                result = null;
            }
            final PhotoChecker.Result finalResult = result;
            AppExecutors.main().execute(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (!photoPath.equals(selectedPhotoPath)) return; // photo was replaced or removed
                photoCheck = finalResult;
                showPhotoCheckResult(finalResult);
            });
        });
    }

    private void showPhotoChecking() {
        photoCheck = null;
        txtPhotoCheck.setTextColor(ContextCompat.getColor(this, R.color.umr_on_surface));
        txtPhotoCheck.setText(R.string.report_photo_checking);
        txtPhotoCheck.setVisibility(View.VISIBLE);
    }

    private void showPhotoCheckResult(@Nullable PhotoChecker.Result result) {
        if (result == null) {
            txtPhotoCheck.setTextColor(ContextCompat.getColor(this, R.color.umr_on_surface));
            txtPhotoCheck.setText(R.string.report_photo_check_failed);
        } else if (result.looksLikeFountain) {
            txtPhotoCheck.setTextColor(ContextCompat.getColor(this, R.color.umr_on_surface));
            txtPhotoCheck.setText(getString(R.string.report_photo_ok_format,
                    result.topLabel, Math.round(result.confidence * 100)));
        } else {
            String seen = result.topLabel.isEmpty()
                    ? getString(R.string.report_photo_nothing_detected) : result.topLabel;
            txtPhotoCheck.setTextColor(ContextCompat.getColor(this, R.color.umr_status_faulty_text));
            txtPhotoCheck.setText(getString(R.string.report_photo_warning_format, seen));
        }
        txtPhotoCheck.setVisibility(View.VISIBLE);
    }

    private void clearAttachedPhoto() {
        deleteFileQuietly(selectedPhotoPath);
        selectedPhotoPath = null;
        imgPhotoPreview.setImageDrawable(null);
        imgPhotoPreview.setVisibility(View.GONE);
        btnRemovePhoto.setVisibility(View.GONE);
        photoCheck = null;
        txtPhotoCheck.setVisibility(View.GONE);
    }

    private void submitReport() {
        if (!SessionManager.isLoggedIn() || SessionManager.currentUser() == null) {
            toast(R.string.report_login_required);
            loginLauncher.launch(new Intent(this, LoginActivity.class));
            return;
        }
        if (selectedStatus == null) {
            toast(R.string.report_error_status_required);
            return;
        }

        User currentUser = SessionManager.currentUser();
        String rawNote = editReportNote.getText() != null
                ? editReportNote.getText().toString().trim() : "";

        final long now = System.currentTimeMillis();
        final long targetPointId = this.pointId;
        final String chosenStatus = this.selectedStatus;

        Report report = new Report();
        report.pointId = targetPointId;
        report.userId = currentUser.userId;
        report.status = chosenStatus;
        report.note = rawNote.isEmpty() ? null : rawNote;
        report.photoPath = selectedPhotoPath;
        if (selectedPhotoPath != null && photoCheck != null) {
            report.aiLabel = photoCheck.topLabel.isEmpty() ? null : photoCheck.topLabel;
            report.aiConfidence = photoCheck.confidence;
        }
        report.createdAt = now;
        report.resolved = false;

        btnSubmitReport.setEnabled(false);
        AppExecutors.io().execute(() -> {
            // FR4.1 & FR4.2: save report and immediately update refill point status
            ServiceLocator.reports().submit(report);
            ServiceLocator.refillPoints().updateStatus(targetPointId, chosenStatus, now);

            AppExecutors.main().execute(() -> {
                if (isFinishing() || isDestroyed()) return;
                toast(R.string.report_submitted);
                finish();
            });
        });
    }

    private void updateStatusButtonStyles() {
        applyStatusButtonStyle(btnStatusWorking, PointStatus.WORKING.equals(selectedStatus),
                R.color.umr_status_available_bg, R.color.umr_status_available_text,
                R.color.umr_status_available_fill);
        applyStatusButtonStyle(btnStatusBroken, PointStatus.BROKEN.equals(selectedStatus),
                R.color.umr_status_faulty_bg, R.color.umr_status_faulty_text,
                R.color.umr_status_faulty_fill);
        applyStatusButtonStyle(btnStatusEmpty, PointStatus.EMPTY.equals(selectedStatus),
                R.color.umr_status_empty_bg, R.color.umr_status_empty_text,
                R.color.umr_status_empty_fill);
        applyStatusButtonStyle(btnStatusDirty, PointStatus.DIRTY.equals(selectedStatus),
                R.color.umr_status_faulty_bg, R.color.umr_status_faulty_text,
                R.color.umr_status_faulty_fill);
    }

    private void applyStatusButtonStyle(@NonNull MaterialButton button, boolean selected,
                                        @ColorRes int selectedBgRes,
                                        @ColorRes int selectedTextRes,
                                        @ColorRes int selectedStrokeRes) {
        int bgColor = ContextCompat.getColor(
                this, selected ? selectedBgRes : R.color.umr_surface_white);
        int textColor = ContextCompat.getColor(
                this, selected ? selectedTextRes : R.color.umr_on_surface);
        int strokeColor = ContextCompat.getColor(
                this, selected ? selectedStrokeRes : R.color.umr_outline);

        button.setBackgroundTintList(ColorStateList.valueOf(bgColor));
        button.setTextColor(textColor);
        button.setStrokeColor(ColorStateList.valueOf(strokeColor));
        button.setStrokeWidth(selected ? 4 : 2);
    }

    @NonNull
    private String formatStatusLabel(@NonNull String status) {
        switch (status) {
            case PointStatus.WORKING:
                return getString(R.string.status_working);
            case PointStatus.BROKEN:
                return getString(R.string.status_broken);
            case PointStatus.EMPTY:
                return getString(R.string.status_empty);
            case PointStatus.DIRTY:
                return getString(R.string.status_dirty);
            case PointStatus.OUT_OF_SERVICE:
                return getString(R.string.status_out_of_service);
            default:
                return getString(R.string.status_unknown);
        }
    }

    @NonNull
    private static File createInternalPhotoFile(@NonNull Context appContext) throws IOException {
        File dir = new File(appContext.getFilesDir(), PHOTO_DIR_NAME);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Failed to create internal report_photos directory");
        }
        return File.createTempFile("report_", ".jpg", dir);
    }

    @Nullable
    private static Bitmap decodeSampledBitmap(@NonNull String path, int maxDimPx) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return null;
        }
        int sampleSize = 1;
        int longest = Math.max(bounds.outWidth, bounds.outHeight);
        while ((longest / sampleSize) > maxDimPx) {
            sampleSize *= 2;
        }
        BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
        decodeOpts.inSampleSize = sampleSize;
        return BitmapFactory.decodeFile(path, decodeOpts);
    }

    private static void deleteOldPhotoIfReplaced(@Nullable String oldPath, @NonNull String newPath) {
        if (oldPath != null && !oldPath.equals(newPath)) {
            deleteFileQuietly(oldPath);
        }
    }

    private static void deleteFileQuietly(@Nullable String path) {
        if (path == null) return;
        File file = new File(path);
        if (file.exists()) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }
    }
}