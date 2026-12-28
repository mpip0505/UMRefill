package com.umrefill.app.ui.browse;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.umrefill.app.R;
import com.umrefill.app.data.ServiceLocator;
import com.umrefill.app.data.entity.Faculty;
import com.umrefill.app.data.entity.Floor;
import com.umrefill.app.data.entity.RefillPoint;
import com.umrefill.app.data.repo.RefillPointRepository;
import com.umrefill.app.ui.common.BaseActivity;
import com.umrefill.app.ui.common.LivePoints;
import com.umrefill.app.ui.common.PlaceAdapter;
import com.umrefill.app.util.Extras;

import java.util.ArrayList;
import java.util.List;

/** Faculties with how many of their water points work (FR2.1). Opened from the Home tab. */
public class FacultyListActivity extends BaseActivity {
    private PlaceAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_place_list);
        setTitle(R.string.title_faculties);
        ((TextView) findViewById(R.id.txtHeader)).setText(R.string.browse_subheading);

        adapter = new PlaceAdapter(facultyId -> {
            Intent intent = new Intent(this, FloorListActivity.class);
            intent.putExtra(Extras.FACULTY_ID, facultyId);
            startActivity(intent);
        });
        RecyclerView recycler = findViewById(R.id.recycler);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);
        LivePoints.observe(this, this::loadFaculties);
    }

    /** Reloads on every return, because a report may have changed a status. */
    @Override
    protected void onResume() {
        super.onResume();
        loadFaculties();
    }

    private void loadFaculties() {
        RefillPointRepository repo = ServiceLocator.refillPoints();
        List<PlaceAdapter.Row> rows = new ArrayList<>();
        for (Faculty faculty : repo.getFaculties()) {
            List<RefillPoint> points = new ArrayList<>();
            for (Floor floor : repo.getFloors(faculty.facultyId)) {
                points.addAll(repo.getPoints(floor.floorId));
            }
            rows.add(PlaceAdapter.Row.place(faculty.facultyId, null, faculty.shortCode,
                    faculty.name, faculty.name, points));
        }
        adapter.submit(rows);
    }
}
