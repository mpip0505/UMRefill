package com.umrefill.app.ui.browse;

import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.umrefill.app.R;
import com.umrefill.app.data.ServiceLocator;
import com.umrefill.app.data.entity.Faculty;
import com.umrefill.app.data.entity.Floor;
import com.umrefill.app.ui.common.BaseActivity;
import com.umrefill.app.ui.common.LivePoints;
import com.umrefill.app.ui.common.PlaceAdapter;
import com.umrefill.app.ui.floorguide.FloorActivity;
import com.umrefill.app.util.Extras;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** OWNER: Dev A (browse and list). Floors of a chosen faculty, grouped by building (FR2.1). */
public class FloorListActivity extends BaseActivity {

    private long facultyId;
    private PlaceAdapter adapter;
    private TextView txtEmpty;
    private RecyclerView recycler;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_place_list);

        facultyId = getIntent().getLongExtra(Extras.FACULTY_ID, -1);
        Faculty faculty = findFaculty(facultyId);

        if (faculty != null) {
            setTitle(getString(R.string.faculty_floors_title_format, faculty.shortCode, getString(R.string.title_floors)));
        } else {
            setTitle(R.string.title_floors);
        }

        TextView txtHeader = findViewById(R.id.txtHeader);
        txtEmpty = findViewById(R.id.txtEmpty);
        recycler = findViewById(R.id.recycler);

        if (faculty != null) {
            txtHeader.setText(faculty.name);
        } else {
            txtHeader.setVisibility(View.GONE);
        }

        adapter = new PlaceAdapter(floorId -> {
            Intent intent = new Intent(this, FloorActivity.class);
            intent.putExtra(Extras.FLOOR_ID, floorId);
            intent.putExtra(Extras.OPENED_AT, SystemClock.elapsedRealtime()); // NFR2 timing
            startActivity(intent);
        });

        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);
        LivePoints.observe(this, this::loadFloors);
    }

    /** Reloads on every return, because a report may have changed a status. */
    @Override
    protected void onResume() {
        super.onResume();
        loadFloors();
    }

    private Faculty findFaculty(long facultyId) {
        List<Faculty> all = ServiceLocator.refillPoints().getFaculties();
        for (Faculty f : all) {
            if (f.facultyId == facultyId) return f;
        }
        return null;
    }

    private void loadFloors() {
        List<Floor> floors = ServiceLocator.refillPoints().getFloors(facultyId);

        boolean empty = floors.isEmpty();
        recycler.setVisibility(empty ? View.GONE : View.VISIBLE);
        txtEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        txtEmpty.setText(R.string.no_floors_found);

        // Floors come sorted by level; keep that order inside each building.
        Map<String, List<Floor>> byBuilding = new LinkedHashMap<>();
        for (Floor f : floors) {
            String building = f.building == null ? "" : f.building;
            byBuilding.computeIfAbsent(building, k -> new ArrayList<>()).add(f);
        }

        List<PlaceAdapter.Row> rows = new ArrayList<>();
        for (Map.Entry<String, List<Floor>> group : byBuilding.entrySet()) {
            if (!group.getKey().isEmpty()) rows.add(PlaceAdapter.Row.header(group.getKey()));
            for (Floor f : group.getValue()) {
                String level = f.level == 0
                        ? getString(R.string.floor_ground_short) : String.valueOf(f.level);
                rows.add(PlaceAdapter.Row.place(f.floorId, level, f.labelInBuilding(), null,
                        f.fullLabel(), ServiceLocator.refillPoints().getPoints(f.floorId)));
            }
        }
        adapter.submit(rows);
    }
}
