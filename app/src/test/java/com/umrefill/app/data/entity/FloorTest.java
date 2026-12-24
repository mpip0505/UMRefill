package com.umrefill.app.data.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.umrefill.app.data.fake.FakeRefillPointRepository;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

public class FloorTest {

    @Test
    public void fullLabel_addsBuilding() {
        assertEquals("Block A · Floor 1", new Floor(1, 1, "Block A", 1, "Floor 1", null).fullLabel());
    }

    @Test
    public void fullLabel_doesNotRepeatBuildingAlreadyInLabel() {
        assertEquals("Anggerik · Floor 1",
                new Floor(1, 3, "Anggerik", 1, "Anggerik · Floor 1", null).fullLabel());
    }

    @Test
    public void fullLabel_singleBuildingFacultyShowsLabelOnly() {
        assertEquals("Level 1", new Floor(1, 2, null, 1, "Level 1", null).fullLabel());
    }

    @Test
    public void fullLabel_isUniqueWithinEachFaculty() {
        FakeRefillPointRepository repo = new FakeRefillPointRepository();
        for (Faculty faculty : repo.getFaculties()) {
            Set<String> seen = new HashSet<>();
            for (Floor floor : repo.getFloors(faculty.facultyId)) {
                assertTrue("Duplicate floor name: " + floor.fullLabel(), seen.add(floor.fullLabel()));
            }
        }
    }

    @Test
    public void labelInBuilding_dropsOnlyTheBuilding() {
        assertEquals("Floor 1",
                new Floor(1, 3, "Anggerik", 1, "Anggerik · Floor 1", null).labelInBuilding());
        assertEquals("Floor 1", new Floor(1, 1, "Block A", 1, "Floor 1", null).labelInBuilding());
        assertEquals("Level 1", new Floor(1, 2, null, 1, "Level 1", null).labelInBuilding());
    }
}
