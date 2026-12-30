package com.umrefill.app.ui.scan;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.mlkit.vision.MlKitAnalyzer;
import androidx.camera.view.CameraController;
import androidx.camera.view.LifecycleCameraController;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.mlkit.vision.barcode.BarcodeScanner;
import com.google.mlkit.vision.barcode.BarcodeScannerOptions;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.umrefill.app.R;
import com.umrefill.app.data.ServiceLocator;
import com.umrefill.app.data.entity.RefillPoint;
import com.umrefill.app.ui.floorguide.PointDetailActivity;
import com.umrefill.app.util.AppExecutors;
import com.umrefill.app.util.Extras;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * 07 Scan QR (FR3.4). CameraX preview + ML Kit barcode scanning (QR only, bundled model so it
 * works offline). A recognised station code opens {@link PointDetailActivity}; an unknown code
 * shows a message instead of crashing. No login needed (design brief hard rule 7).
 * "Enter code" is the fallback for a damaged sticker, no camera, or the emulator.
 */
public class ScanFragment extends Fragment {

    /** Ignore the same unknown code for this long, so the message doesn't flicker while it stays in view. */
    private static final long REPEAT_UNKNOWN_MS = 3000L;

    private PreviewView previewView;
    private View viewFinder;
    private View txtScanHint;
    private View groupScanBottom;
    private View cardScanError;
    private TextView txtScanError;
    private MaterialButton btnTorch;
    private View groupPermission;
    private TextView txtPermission;
    private MaterialButton btnGrantCamera;

    @Nullable private LifecycleCameraController cameraController;
    @Nullable private BarcodeScanner barcodeScanner;

    /** True while a lookup runs or the detail page is opening, so one sticker opens one page. */
    private boolean busy;
    @Nullable private String lastUnknownCode;
    private long lastUnknownAt;
    /** Set once the user has answered the system dialog, to tell "never asked" from "don't ask again". */
    private boolean permissionAsked;

    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                permissionAsked = true;
                updateCameraState();
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_scan, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        previewView = view.findViewById(R.id.previewView);
        viewFinder = view.findViewById(R.id.viewFinder);
        txtScanHint = view.findViewById(R.id.txtScanHint);
        groupScanBottom = view.findViewById(R.id.groupScanBottom);
        cardScanError = view.findViewById(R.id.cardScanError);
        txtScanError = view.findViewById(R.id.txtScanError);
        btnTorch = view.findViewById(R.id.btnTorch);
        groupPermission = view.findViewById(R.id.groupPermission);
        txtPermission = view.findViewById(R.id.txtPermission);
        btnGrantCamera = view.findViewById(R.id.btnGrantCamera);

        view.findViewById(R.id.btnEnterCode).setOnClickListener(v -> showEnterCodeDialog());
        view.findViewById(R.id.btnEnterCodeNoCamera).setOnClickListener(v -> showEnterCodeDialog());
        btnGrantCamera.setOnClickListener(v -> onGrantCameraClicked());

