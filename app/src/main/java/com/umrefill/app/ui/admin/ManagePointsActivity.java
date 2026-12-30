package com.umrefill.app.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.umrefill.app.R;
import com.umrefill.app.data.ServiceLocator;
import com.umrefill.app.data.entity.Faculty;
import com.umrefill.app.data.entity.Floor;
import com.umrefill.app.data.entity.PointStatus;
import com.umrefill.app.data.entity.PointType;
import com.umrefill.app.data.entity.RefillPoint;
import com.umrefill.app.data.repo.DataException;
import com.umrefill.app.ui.common.BaseActivity;
import com.umrefill.app.util.AppExecutors;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * FR5.3: Lists refill points per floor and lets admins add, edit, delete points,
 * and export a CSV of points and open faults.
 * OWNER: Dev C (reporting and admin).
 */
public class ManagePointsActivity extends BaseActivity {

    private static final List<String> POINT_TYPES = Arrays.asList(
            PointType.COLD, PointType.FILTERED, PointType.NORMAL);

    private static final List<String> POINT_STATUSES = Arrays.asList(
            PointStatus.WORKING, PointStatus.BROKEN, PointStatus.EMPTY,
            PointStatus.DIRTY, PointStatus.OUT_OF_SERVICE);

    private MaterialAutoCompleteTextView dropdownFaculty;
    private MaterialAutoCompleteTextView dropdownFloor;
    private Button btnAddPoint;
    private Button btnExportCsv;
    private RecyclerView recyclerPoints;
    private TextView txtEmptyPoints;

    private final List<Faculty> faculties = new ArrayList<>();
    private final List<Floor> floors = new ArrayList<>();
    private long selectedFloorId = -1L;

