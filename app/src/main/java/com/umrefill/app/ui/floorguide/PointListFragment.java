package com.umrefill.app.ui.floorguide;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.umrefill.app.R;
import com.umrefill.app.data.ServiceLocator;
import com.umrefill.app.data.entity.PointType;
import com.umrefill.app.data.entity.RefillPoint;
import com.umrefill.app.ui.common.LivePoints;
import com.umrefill.app.ui.common.StatusStyle;
import com.umrefill.app.util.Extras;
import com.umrefill.app.util.PointFilter;

import java.util.ArrayList;
import java.util.List;

/** "List" view of a floor. Displays filtered refill points with status badges and type filters (FR2.2 & FR2.3). */
public class PointListFragment extends Fragment {

    private long floorId;
    private boolean workingOnly = false;
    @Nullable
    private String selectedType = null;
    private boolean hasLoadedOnce = false;

    private final List<RefillPoint> filteredPoints = new ArrayList<>();
    private RefillPointAdapter adapter;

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
        ChipGroup chipGroupType = view.findViewById(R.id.chipGroupType);
        RecyclerView recycler = view.findViewById(R.id.recycler);
        TextView txtEmpty = view.findViewById(R.id.txtEmpty);

        adapter = new RefillPointAdapter(point -> {
            Intent i = new Intent(requireContext(), PointDetailActivity.class);
            i.putExtra(Extras.POINT_ID, point.pointId);
            startActivity(i);
        });

        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        recycler.setAdapter(adapter);

        switchWorkingOnly.setOnCheckedChangeListener((buttonView, isChecked) -> {
            workingOnly = isChecked;
            loadAndFilterPoints(txtEmpty, recycler);
        });

        chipGroupType.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(R.id.chipTypeCold)) {
                selectedType = PointType.COLD;
            } else if (checkedIds.contains(R.id.chipTypeFiltered)) {
                selectedType = PointType.FILTERED;
            } else if (checkedIds.contains(R.id.chipTypeNormal)) {
                selectedType = PointType.NORMAL;
            } else {
                selectedType = null; // ALL
            }
            loadAndFilterPoints(txtEmpty, recycler);
        });

        loadAndFilterPoints(txtEmpty, recycler);
        hasLoadedOnce = true;
        LivePoints.observe(getViewLifecycleOwner(), () -> loadAndFilterPoints(txtEmpty, recycler));
    }

    @Override
    public void onResume() {
        super.onResume();
        if (hasLoadedOnce && getView() != null) {
            RecyclerView recycler = getView().findViewById(R.id.recycler);
            TextView txtEmpty = getView().findViewById(R.id.txtEmpty);
            loadAndFilterPoints(txtEmpty, recycler);
        }
    }

    private void loadAndFilterPoints(TextView txtEmpty, RecyclerView recycler) {
        if (recycler == null || txtEmpty == null) return;

        List<RefillPoint> rawPoints = ServiceLocator.refillPoints().getPoints(floorId);
        filteredPoints.clear();
        filteredPoints.addAll(PointFilter.apply(rawPoints, workingOnly, selectedType));

        if (filteredPoints.isEmpty()) {
            recycler.setVisibility(View.GONE);
            txtEmpty.setVisibility(View.VISIBLE);
            return;
        }

        recycler.setVisibility(View.VISIBLE);
        txtEmpty.setVisibility(View.GONE);
        adapter.submit(filteredPoints);
    }

    private interface OnPointClickListener {
        void onPointClick(@NonNull RefillPoint point);
    }

    private class RefillPointAdapter extends RecyclerView.Adapter<RefillPointAdapter.Holder> {

        private final List<RefillPoint> items = new ArrayList<>();
        private final OnPointClickListener listener;

        RefillPointAdapter(@NonNull OnPointClickListener listener) {
            this.listener = listener;
        }

        void submit(@NonNull List<RefillPoint> newItems) {
            items.clear();
            items.addAll(newItems);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_refill_point, parent, false);
            return new Holder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            RefillPoint point = items.get(position);
            holder.txtPointName.setText(point.name);

            // Hard Rule 3: status badge with icon + word + color using StatusStyle
            StatusStyle.applyBadge(holder.txtPointStatus, point.status);

            // Localized type string & safe null location note check
            String typeLabel = getString(getTypeLabelRes(point.type));
            String note = TextUtils.isEmpty(point.locationNote) ? "" : " · " + point.locationNote.trim();
            holder.txtPointMeta.setText(typeLabel + note);

            holder.itemView.setOnClickListener(v -> listener.onPointClick(point));
        }

        private int getTypeLabelRes(@Nullable String type) {
            if (PointType.COLD.equals(type)) return R.string.filter_type_cold;
            if (PointType.FILTERED.equals(type)) return R.string.filter_type_filtered;
            return R.string.filter_type_normal;
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class Holder extends RecyclerView.ViewHolder {
            final TextView txtPointName;
            final TextView txtPointStatus;
            final TextView txtPointMeta;

            Holder(@NonNull View itemView) {
                super(itemView);
                txtPointName = itemView.findViewById(R.id.txtPointName);
                txtPointStatus = itemView.findViewById(R.id.txtPointStatus);
                txtPointMeta = itemView.findViewById(R.id.txtPointMeta);
            }
        }
    }
}
