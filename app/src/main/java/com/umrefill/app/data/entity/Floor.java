package com.umrefill.app.data.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "floor",
        foreignKeys = @ForeignKey(entity = Faculty.class, parentColumns = "facultyId",
                childColumns = "facultyId", onDelete = ForeignKey.CASCADE),
        indices = @Index("facultyId"))
public class Floor {
    @PrimaryKey(autoGenerate = true)
    public long floorId;

    public long facultyId;

    /** Sort order: 0 = ground, 1 = level 1, -1 = basement. */
    public int level;

    /** Display label, e.g. "Ground floor", "Level 2". */
    @NonNull
    public String label = "";

    /**
     * Building within the faculty, e.g. "Anggerik", "Block A". Null if the faculty has one building.
     * Logic that compares buildings must use this, never {@link #label}.
     */
    @Nullable
    public String building;

    /** Drawable resource name of the floor plan image, e.g. "plan_fsktm_g". Null until traced. */
    @Nullable
    public String planImage;

    public Floor() {}

    @Ignore
    public Floor(long floorId, long facultyId, @Nullable String building, int level,
                 @NonNull String label, @Nullable String planImage) {
        this.floorId = floorId;
        this.facultyId = facultyId;
        this.building = building;
        this.level = level;
        this.label = label;
        this.planImage = planImage;
    }

    /**
     * Label to show users, e.g. "Block A · Floor 1". Faculties with several buildings repeat
     * {@link #label}, so screens should use this instead.
     */
    @NonNull
    public String fullLabel() {
        // Some labels already name the building ("Anggerik · Ground Floor"): don't repeat it.
        if (building == null || building.isEmpty() || label.contains(building)) return label;
        return label.isEmpty() ? building : building + " · " + label;
    }

    /** Label without the building, e.g. "Floor 1", for lists already grouped by building. */
    @NonNull
    public String labelInBuilding() {
        String prefix = building + " · ";
        return building != null && label.startsWith(prefix) ? label.substring(prefix.length()) : label;
    }
}
