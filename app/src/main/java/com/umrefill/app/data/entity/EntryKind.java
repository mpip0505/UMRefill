package com.umrefill.app.data.entity;

import androidx.annotation.Nullable;

/** Allowed values for {@link EntryPoint#kind}. */
public final class EntryKind {
    /** A door into or out of the building (main entrance, side exit). */
    public static final String ENTRANCE = "ENTRANCE";
    public static final String STAIRS = "STAIRS";
    public static final String LIFT = "LIFT";
    /** A walkway to another building on the same level. */
    public static final String BRIDGE = "BRIDGE";
    /** A spot inside the floor that leads nowhere else (corridor junction, foyer, a tapped position). */
    public static final String CORRIDOR = "CORRIDOR";

    private EntryKind() {}

    /** True if this entry point leads to another floor or building (stairs, lift or bridge). */
    public static boolean leadsToAnotherFloor(@Nullable String kind) {
        return STAIRS.equals(kind) || LIFT.equals(kind) || BRIDGE.equals(kind);
    }
}
