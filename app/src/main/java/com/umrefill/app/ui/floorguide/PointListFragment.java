package com.umrefill.app.ui.floorguide;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.umrefill.app.R;
import com.umrefill.app.data.ServiceLocator;
import com.umrefill.app.data.entity.PointType;
import com.umrefill.app.data.entity.RefillPoint;
import com.umrefill.app.util.Extras;
import com.umrefill.app.util.PointFilter;

import java.util.List;

/** "List" view of a floor. OWNER: Dev A (browse and list). */
public class PointListFragment extends Fragment {

    private long floorId;
    private RefillPointAdapter adapter;
    private Chip chipWorkingOnly;
    private ChipGroup chipGroupType;
    private RecyclerView recyclerPoints;
    private TextView txtEmpty;

    public static PointListFragment newInstance(long floorId) {
        PointListFragment f = new PointListFragment();
        Bundle args = new Bundle();
        args.putLong(Extras.FLOOR_ID, floorId);
        f.setArguments(args);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_point_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        if (getArguments() != null) {
            floorId = getArguments().getLong(Extras.FLOOR_ID, -1);
        }

        chipWorkingOnly = view.findViewById(R.id.chipWorkingOnly);
        chipGroupType = view.findViewById(R.id.chipGroupType);
        recyclerPoints = view.findViewById(R.id.recyclerPoints);
        txtEmpty = view.findViewById(R.id.txtEmpty);

        adapter = new RefillPointAdapter(point -> {
            Intent intent = new Intent(requireContext(), PointDetailActivity.class);
            intent.putExtra(Extras.POINT_ID, point.pointId);
            startActivity(intent);
        });

        recyclerPoints.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerPoints.setAdapter(adapter);

        setupFilters();
        loadAndFilterPoints();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadAndFilterPoints();
    }

    private void setupFilters() {
        chipWorkingOnly.setOnCheckedChangeListener((buttonView, isChecked) -> loadAndFilterPoints());
        chipGroupType.setOnCheckedStateChangeListener((group, checkedIds) -> loadAndFilterPoints());
    }

    private String getSelectedTypeFilter() {
        int checkedId = chipGroupType.getCheckedChipId();
        if (checkedId == R.id.chipTypeCold) {
            return PointType.COLD;
        } else if (checkedId == R.id.chipTypeFiltered) {
            return PointType.FILTERED;
        } else if (checkedId == R.id.chipTypeNormal) {
            return PointType.NORMAL;
        }
        return null; // All types
    }

    private void loadAndFilterPoints() {
        List<RefillPoint> allPoints = ServiceLocator.refillPoints().getPoints(floorId);
        boolean workingOnly = chipWorkingOnly.isChecked();
        String selectedType = getSelectedTypeFilter();

        List<RefillPoint> filtered = PointFilter.apply(allPoints, workingOnly, selectedType);

        adapter.submitList(filtered);

        if (filtered.isEmpty()) {
            recyclerPoints.setVisibility(View.GONE);
            txtEmpty.setVisibility(View.VISIBLE);
            if (workingOnly && selectedType == null) {
                txtEmpty.setText(R.string.no_working_points);
            } else {
                txtEmpty.setText(R.string.empty_points_filtered);
            }
        } else {
            recyclerPoints.setVisibility(View.VISIBLE);
            txtEmpty.setVisibility(View.GONE);
        }
    }
}