        boolean hasFlash = requireContext().getPackageManager()
                .hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH);
        btnTorch.setVisibility(hasFlash ? View.VISIBLE : View.GONE);
        btnTorch.addOnCheckedChangeListener((button, checked) -> {
            button.setText(checked ? R.string.scan_btn_torch_off : R.string.scan_btn_torch_on);
            if (cameraController != null) cameraController.enableTorch(checked);
        });

        // First visit: ask straight away so scanning stays one tap (design brief section 6).
        if (savedInstanceState == null && hasCamera() && !hasCameraPermission()) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        busy = false;
        // The user may have changed the permission in Settings while we were away.
        updateCameraState();
    }

    @Override
    public void onDestroyView() {
        stopCamera();
        super.onDestroyView();
    }

    // ---- Camera and permission -------------------------------------------------------------

    private boolean hasCamera() {
        return requireContext().getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY);
    }

    private boolean hasCameraPermission() {
        return ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void updateCameraState() {
        if (!hasCamera()) {
            showPermissionPanel(R.string.scan_no_camera, 0);
        } else if (hasCameraPermission()) {
            groupPermission.setVisibility(View.GONE);
            setScannerVisible(true);
            startCamera();
        } else if (permissionAsked && !shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
            // "Don't ask again" (or a policy block): only Settings can turn it back on.
            showPermissionPanel(R.string.scan_permission_denied, R.string.scan_btn_open_settings);
        } else {
            showPermissionPanel(R.string.scan_permission_rationale, R.string.scan_btn_allow_camera);
        }
    }

    private void showPermissionPanel(@StringRes int message, @StringRes int button) {
        stopCamera();
        setScannerVisible(false);
        groupPermission.setVisibility(View.VISIBLE);
        txtPermission.setText(message);
        btnGrantCamera.setVisibility(button == 0 ? View.GONE : View.VISIBLE);
        if (button != 0) btnGrantCamera.setText(button);
    }

    private void setScannerVisible(boolean visible) {
        int v = visible ? View.VISIBLE : View.GONE;
        viewFinder.setVisibility(v);
        txtScanHint.setVisibility(v);
        groupScanBottom.setVisibility(v);
    }

    private void onGrantCameraClicked() {
        if (permissionAsked && !shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", requireContext().getPackageName(), null));
            startActivity(i);
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void startCamera() {
        if (cameraController != null) return;
        BarcodeScanner scanner = BarcodeScanning.getClient(new BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build());
        LifecycleCameraController controller = new LifecycleCameraController(requireContext());
        controller.setCameraSelector(CameraSelector.DEFAULT_BACK_CAMERA);
        controller.setEnabledUseCases(CameraController.IMAGE_ANALYSIS);
        controller.setImageAnalysisAnalyzer(ContextCompat.getMainExecutor(requireContext()),
                new MlKitAnalyzer(Collections.singletonList(scanner),
                        ImageAnalysis.COORDINATE_SYSTEM_ORIGINAL,
                        ContextCompat.getMainExecutor(requireContext()),
                        result -> {
                            List<Barcode> codes = result.getValue(scanner);
                            if (codes == null) return;
                            for (Barcode b : codes) {
                                if (b.getRawValue() != null) {
                                    onCodeRead(b.getRawValue(), false);
                                    return;
                                }
                            }
                        }));
        // Bound to the view lifecycle: the camera closes when the tab is left or the app pauses.
        controller.bindToLifecycle(getViewLifecycleOwner());
        previewView.setController(controller);
        if (btnTorch.isChecked()) controller.enableTorch(true);
        cameraController = controller;
        barcodeScanner = scanner;
    }

    private void stopCamera() {
        if (cameraController != null) {
            cameraController.clearImageAnalysisAnalyzer();
            cameraController.unbind();
            cameraController = null;
        }
        if (previewView != null) previewView.setController(null);
        if (barcodeScanner != null) {
            barcodeScanner.close();
            barcodeScanner = null;
        }
    }

    // ---- Code lookup -----------------------------------------------------------------------

    /**
     * @param typed true when entered by hand: always looked up, even if it was just rejected.
     */
    private void onCodeRead(@NonNull String raw, boolean typed) {
        String code = raw.trim();
        if (busy || code.isEmpty()) return;
        long now = SystemClock.elapsedRealtime();
        if (!typed && code.equals(lastUnknownCode) && now - lastUnknownAt < REPEAT_UNKNOWN_MS) return;

        busy = true;
        AppExecutors.io().execute(() -> {
            RefillPoint p = findPoint(code);
            AppExecutors.main().execute(() -> {
                if (!isAdded() || getView() == null) return;
                if (p != null) {
                    openPoint(p);
                } else {
                    busy = false;
                    lastUnknownCode = code;
                    lastUnknownAt = SystemClock.elapsedRealtime();
                    showUnknownCode(code);
                }
            });
        });
    }

    /** Exact match first; then upper case, since typed codes may come in lower case. */
    @Nullable
    private static RefillPoint findPoint(@NonNull String code) {
        RefillPoint p = ServiceLocator.refillPoints().findByQrCode(code);
        if (p == null) {
            String upper = code.toUpperCase(Locale.ROOT);
            if (!upper.equals(code)) p = ServiceLocator.refillPoints().findByQrCode(upper);
        }
        return p;
    }

    private void openPoint(@NonNull RefillPoint p) {
        cardScanError.setVisibility(View.GONE);
        btnTorch.setChecked(false);
        haptic(Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                ? HapticFeedbackConstants.CONFIRM : HapticFeedbackConstants.VIRTUAL_KEY);
        Intent i = new Intent(requireContext(), PointDetailActivity.class);
        i.putExtra(Extras.POINT_ID, p.pointId);
        startActivity(i);
        // busy stays true until onResume, so the same sticker can't open the page twice.
    }

    private void showUnknownCode(@NonNull String code) {
        // QR codes can hold long text: keep the message readable.
        String shown = code.length() > 40 ? code.substring(0, 40) + "…" : code;
        txtScanError.setText(getString(R.string.scan_error_unknown_format, shown));
        cardScanError.setVisibility(View.VISIBLE);
        haptic(Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                ? HapticFeedbackConstants.REJECT : HapticFeedbackConstants.LONG_PRESS);
    }

    private void haptic(int constant) {
        View v = getView();
        if (v != null) v.performHapticFeedback(constant);
    }

    private void showEnterCodeDialog() {
        View content = getLayoutInflater().inflate(R.layout.dialog_enter_code, null, false);
        TextInputLayout layout = content.findViewById(R.id.layoutCode);
        TextInputEditText edit = content.findViewById(R.id.editCode);

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.scan_dialog_title)
                .setView(content)
                .setPositiveButton(R.string.scan_btn_open, null)
                .setNegativeButton(R.string.btn_cancel, null)
                .create();

        Runnable submit = () -> {
            String text = edit.getText() == null ? "" : edit.getText().toString().trim();
            if (text.isEmpty()) {
                layout.setError(getString(R.string.scan_error_empty));
                return;
            }
            dialog.dismiss();
            onCodeRead(text, true);
        };
        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> submit.run());
            edit.requestFocus();
        });
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        }
        edit.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO) {
                submit.run();
                return true;
            }
            return false;
        });
        dialog.show();
    }
}
