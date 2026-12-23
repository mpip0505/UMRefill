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
import com.umrefill.app.data.entity.RefillPoint;
import com.umrefill.app.ui.common.BaseActivity;
import com.umrefill.app.ui.common.TwoLineAdapter;
import com.umrefill.app.ui.floorguide.FloorActivity;
import com.umrefill.app.util.Extras;

import java.util.ArrayList;
import java.util.List;

/** OWNER: Dev A (browse and list). Displays floors for a chosen faculty (FR2.1). */
public class FloorListActivity extends BaseActivity {

    private final List<Floor> floors = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_floor_list);

        long facultyId = getIntent().getLongExtra(Extras.FACULTY_ID, -1);
        Faculty faculty = findFaculty(facultyId);

        if (faculty != null) {
            setTitle(getString(R.string.faculty_floors_title_format, faculty.shortCode, getString(R.string.title_floors)));
        } else {
            setTitle(R.string.title_floors);
        }

        TextView txtHeader = findViewById(R.id.txtHeader);
        TextView txtEmpty = findViewById(R.id.txtEmpty);
        RecyclerView recycler = findViewById(R.id.recycler);

        if (faculty != null) {
            txtHeader.setText(faculty.name);
        } else {
            txtHeader.setVisibility(View.GONE);
        }

        TwoLineAdapter adapter = new TwoLineAdapter(position -> {
            if (position >= 0 && position < floors.size()) {
                Intent intent = new Intent(this, FloorActivity.class);
                intent.putExtra(Extras.FLOOR_ID, floors.get(position).floorId);
                intent.putExtra(Extras.OPENED_AT, SystemClock.elapsedRealtime()); // NFR2 timing
                startActivity(intent);
            }
        });

        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);

        loadFloors(facultyId, adapter, txtEmpty, recycler);
    }

    private Faculty findFaculty(long facultyId) {
        List<Faculty> all = ServiceLocator.refillPoints().getFaculties();
        for (Faculty f : all) {
            if (f.facultyId == facultyId) return f;
        }
        return null;
    }

    private void loadFloors(long facultyId, TwoLineAdapter adapter, TextView txtEmpty, RecyclerView recycler) {
        floors.clear();
        floors.addAll(ServiceLocator.refillPoints().getFloors(facultyId));

        if (floors.isEmpty()) {
            recycler.setVisibility(View.GONE);
            txtEmpty.setVisibility(View.VISIBLE);
            txtEmpty.setText(R.string.no_floors_found);
            return;
        }

        recycler.setVisibility(View.VISIBLE);
        txtEmpty.setVisibility(View.GONE);

        List<String> titles = new ArrayList<>();
        List<String> subtitles = new ArrayList<>();

        for (Floor f : floors) {
            titles.add(f.fullLabel());
            List<RefillPoint> points = ServiceLocator.refillPoints().getPoints(f.floorId);
            String sub = getString(R.string.points_count_format, points.size());
            subtitles.add(sub);
        }

        adapter.submit(titles, subtitles);
    }
}