    private ManagePointsAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_points);
        setTitle(R.string.title_manage_points);

        dropdownFaculty = findViewById(R.id.dropdownFaculty);
        dropdownFloor = findViewById(R.id.dropdownFloor);
        btnAddPoint = findViewById(R.id.btnAddPoint);
        btnExportCsv = findViewById(R.id.btnExportCsv);
        recyclerPoints = findViewById(R.id.recyclerPoints);
        txtEmptyPoints = findViewById(R.id.txtEmptyPoints);

        adapter = new ManagePointsAdapter(new ManagePointsAdapter.ActionListener() {
            @Override
            public void onEdit(@NonNull RefillPoint point) {
                showPointDialog(point);
            }

            @Override
            public void onDelete(@NonNull RefillPoint point) {
                confirmDeletePoint(point);
            }
        });
        recyclerPoints.setLayoutManager(new LinearLayoutManager(this));
        recyclerPoints.setAdapter(adapter);

        dropdownFaculty.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < faculties.size()) {
                loadFloorsForFaculty(faculties.get(position).facultyId);
            }
        });

        dropdownFloor.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < floors.size()) {
                selectedFloorId = floors.get(position).floorId;
                loadPointsForSelectedFloor();
            }
        });

        btnAddPoint.setOnClickListener(v -> {
            if (selectedFloorId != -1L) {
                showPointDialog(null);
            }
        });
        btnExportCsv.setOnClickListener(v -> CsvExporter.exportAndShare(this));

        loadFaculties();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (selectedFloorId != -1L) {
            loadPointsForSelectedFloor();
        }
    }

    private void loadFaculties() {
        AppExecutors.io().execute(() -> {
            List<Faculty> loaded = ServiceLocator.refillPoints().getFaculties();
            AppExecutors.main().execute(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                faculties.clear();
                faculties.addAll(loaded);

                List<String> labels = new ArrayList<>();
                for (Faculty f : faculties) {
                    labels.add(f.shortCode + " — " + f.name);
                }
                ArrayAdapter<String> facultyAdapter = new ArrayAdapter<>(
                        this, android.R.layout.simple_dropdown_item_1line, labels);
                dropdownFaculty.setAdapter(facultyAdapter);

                if (!faculties.isEmpty()) {
                    dropdownFaculty.setText(labels.get(0), false);
                    loadFloorsForFaculty(faculties.get(0).facultyId);
                }
            });
        });
    }

    private void loadFloorsForFaculty(long facultyId) {
        AppExecutors.io().execute(() -> {
            List<Floor> loadedFloors = ServiceLocator.refillPoints().getFloors(facultyId);
            AppExecutors.main().execute(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                floors.clear();
                floors.addAll(loadedFloors);

                List<String> labels = new ArrayList<>();
                for (Floor f : floors) {
                    labels.add(f.fullLabel());
                }
                ArrayAdapter<String> floorAdapter = new ArrayAdapter<>(
                        this, android.R.layout.simple_dropdown_item_1line, labels);
                dropdownFloor.setAdapter(floorAdapter);

                if (!floors.isEmpty()) {
                    dropdownFloor.setText(labels.get(0), false);
                    selectedFloorId = floors.get(0).floorId;
                    loadPointsForSelectedFloor();
                } else {
                    dropdownFloor.setText("", false);
                    selectedFloorId = -1L;
                    adapter.submit(new ArrayList<>());
                    txtEmptyPoints.setVisibility(View.VISIBLE);
                    recyclerPoints.setVisibility(View.GONE);
                }
            });
        });
    }

    private void loadPointsForSelectedFloor() {
        final long floorId = selectedFloorId;
        if (floorId == -1L) {
            return;
        }
        AppExecutors.io().execute(() -> {
            List<RefillPoint> loadedPoints = ServiceLocator.refillPoints().getPoints(floorId);
            AppExecutors.main().execute(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                adapter.submit(loadedPoints);
                boolean empty = loadedPoints.isEmpty();
                txtEmptyPoints.setVisibility(empty ? View.VISIBLE : View.GONE);
                recyclerPoints.setVisibility(empty ? View.GONE : View.VISIBLE);
            });
        });
    }

    private void showPointDialog(@Nullable RefillPoint existing) {
        View form = LayoutInflater.from(this).inflate(R.layout.dialog_edit_point, null);

        TextInputLayout layoutName = form.findViewById(R.id.layoutPointName);
        TextInputEditText editName = form.findViewById(R.id.editPointName);
        MaterialAutoCompleteTextView dropdownType = form.findViewById(R.id.dropdownPointType);
        MaterialAutoCompleteTextView dropdownStatus = form.findViewById(R.id.dropdownPointStatus);
        TextInputLayout layoutX = form.findViewById(R.id.layoutPointX);
        TextInputEditText editX = form.findViewById(R.id.editPointX);
        TextInputLayout layoutY = form.findViewById(R.id.layoutPointY);
        TextInputEditText editY = form.findViewById(R.id.editPointY);
        TextInputEditText editNote = form.findViewById(R.id.editPointNote);
        TextInputEditText editQr = form.findViewById(R.id.editPointQr);
        MaterialSwitch switchAccessible = form.findViewById(R.id.switchAccessible);

        List<String> typeLabels = new ArrayList<>();
        for (String type : POINT_TYPES) {
            typeLabels.add(getString(AdminUiHelper.getTypeLabelRes(type)));
        }
        dropdownType.setAdapter(new ArrayAdapter<>(
                this, android.R.layout.simple_dropdown_item_1line, typeLabels));

        List<String> statusLabels = new ArrayList<>();
        for (String status : POINT_STATUSES) {
            statusLabels.add(getString(AdminUiHelper.getStatusLabelRes(status)));
        }
        dropdownStatus.setAdapter(new ArrayAdapter<>(
                this, android.R.layout.simple_dropdown_item_1line, statusLabels));

        final int[] selectedTypeIndex = {0};
        final int[] selectedStatusIndex = {0};

        if (existing != null) {
            editName.setText(existing.name);
            editX.setText(String.format(Locale.US, "%.2f", existing.xPct));
            editY.setText(String.format(Locale.US, "%.2f", existing.yPct));
            editNote.setText(existing.locationNote);
            editQr.setText(existing.qrCode != null ? existing.qrCode : "");
            switchAccessible.setChecked(existing.accessible);

            int tIdx = POINT_TYPES.indexOf(existing.type);
            selectedTypeIndex[0] = Math.max(tIdx, 0);
            int sIdx = POINT_STATUSES.indexOf(existing.status);
            selectedStatusIndex[0] = Math.max(sIdx, 0);
        } else {
            editX.setText("0.50");
            editY.setText("0.50");
        }

        dropdownType.setText(typeLabels.get(selectedTypeIndex[0]), false);
        dropdownStatus.setText(statusLabels.get(selectedStatusIndex[0]), false);

        dropdownType.setOnItemClickListener((p, v, pos, id) -> selectedTypeIndex[0] = pos);
        dropdownStatus.setOnItemClickListener((p, v, pos, id) -> selectedStatusIndex[0] = pos);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(existing == null ? R.string.dialog_add_point_title : R.string.dialog_edit_point_title)
                .setView(form)
                .setNegativeButton(R.string.btn_cancel, null)
                .setPositiveButton(R.string.btn_save, null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = readText(editName);
            Float xPct = parseCoordinate(readText(editX));
            Float yPct = parseCoordinate(readText(editY));

            boolean hasError = false;
            if (name.isEmpty()) {
                layoutName.setError(getString(R.string.error_point_name_required));
                hasError = true;
            } else {
                layoutName.setError(null);
            }

            if (xPct == null) {
                layoutX.setError(getString(R.string.error_invalid_coordinate));
                hasError = true;
            } else {
                layoutX.setError(null);
            }

            if (yPct == null) {
                layoutY.setError(getString(R.string.error_invalid_coordinate));
                hasError = true;
            } else {
                layoutY.setError(null);
            }

            if (hasError) {
                return;
            }

            RefillPoint point = existing != null ? copyPoint(existing) : new RefillPoint();
            if (existing == null) {
                point.floorId = selectedFloorId;
            }
            point.name = name;
            point.type = POINT_TYPES.get(selectedTypeIndex[0]);
            point.status = POINT_STATUSES.get(selectedStatusIndex[0]);
            point.xPct = xPct;
            point.yPct = yPct;
            point.locationNote = readText(editNote);
            String qr = readText(editQr);
            point.qrCode = qr.isEmpty() ? null : qr;
            point.accessible = switchAccessible.isChecked();
            point.lastConfirmedAt = System.currentTimeMillis();

            savePoint(point, existing == null);
            dialog.dismiss();
        }));

        dialog.show();
    }

    private void showSaveFailed() {
        AppExecutors.main().execute(() -> {
            if (!isFinishing() && !isDestroyed()) toast(R.string.error_save_failed);
        });
    }

    private void savePoint(@NonNull RefillPoint point, boolean isNew) {
        AppExecutors.io().execute(() -> {
            try {
                if (isNew) {
                    ServiceLocator.refillPoints().addPoint(point);
                } else {
                    ServiceLocator.refillPoints().updatePoint(point);
                }
            } catch (DataException e) {
                showSaveFailed();
                return;
            }
            AppExecutors.main().execute(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                toast(isNew ? R.string.msg_point_added : R.string.msg_point_updated);
                loadPointsForSelectedFloor();
            });
        });
    }

    private void confirmDeletePoint(@NonNull RefillPoint point) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_delete_point_title)
                .setMessage(getString(R.string.dialog_delete_point_message, point.name))
                .setNegativeButton(R.string.btn_cancel, null)
                .setPositiveButton(R.string.btn_delete, (d, w) -> deletePoint(point.pointId))
                .show();
    }

    private void deletePoint(long pointId) {
        AppExecutors.io().execute(() -> {
            try {
                ServiceLocator.refillPoints().deletePoint(pointId);
            } catch (DataException e) {
                showSaveFailed();
                return;
            }
            AppExecutors.main().execute(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                toast(R.string.msg_point_deleted);
                loadPointsForSelectedFloor();
            });
        });
    }

    @NonNull
    private static RefillPoint copyPoint(@NonNull RefillPoint src) {
        return new RefillPoint(src.pointId, src.floorId, src.name, src.type, src.status,
                src.xPct, src.yPct, src.locationNote, src.lastConfirmedAt, src.qrCode, src.accessible);
    }

    @NonNull
    private static String readText(@NonNull TextInputEditText edit) {
        return edit.getText() != null ? edit.getText().toString().trim() : "";
    }

    /**
     * Parses a normalized floor-plan coordinate in [0.0, 1.0], returning null if invalid.
     */
    @Nullable
    static Float parseCoordinate(@Nullable String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            float val = Float.parseFloat(raw.trim());
            if (Float.isNaN(val) || Float.isInfinite(val) || val < 0.0f || val > 1.0f) {
                return null;
            }
            return val;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static final class ManagePointsAdapter extends RecyclerView.Adapter<ManagePointsAdapter.Holder> {

        interface ActionListener {
            void onEdit(@NonNull RefillPoint point);
            void onDelete(@NonNull RefillPoint point);
        }

        private final List<RefillPoint> points = new ArrayList<>();
        private final ActionListener listener;

        ManagePointsAdapter(@NonNull ActionListener listener) {
            this.listener = listener;
        }

        void submit(@NonNull List<RefillPoint> newPoints) {
            points.clear();
            points.addAll(newPoints);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_manage_point, parent, false);
            return new Holder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            RefillPoint point = points.get(position);

            holder.txtPointName.setText(point.name);

            holder.txtPointStatus.setText(AdminUiHelper.getStatusLabelRes(point.status));
            holder.txtPointStatus.setBackgroundColor(ContextCompat.getColor(
                    holder.itemView.getContext(), AdminUiHelper.getStatusBgColorRes(point.status)));
            holder.txtPointStatus.setTextColor(ContextCompat.getColor(
                    holder.itemView.getContext(), AdminUiHelper.getStatusTextColorRes(point.status)));

            StringBuilder meta = new StringBuilder();
            meta.append(holder.itemView.getContext().getString(AdminUiHelper.getTypeLabelRes(point.type)));
            meta.append(" · ").append(holder.itemView.getContext().getString(
                    R.string.point_coords_format, point.xPct, point.yPct));
            if (point.accessible) {
                meta.append(" · ").append(holder.itemView.getContext().getString(R.string.point_accessible_tag));
            }
            if (point.qrCode != null && !point.qrCode.isEmpty()) {
                meta.append(" · ").append(point.qrCode);
            }
            holder.txtPointMeta.setText(meta.toString());

            if (point.locationNote.isEmpty()) {
                holder.txtPointNote.setVisibility(View.GONE);
            } else {
                holder.txtPointNote.setVisibility(View.VISIBLE);
                holder.txtPointNote.setText(point.locationNote);
            }

            holder.btnEditPoint.setOnClickListener(v -> listener.onEdit(point));
            holder.btnDeletePoint.setOnClickListener(v -> listener.onDelete(point));
        }

        @Override
        public int getItemCount() {
            return points.size();
        }

        static final class Holder extends RecyclerView.ViewHolder {
            final TextView txtPointName;
            final TextView txtPointStatus;
            final TextView txtPointMeta;
            final TextView txtPointNote;
            final Button btnEditPoint;
            final Button btnDeletePoint;

            Holder(@NonNull View itemView) {
                super(itemView);
                txtPointName = itemView.findViewById(R.id.txtPointName);
                txtPointStatus = itemView.findViewById(R.id.txtPointStatus);
                txtPointMeta = itemView.findViewById(R.id.txtPointMeta);
                txtPointNote = itemView.findViewById(R.id.txtPointNote);
                btnEditPoint = itemView.findViewById(R.id.btnEditPoint);
                btnDeletePoint = itemView.findViewById(R.id.btnDeletePoint);
            }
        }
    }
}
