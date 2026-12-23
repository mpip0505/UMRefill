package com.umrefill.app.util;

/** Intent extra keys shared by all screens. Use these instead of typing the strings. */
public final class Extras {
    public static final String FACULTY_ID = "facultyId";
    public static final String FLOOR_ID = "floorId";
    public static final String POINT_ID = "pointId";
    /** NFR2: SystemClock.elapsedRealtime() when the user tapped a floor, to time the map load. */
    public static final String OPENED_AT = "openedAt";

    private Extras() {}
}
