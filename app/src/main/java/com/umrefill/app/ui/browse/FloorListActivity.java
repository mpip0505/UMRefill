package com.umrefill.app.ui.browse;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.umrefill.app.R;
import com.umrefill.app.data.ServiceLocator;
import com.umrefill.app.data.entity.Faculty;
import com.umrefill.app.data.entity.Floor;
import com.umrefill.app.ui.common.BaseActivity;
import com.umrefill.app.ui.common.TwoLineAdapter;
import com.umrefill.app.ui.floorguide.FloorActivity;
import com.umrefill.app.util.Extras;

import java.util.ArrayList;
import java.util.List;

/** OWNER: Dev A (browse and list). */
public class FloorListActivity extends BaseActivity {

    private final List<Floor> floors = new ArrayList<>();
    private TwoLineAdapter adapter;
    private RecyclerView recycler;
    private TextView txtEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_floor_list);

        long facultyId = getIntent().getLongExtra(Extras.FACULTY_ID, -1);

        Faculty faculty = findFaculty(facultyId);
        if (faculty != null) {
            setTitle(faculty.shortCode + " - " + getString(R.string.title_floors));
        } else {
            setTitle(R.string.title_floors);
        }

        recycler = findViewById(R.id.recycler);
        txtEmpty = findViewById(R.id.txtEmpty);

        adapter = new TwoLineAdapter(position -> {
            if (position >= 0 && position < floors.size()) {
                Intent intent = new Intent(FloorListActivity.this, FloorActivity.class);
                intent.putExtra(Extras.FLOOR_ID, floors.get(position).floorId);
                startActivity(intent);
            }
        });

        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);

        loadFloors(facultyId);
    }

    private Faculty findFaculty(long facultyId) {
        for (Faculty f : ServiceLocator.refillPoints().getFaculties()) {
            if (f.facultyId == facultyId) {
                return f;
            }
        }
        return null;
    }

    private void loadFloors(long facultyId) {
        floors.clear();
        floors.addAll(ServiceLocator.refillPoints().getFloors(facultyId));

        // Sort by level ascending per requirement
        floors.sort((a, b) -> Integer.compare(a.level, b.level));

        if (floors.isEmpty()) {
            recycler.setVisibility(View.GONE);
            txtEmpty.setVisibility(View.VISIBLE);
            txtEmpty.setText(R.string.no_floors_found);
        } else {
            recycler.setVisibility(View.VISIBLE);
            txtEmpty.setVisibility(View.GONE);

            List<String> titles = new ArrayList<>();
            List<String> subtitles = new ArrayList<>();

            for (Floor f : floors) {
                titles.add(f.label);
                int pointCount = ServiceLocator.refillPoints().getPoints(f.floorId).size();
                subtitles.add(getString(R.string.points_count_format, pointCount));
            }

            adapter.submit(titles, subtitles);
        }
    }
}
