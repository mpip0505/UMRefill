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

import com.google.android.material.materialswitch.MaterialSwitch;
import com.umrefill.app.R;
import com.umrefill.app.data.ServiceLocator;
import com.umrefill.app.data.entity.PointStatus;
import com.umrefill.app.data.entity.RefillPoint;
import com.umrefill.app.ui.common.TwoLineAdapter;
import com.umrefill.app.util.Extras;
import com.umrefill.app.util.PointFilter;

import java.util.ArrayList;
import java.util.List;

/** "List" view of a floor. Displays filtered refill points (FR2.2 & FR2.3). */
public class PointListFragment extends Fragment {

    private long floorId;
    private boolean workingOnly = false;
    private final List<RefillPoint> filteredPoints = new ArrayList<>();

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
        floorId = requireArguments().getLong(Extras.FLOOR_ID);

        MaterialSwitch switchWorkingOnly = view.findViewById(R.id.switchWorkingOnly);
        RecyclerView recycler = view.findViewById(R.id.recycler);
        TextView txtEmpty = view.findViewById(R.id.txtEmpty);

        TwoLineAdapter adapter = new TwoLineAdapter(position -> {
            if (position >= 0 && position < filteredPoints.size()) {
                Intent i = new Intent(requireContext(), PointDetailActivity.class);
                i.putExtra(Extras.POINT_ID, filteredPoints.get(position).pointId);
                startActivity(i);
            }
        });

        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        recycler.setAdapter(adapter);

        switchWorkingOnly.setOnCheckedChangeListener((buttonView, isChecked) -> {
            workingOnly = isChecked;
            loadAndFilterPoints(adapter, txtEmpty, recycler);
        });

        loadAndFilterPoints(adapter, txtEmpty, recycler);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getView() != null) {
            RecyclerView recycler = getView().findViewById(R.id.recycler);
            TextView txtEmpty = getView().findViewById(R.id.txtEmpty);
            if (recycler != null && recycler.getAdapter() instanceof TwoLineAdapter) {
                loadAndFilterPoints((TwoLineAdapter) recycler.getAdapter(), txtEmpty, recycler);
            }
        }
    }

    private void loadAndFilterPoints(TwoLineAdapter adapter, TextView txtEmpty, RecyclerView recycler) {
        List<RefillPoint> rawPoints = ServiceLocator.refillPoints().getPoints(floorId);
        filteredPoints.clear();
        filteredPoints.addAll(PointFilter.apply(rawPoints, workingOnly, null));

        if (filteredPoints.isEmpty()) {
            recycler.setVisibility(View.GONE);
            txtEmpty.setVisibility(View.VISIBLE);
            return;
        }

        recycler.setVisibility(View.VISIBLE);
        txtEmpty.setVisibility(View.GONE);

        List<String> titles = new ArrayList<>();
        List<String> subtitles = new ArrayList<>();

        for (RefillPoint p : filteredPoints) {
            titles.add(p.name);
            String statusLabel = formatStatusLabel(p.status);
            String sub = statusLabel + " · " + p.type + (p.locationNote.isEmpty() ? "" : " · " + p.locationNote);
            subtitles.add(sub);
        }

        adapter.submit(titles, subtitles);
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
}
